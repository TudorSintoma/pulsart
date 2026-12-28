package com.pulsart;

import com.jayway.jsonpath.JsonPath;
import com.pulsart.account.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercises the whole backend through HTTP, with real security and a real PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfig.class)
class ApiIntegrationTests {

    private static final String PASSWORD = "correct horse";
    private static final String MIX = """
            {"title": "Debut single mix", "clientName": "The Band", "type": "AUDIO", "revisionsIncluded": 3}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private AccountRepository accounts;

    private static String newEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private ResultActions signUp(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/signup").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "displayName": "Ana", "password": "%s"}""".formatted(email, password)));
    }

    private ResultActions login(String email, String password, MockHttpSession session) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrf()).session(session)
                // Like a browser that already sends this session's cookie
                .with(request -> {
                    request.setRequestedSessionId(session.getId());
                    return request;
                })
                .param("email", email).param("password", password));
    }

    private MockHttpSession newUser() throws Exception {
        String email = newEmail();
        signUp(email, PASSWORD).andExpect(status().isCreated());
        MockHttpSession session = new MockHttpSession();
        login(email, PASSWORD, session).andExpect(status().isNoContent());
        return session;
    }

    private ResultActions createCommission(MockHttpSession session, String json) throws Exception {
        return mvc.perform(post("/api/commissions").with(csrf()).session(session)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // --- accounts

    @Test
    void signUpStoresAHashAndNeverReturnsIt() throws Exception {
        String email = newEmail();
        signUp(email, PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertTrue(accounts.findByEmail(email).isPresent());
    }

    @Test
    void sameEmailCannotSignUpTwiceEvenWithDifferentCase() throws Exception {
        String email = newEmail();
        signUp(email, PASSWORD).andExpect(status().isCreated());
        signUp(email.toUpperCase(), PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An account with this email already exists"));
    }

    @Test
    void invalidSignUpsAreRejectedWithAReadableMessage() throws Exception {
        signUp(newEmail(), "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Password needs at least 10 characters"));
        signUp("not-an-email", PASSWORD).andExpect(status().isBadRequest());
        signUp(newEmail(), "ă".repeat(40)).andExpect(status().isBadRequest()); // 80 bytes
    }

    @Test
    void loginStartsANewSessionAndLogoutEndsIt() throws Exception {
        String email = newEmail();
        signUp(email, PASSWORD);
        MockHttpSession session = new MockHttpSession();
        String idBefore = session.getId();

        login(email, PASSWORD, session).andExpect(status().isNoContent());
        assertNotEquals(idBefore, session.getId());
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ana"));

        mvc.perform(post("/api/auth/logout").with(csrf()).session(session)).andExpect(status().isNoContent());
        assertTrue(session.isInvalid());
    }

    @Test
    void wrongPasswordAndUnknownEmailLookTheSame() throws Exception {
        String email = newEmail();
        signUp(email, PASSWORD);
        login(email, "wrong password", new MockHttpSession())
                .andExpect(status().isUnauthorized()).andExpect(content().string(""));
        login(newEmail(), PASSWORD, new MockHttpSession())
                .andExpect(status().isUnauthorized()).andExpect(content().string(""));
    }

    // --- access

    @Test
    void visitorsCannotUseTheApi() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/commissions")).andExpect(status().isUnauthorized());
    }

    @Test
    void changesWithoutACsrfTokenAreRejected() throws Exception {
        mvc.perform(post("/api/commissions").session(newUser())
                        .contentType(MediaType.APPLICATION_JSON).content(MIX))
                .andExpect(status().isForbidden());
    }

    // --- commissions

    @Test
    void creativesSeeOnlyTheirOwnCommissions() throws Exception {
        MockHttpSession owner = newUser();
        MockHttpSession other = newUser();
        String created = createCommission(owner, MIX)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");

        mvc.perform(get("/api/commissions/" + id).session(owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Debut single mix"));
        mvc.perform(get("/api/commissions").session(owner)).andExpect(jsonPath("$.length()").value(1));

        mvc.perform(get("/api/commissions/" + id).session(other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/commissions").session(other)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidCommissionsAreRejected() throws Exception {
        MockHttpSession session = newUser();
        createCommission(session, MIX.replace("Debut single mix", " ")).andExpect(status().isBadRequest());
        createCommission(session, MIX.replace("AUDIO", "SCULPTURE")).andExpect(status().isBadRequest());
        createCommission(session, MIX.replace("3", "-1")).andExpect(status().isBadRequest());
    }
}
