package com.pulsart;

import com.pulsart.account.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Signing up when the settings have an invite code. ApiIntegrationTests covers signing up without one. */
@SpringBootTest(properties = "signup.invite-code=friends-only-123")
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfig.class)
class InviteCodeTests {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private AccountRepository accounts;

    /** The code is JSON, so it can also be null. */
    private ResultActions signUp(String email, String code) throws Exception {
        return mvc.perform(post("/api/auth/signup").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "displayName": "Ana", "password": "correct horse", "inviteCode": %s}"""
                        .formatted(email, code)));
    }

    @Test
    void onlyPeopleWithTheCodeCanSignUp() throws Exception {
        for (String wrong : new String[]{"null", "\"\"", "\"friends-only\"", "\"FRIENDS-ONLY-123\""}) {
            signUp("stranger@example.com", wrong)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.detail").value("This invite code is not valid"));
        }
        assertFalse(accounts.findByEmail("stranger@example.com").isPresent());

        // Copying a code often takes a space with it
        signUp("friend@example.com", "\" friends-only-123 \"")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.inviteCode").doesNotExist());
    }

    @Test
    void withoutTheCodeNobodyLearnsWhoHasAnAccount() throws Exception {
        signUp("known@example.com", "\"friends-only-123\"").andExpect(status().isCreated());

        signUp("known@example.com", "\"wrong\"").andExpect(status().isForbidden());
    }

    @Test
    void theFormLearnsThatACodeIsNeeded() throws Exception {
        mvc.perform(get("/api/auth/signup"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inviteRequired").value(true))
                .andExpect(jsonPath("$.length()").value(1));
    }
}
