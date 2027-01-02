package com.pulsart;

import com.jayway.jsonpath.JsonPath;
import com.pulsart.sharelink.ShareToken;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.net.URI;
import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The real limits, through HTTP. Every test uses its own addresses, because the counts are shared. */
@SpringBootTest(properties = "limits.client-address-header=X-Test-Address")
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfig.class)
class LimitTests {

    private static final String PASSWORD = "correct horse";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private static String newEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private ResultActions signUp(String address, String email) throws Exception {
        return mvc.perform(post("/api/auth/signup").with(csrf()).header("X-Test-Address", address)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "displayName": "Ana", "password": "%s"}""".formatted(email, PASSWORD)));
    }

    private ResultActions login(String address, String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrf()).header("X-Test-Address", address)
                .param("email", email).param("password", password));
    }

    @Test
    void tenWrongPasswordsBlockOneAccountForAWhile() throws Exception {
        String email = newEmail();
        String other = newEmail();
        signUp("a1", email).andExpect(status().isCreated());
        signUp("a1", other).andExpect(status().isCreated());

        for (int i = 0; i < 9; i++) {
            login("a1", email, "wrong").andExpect(status().isUnauthorized());
        }
        // A right password starts the count again
        login("a1", email, PASSWORD).andExpect(status().isNoContent());
        for (int i = 0; i < 10; i++) {
            login("a1", email, "wrong").andExpect(status().isUnauthorized());
        }

        // Also from another address, in capitals, and with the right password
        login("a2", email.toUpperCase(), PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value(startsWith("Too many attempts. Please try again in")));
        login("a1", other, PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void oneAddressCannotTryManyAccounts() throws Exception {
        String email = newEmail();
        signUp("b1", email).andExpect(status().isCreated());
        // These do not count, because the password is right
        for (int i = 0; i < 5; i++) {
            login("b1", email, PASSWORD).andExpect(status().isNoContent());
        }

        for (int i = 0; i < 50; i++) {
            login("b1", newEmail(), "wrong").andExpect(status().isUnauthorized());
        }
        login("b1", newEmail(), "wrong").andExpect(status().isTooManyRequests());
        login("b2", email, PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void writingTheAddressDifferentlyDoesNotHelp() throws Exception {
        String email = newEmail();
        signUp("e1", email).andExpect(status().isCreated());
        for (int i = 0; i < 10; i++) {
            login("e1", email, "wrong").andExpect(status().isUnauthorized());
        }

        // %6C is an l
        mvc.perform(post(URI.create("/api/auth/%6Cogin")).with(csrf()).header("X-Test-Address", "e1")
                .param("email", email).param("password", PASSWORD)).andExpect(status().isTooManyRequests());
    }

    @Test
    void oneAddressCannotSignUpAgainAndAgain() throws Exception {
        for (int i = 0; i < 10; i++) {
            signUp("c1", newEmail()).andExpect(status().isCreated());
        }

        signUp("c1", newEmail()).andExpect(status().isTooManyRequests());
        signUp("c2", newEmail()).andExpect(status().isCreated());
    }

    @Test
    void oneLinkCannotSendEndlessComments() throws Exception {
        String email = newEmail();
        int account = JsonPath.read(signUp("d1", email).andReturn().getResponse().getContentAsString(), "$.id");
        Long commission = jdbc.queryForObject("""
                insert into commission (creative_id, title, client_name, type, status, revisions_included, created_at)
                values (?, 'Cover', 'The Band', 'ARTWORK', 'IN_PROGRESS', 1, now()) returning id""", Long.class, account);
        jdbc.update("""
                insert into version (commission_id, number, file_key, file_name, content_type, size_bytes, created_at)
                values (?, 1, ?, 'file', 'any', 1000, now())""", commission, UUID.randomUUID().toString());
        for (String token : new String[]{"link-one", "link-two"}) {
            jdbc.update("insert into share_link (commission_id, token_hash, created_at) values (?, ?, now())",
                    commission, ShareToken.hash(token));
        }

        // Mistakes do not count
        comment("link-one", " ").andExpect(status().isBadRequest());
        for (int i = 0; i < 30; i++) {
            comment("link-one", "Love it").andExpect(status().isCreated());
        }
        comment("link-one", "Love it").andExpect(status().isTooManyRequests());
        comment("link-two", "Love it").andExpect(status().isCreated());
    }

    private ResultActions comment(String token, String text) throws Exception {
        return mvc.perform(post("/api/shared/" + token + "/versions/1/comments").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"authorName": "Mihai", "text": "%s"}""".formatted(text)));
    }
}
