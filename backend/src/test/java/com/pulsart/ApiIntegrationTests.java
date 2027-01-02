package com.pulsart;

import com.jayway.jsonpath.JsonPath;
import com.pulsart.account.AccountRepository;
import com.pulsart.storage.FileStorage;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercises the whole backend through HTTP, with real security and a real PostgreSQL. */
// Every test signs up from the same address
@SpringBootTest(properties = "limits.sign-ups-per-hour=1000")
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
    @Autowired
    private JdbcTemplate jdbc;
    /** The real class, but a test can decide what findSize answers. So no storage has to run. */
    @MockitoSpyBean
    private FileStorage storage;

    private static String newEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private ResultActions signUp(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/signup").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "displayName": "Ana", "password": "%s"}""".formatted(email, password)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrf()).param("email", email).param("password", password));
    }

    /** Logs in and returns the cookie, like a browser that keeps it. */
    private Cookie sessionOf(String email) throws Exception {
        return login(email, PASSWORD)
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("SESSION");
    }

    private Cookie newUser() throws Exception {
        String email = newEmail();
        signUp(email, PASSWORD).andExpect(status().isCreated());
        return sessionOf(email);
    }

    private ResultActions createCommission(Cookie session, String json) throws Exception {
        return mvc.perform(post("/api/commissions").with(csrf()).cookie(session)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** Creates a commission and returns the address of its share links. */
    private String shareLinksOfNewCommission(Cookie session) throws Exception {
        String created = createCommission(session, MIX).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");
        return "/api/commissions/" + id + "/share-links";
    }

    private String createLink(Cookie session, String shareLinks) throws Exception {
        return mvc.perform(post(shareLinks).with(csrf()).cookie(session))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    /** Creates an audio commission and returns the address of its versions. */
    private String versionsOfNewCommission(Cookie session) throws Exception {
        String created = createCommission(session, MIX).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");
        return "/api/commissions/" + id + "/versions";
    }

    private ResultActions startUpload(Cookie session, String versions, String contentType, long size)
            throws Exception {
        return mvc.perform(post(versions + "/upload-url").with(csrf()).cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"contentType": "%s", "sizeBytes": %d}""".formatted(contentType, size)));
    }

    private ResultActions finishUpload(Cookie session, String versions, String fileKey) throws Exception {
        return mvc.perform(post(versions).with(csrf()).cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fileKey": "%s", "fileName": "mix.wav", "contentType": "audio/wav"}""".formatted(fileKey)));
    }

    private String newFileKey(Cookie session, String versions) throws Exception {
        String started = startUpload(session, versions, "audio/wav", 1000)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(started, "$.fileKey");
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
    void withoutACodeInTheSettingsSigningUpIsOpen() throws Exception {
        mvc.perform(get("/api/auth/signup")).andExpect(jsonPath("$.inviteRequired").value(false));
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
        Cookie before = sessionOf(email);

        // Logging in again with the old cookie gives a new session, and the old one stops working
        Cookie session = mvc.perform(post("/api/auth/login").with(csrf()).cookie(before)
                        .param("email", email).param("password", PASSWORD))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("SESSION");
        assertNotEquals(before.getValue(), session.getValue());
        mvc.perform(get("/api/auth/me").cookie(before)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ana"));

        mvc.perform(post("/api/auth/logout").with(csrf()).cookie(session)).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void sessionsAreInTheDatabaseWithoutThePasswordHash() throws Exception {
        // As long as an email can be in practice
        String email = UUID.randomUUID() + "@" + ("b".repeat(60) + ".").repeat(3) + "example.com";
        signUp(email, PASSWORD).andExpect(status().isCreated());
        sessionOf(email);

        List<byte[]> saved = jdbc.queryForList("""
                select attribute_bytes from spring_session_attributes
                join spring_session on primary_id = session_primary_id
                where principal_name = ?""", byte[].class, email);
        assertEquals(1, saved.size());
        String content = new String(saved.getFirst(), StandardCharsets.ISO_8859_1);
        assertTrue(content.contains(email));
        assertFalse(content.contains("$2a$")); // how every BCrypt hash starts
    }

    @Test
    void anUnreadableSessionMeansLoggingInAgain() throws Exception {
        String email = newEmail();
        signUp(email, PASSWORD).andExpect(status().isCreated());
        Cookie broken = sessionOf(email);
        jdbc.update("""
                update spring_session_attributes set attribute_bytes = 'broken'
                where session_primary_id = (select primary_id from spring_session where principal_name = ?)""", email);

        mvc.perform(get("/api/auth/me").cookie(broken)).andExpect(status().isUnauthorized());
        // The browser still sends the old cookie
        Cookie session = mvc.perform(post("/api/auth/login").with(csrf()).cookie(broken)
                        .param("email", email).param("password", PASSWORD))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("SESSION");
        mvc.perform(get("/api/auth/me").cookie(session)).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordAndUnknownEmailLookTheSame() throws Exception {
        String email = newEmail();
        signUp(email, PASSWORD);
        login(email, "wrong password")
                .andExpect(status().isUnauthorized()).andExpect(content().string(""));
        login(newEmail(), PASSWORD)
                .andExpect(status().isUnauthorized()).andExpect(content().string(""));
    }

    // --- access

    /** The pages are small stand-ins from src/test/resources/static. */
    @Test
    void everyoneCanOpenTheAppAndPrivateLinks() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
        mvc.perform(get("/s/any-secret")).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")));
        mvc.perform(get("/assets/test.js"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("immutable")));
    }

    @Test
    void visitorsCannotUseTheApi() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/commissions")).andExpect(status().isUnauthorized());
    }

    @Test
    void changesWithoutACsrfTokenAreRejected() throws Exception {
        mvc.perform(post("/api/commissions").cookie(newUser())
                        .contentType(MediaType.APPLICATION_JSON).content(MIX))
                .andExpect(status().isForbidden());
    }

    // --- commissions

    @Test
    void creativesSeeOnlyTheirOwnCommissions() throws Exception {
        Cookie owner = newUser();
        Cookie other = newUser();
        String created = createCommission(owner, MIX)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");

        mvc.perform(get("/api/commissions/" + id).cookie(owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Debut single mix"));
        mvc.perform(get("/api/commissions").cookie(owner)).andExpect(jsonPath("$.length()").value(1));

        mvc.perform(get("/api/commissions/" + id).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/commissions").cookie(other)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidCommissionsAreRejected() throws Exception {
        Cookie session = newUser();
        createCommission(session, MIX.replace("Debut single mix", " ")).andExpect(status().isBadRequest());
        createCommission(session, MIX.replace("AUDIO", "SCULPTURE")).andExpect(status().isBadRequest());
        createCommission(session, MIX.replace("3", "-1")).andExpect(status().isBadRequest());
    }

    // --- share links

    @Test
    void clientOpensALinkWithoutAnAccount() throws Exception {
        Cookie owner = newUser();
        String token = JsonPath.read(createLink(owner, shareLinksOfNewCommission(owner)), "$.token");

        mvc.perform(get("/api/shared/" + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Debut single mix"))
                .andExpect(jsonPath("$.creativeName").value("Ana"))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void theSecretIsShownOnceAndOnlyItsHashIsStored() throws Exception {
        Cookie owner = newUser();
        String shareLinks = shareLinksOfNewCommission(owner);
        String created = createLink(owner, shareLinks);
        int id = JsonPath.read(created, "$.id");
        String token = JsonPath.read(created, "$.token");

        String stored = jdbc.queryForObject("select token_hash from share_link where id = ?", String.class, id);
        assertNotEquals(token, stored);
        assertEquals(64, stored.length());
        // A stolen hash is not a working link
        mvc.perform(get("/api/shared/" + stored)).andExpect(status().isNotFound());

        mvc.perform(get(shareLinks).cookie(owner))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].token").doesNotExist())
                .andExpect(jsonPath("$[0].tokenHash").doesNotExist());
    }

    @Test
    void switchedOffLinkLooksLikeAWrongLinkAndOthersKeepWorking() throws Exception {
        Cookie owner = newUser();
        String shareLinks = shareLinksOfNewCommission(owner);
        String first = createLink(owner, shareLinks);
        int firstId = JsonPath.read(first, "$.id");
        String firstToken = JsonPath.read(first, "$.token");
        String secondToken = JsonPath.read(createLink(owner, shareLinks), "$.token");

        mvc.perform(delete(shareLinks + "/" + firstId).with(csrf()).cookie(owner)).andExpect(status().isNoContent());

        for (String token : new String[]{firstToken, "made-up"}) {
            mvc.perform(get("/api/shared/" + token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("This link is not available"));
        }
        mvc.perform(get("/api/shared/" + secondToken)).andExpect(status().isOk());
        mvc.perform(get(shareLinks).cookie(owner)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void onlyTheOwnerManagesLinks() throws Exception {
        Cookie owner = newUser();
        Cookie other = newUser();
        String shareLinks = shareLinksOfNewCommission(owner);
        String created = createLink(owner, shareLinks);
        int id = JsonPath.read(created, "$.id");
        String token = JsonPath.read(created, "$.token");
        String linksOfOther = shareLinksOfNewCommission(other);

        mvc.perform(get(shareLinks)).andExpect(status().isUnauthorized());
        mvc.perform(get(shareLinks).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(post(shareLinks).with(csrf()).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(delete(shareLinks + "/" + id).with(csrf()).cookie(other)).andExpect(status().isNotFound());
        // Nor by going through a commission of their own
        mvc.perform(delete(linksOfOther + "/" + id).with(csrf()).cookie(other)).andExpect(status().isNotFound());

        mvc.perform(get("/api/shared/" + token)).andExpect(status().isOk());
    }

    // --- versions

    @Test
    void onlyTheOwnerSeesVersionsNewestFirst() throws Exception {
        Cookie owner = newUser();
        int id = JsonPath.read(createCommission(owner, MIX).andReturn().getResponse().getContentAsString(), "$.id");
        String versions = "/api/commissions/" + id + "/versions";
        mvc.perform(get(versions).cookie(owner)).andExpect(jsonPath("$.length()").value(0));

        // Straight into the database, because this test is only about the list
        for (int number = 1; number <= 2; number++) {
            jdbc.update("""
                    insert into version (commission_id, number, file_key, file_name, content_type, size_bytes, created_at)
                    values (?, ?, ?, 'mix.wav', 'audio/wav', 1000, now())""", id, number, UUID.randomUUID().toString());
        }

        mvc.perform(get(versions).cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].number").value(2))
                .andExpect(jsonPath("$[1].number").value(1))
                .andExpect(jsonPath("$[0].fileKey").doesNotExist());
        mvc.perform(get(versions).cookie(newUser())).andExpect(status().isNotFound());
        mvc.perform(get(versions)).andExpect(status().isUnauthorized());
    }

    @Test
    void aFinishedUploadBecomesTheNextVersion() throws Exception {
        Cookie owner = newUser();
        String versions = versionsOfNewCommission(owner);

        for (int number = 1; number <= 2; number++) {
            String fileKey = newFileKey(owner, versions);
            doReturn(OptionalLong.of(1000)).when(storage).findSize(fileKey);

            finishUpload(owner, versions, fileKey)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.number").value(number))
                    .andExpect(jsonPath("$.sizeBytes").value(1000));
            // Clicking twice must not create another version
            finishUpload(owner, versions, fileKey).andExpect(status().isConflict());
        }
        mvc.perform(get(versions).cookie(owner)).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void aFileThatNeverArrivedIsNotSaved() throws Exception {
        Cookie owner = newUser();
        String versions = versionsOfNewCommission(owner);
        String fileKey = newFileKey(owner, versions);
        doReturn(OptionalLong.empty()).when(storage).findSize(fileKey);

        finishUpload(owner, versions, fileKey).andExpect(status().isConflict());

        mvc.perform(get(versions).cookie(owner)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void onlyAllowedFilesGetAnUploadUrl() throws Exception {
        Cookie owner = newUser();
        String versions = versionsOfNewCommission(owner);
        long maximum = 500L * 1024 * 1024;

        startUpload(owner, versions, "audio/mpeg", maximum).andExpect(status().isOk());
        startUpload(owner, versions, "audio/mpeg", maximum + 1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Audio must be WAV, MP3 or FLAC, up to 500 MB"));
        startUpload(owner, versions, "video/mp4", 1000).andExpect(status().isBadRequest());
        startUpload(owner, versions, "audio/wav", 0).andExpect(status().isBadRequest());

        String videos = "/api/commissions/" + commissionWithVersion(owner, "VIDEO") + "/versions";
        startUpload(owner, videos, "video/mp4", maximum).andExpect(status().isOk());
        startUpload(owner, videos, "video/mp4", maximum + 1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Video must be MP4, up to 500 MB"));
    }

    @Test
    void uploadsStayInsideTheOwnersCommission() throws Exception {
        Cookie owner = newUser();
        Cookie other = newUser();
        String versions = versionsOfNewCommission(owner);
        String fileKey = newFileKey(owner, versions);
        doReturn(OptionalLong.of(1000)).when(storage).findSize(fileKey);

        startUpload(other, versions, "audio/wav", 1000).andExpect(status().isNotFound());
        finishUpload(other, versions, fileKey).andExpect(status().isNotFound());
        // Nor by saving someone else's file in a commission of their own
        finishUpload(other, versionsOfNewCommission(other), fileKey).andExpect(status().isBadRequest());
    }

    @Test
    void clientsGetTheLatestVersion() throws Exception {
        Cookie owner = newUser();
        String versions = versionsOfNewCommission(owner);
        String token = JsonPath.read(createLink(owner, versions.replace("/versions", "/share-links")), "$.token");
        mvc.perform(get("/api/shared/" + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.latestVersion").isEmpty());

        String fileKey = null;
        for (int number = 1; number <= 2; number++) {
            fileKey = newFileKey(owner, versions);
            doReturn(OptionalLong.of(1000)).when(storage).findSize(fileKey);
            finishUpload(owner, versions, fileKey).andExpect(status().isCreated());
        }

        mvc.perform(get("/api/shared/" + token))
                .andExpect(jsonPath("$.latestVersion.number").value(2))
                .andExpect(jsonPath("$.latestVersion.fileUrl").value(containsString(fileKey)))
                .andExpect(jsonPath("$.latestVersion.id").doesNotExist());
    }

    @Test
    void theWaveformIsSavedForAudioOnly() throws Exception {
        Cookie owner = newUser();
        String video = createCommission(owner, MIX.replace("AUDIO", "VIDEO")).andReturn().getResponse().getContentAsString();
        int videoId = JsonPath.read(video, "$.id");

        saveWithWaveform(owner, versionsOfNewCommission(owner), "audio/wav", "[0, 55, 100]")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.waveform[1]").value(55))
                .andExpect(jsonPath("$.waveform.length()").value(3));
        saveWithWaveform(owner, "/api/commissions/" + videoId + "/versions", "video/mp4", "[0, 55, 100]")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.waveform").isEmpty());

        String tooLong = "[" + "1,".repeat(1000) + "1]";
        for (String wrong : new String[]{"[101]", "[-1]", "[null]", tooLong}) {
            saveWithWaveform(owner, versionsOfNewCommission(owner), "audio/wav", wrong)
                    .andExpect(status().isBadRequest());
        }
    }

    private ResultActions saveWithWaveform(Cookie session, String versions, String contentType,
                                           String waveform) throws Exception {
        String started = startUpload(session, versions, contentType, 1000)
                .andReturn().getResponse().getContentAsString();
        String fileKey = JsonPath.read(started, "$.fileKey");
        doReturn(OptionalLong.of(1000)).when(storage).findSize(fileKey);
        return mvc.perform(post(versions).with(csrf()).cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fileKey": "%s", "fileName": "file", "contentType": "%s", "waveform": %s}"""
                        .formatted(fileKey, contentType, waveform)));
    }

    // --- comments

    private static final String MOMENT = """
            {"authorName": "Mihai", "text": "Snare is too loud", "startMs": 102000}""";

    /** Creates a commission with one version and returns its id. */
    private int commissionWithVersion(Cookie owner, String type) throws Exception {
        int id = JsonPath.read(createCommission(owner, MIX.replace("AUDIO", type))
                .andReturn().getResponse().getContentAsString(), "$.id");
        addVersion(id, 1);
        return id;
    }

    /** Straight into the database, because these tests are not about uploading. */
    private void addVersion(int commissionId, int number) {
        jdbc.update("""
                insert into version (commission_id, number, file_key, file_name, content_type, size_bytes, created_at)
                values (?, ?, ?, 'file', 'any', 1000, now())""", commissionId, number, UUID.randomUUID().toString());
    }

    private String newToken(Cookie owner, int commissionId) throws Exception {
        return JsonPath.read(createLink(owner, "/api/commissions/" + commissionId + "/share-links"), "$.token");
    }

    private static String clientComments(String token, int version) {
        return "/api/shared/" + token + "/versions/" + version + "/comments";
    }

    /** Without a session, like a client. */
    private ResultActions addComment(String address, String json) throws Exception {
        return mvc.perform(post(address).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void clientsCommentWithoutAnAccountAndTheCreativeSeesItInTimeOrder() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String comments = clientComments(newToken(owner, id), 1);

        addComment(comments, MOMENT)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorName").value("Mihai"))
                .andExpect(jsonPath("$.startMs").value(102000))
                .andExpect(jsonPath("$.endMs").isEmpty());
        addComment(comments, """
                {"authorName": " Ioana ", "text": " Vocals too quiet ", "startMs": 10000, "endMs": 15000}""")
                .andExpect(status().isCreated());

        for (ResultActions list : new ResultActions[]{
                mvc.perform(get(comments)),
                mvc.perform(get("/api/commissions/" + id + "/versions/1/comments").cookie(owner))}) {
            list.andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].authorName").value("Ioana"))
                    .andExpect(jsonPath("$[0].text").value("Vocals too quiet"))
                    .andExpect(jsonPath("$[0].endMs").value(15000))
                    .andExpect(jsonPath("$[1].text").value("Snare is too loud"));
        }
    }

    @Test
    void invalidCommentsAreRejectedWithAReadableMessage() throws Exception {
        Cookie owner = newUser();
        String comments = clientComments(newToken(owner, commissionWithVersion(owner, "VIDEO")), 1);

        addComment(comments, MOMENT.replace("102000", "102000, \"endMs\": 102000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The end must be after the start"));
        addComment(comments, """
                {"authorName": "Mihai", "text": "No time", "endMs": 5000}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Choose a moment for your comment"));
        addComment(comments, MOMENT.replace("102000", "-1")).andExpect(status().isBadRequest());
        addComment(comments, MOMENT.replace("Mihai", " ")).andExpect(status().isBadRequest());
        addComment(comments, MOMENT.replace("Snare is too loud", " ")).andExpect(status().isBadRequest());
        addComment(comments, MOMENT.replace("Snare", "a".repeat(2000))).andExpect(status().isBadRequest());

        mvc.perform(get(comments)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void artworkCommentsHaveNoTime() throws Exception {
        Cookie owner = newUser();
        String comments = clientComments(newToken(owner, commissionWithVersion(owner, "ARTWORK")), 1);

        addComment(comments, """
                {"authorName": "Mihai", "text": "Love the colours"}""").andExpect(status().isCreated());
        addComment(comments, MOMENT).andExpect(status().isBadRequest());
    }

    @Test
    void commentsStayOnTheirVersion() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String token = newToken(owner, id);
        addVersion(id, 2);

        // The client still had v1 open while the creative uploaded v2
        addComment(clientComments(token, 1), MOMENT).andExpect(status().isCreated());

        mvc.perform(get(clientComments(token, 1))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(clientComments(token, 2))).andExpect(jsonPath("$.length()").value(0));
        addComment(clientComments(token, 3), MOMENT).andExpect(status().isNotFound());
    }

    @Test
    void onlyTheOwnerAndPeopleWithAWorkingLinkReachComments() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String links = "/api/commissions/" + id + "/share-links";
        String link = createLink(owner, links);
        int linkId = JsonPath.read(link, "$.id");
        String comments = clientComments(JsonPath.read(link, "$.token"), 1);
        String ofCreative = "/api/commissions/" + id + "/versions/1/comments";
        addComment(comments, MOMENT).andExpect(status().isCreated());

        mvc.perform(get(ofCreative)).andExpect(status().isUnauthorized());
        mvc.perform(get(ofCreative).cookie(newUser())).andExpect(status().isNotFound());
        mvc.perform(post(comments).contentType(MediaType.APPLICATION_JSON).content(MOMENT))
                .andExpect(status().isForbidden()); // no CSRF token

        mvc.perform(delete(links + "/" + linkId).with(csrf()).cookie(owner)).andExpect(status().isNoContent());
        for (String address : new String[]{comments, clientComments("made-up", 1)}) {
            mvc.perform(get(address)).andExpect(status().isNotFound());
            addComment(address, MOMENT)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("This link is not available"));
        }
        mvc.perform(get(ofCreative).cookie(owner)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void artworkAndVideoCommentsCanHaveAPin() throws Exception {
        Cookie owner = newUser();
        String artwork = clientComments(newToken(owner, commissionWithVersion(owner, "ARTWORK")), 1);
        String video = clientComments(newToken(owner, commissionWithVersion(owner, "VIDEO")), 1);

        // The corners belong to the picture too
        addComment(artwork, """
                {"authorName": "Mihai", "text": "Logo is cut off", "pinX": 0, "pinY": 100}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pinX").value(0.0))
                .andExpect(jsonPath("$.pinY").value(100.0));
        addComment(video, MOMENT.replace("102000", "102000, \"pinX\": 30.25, \"pinY\": 60.5"))
                .andExpect(status().isCreated());
        mvc.perform(get(video))
                .andExpect(jsonPath("$[0].startMs").value(102000))
                .andExpect(jsonPath("$[0].pinX").value(30.25))
                .andExpect(jsonPath("$[0].pinY").value(60.5));
    }

    @Test
    void wrongPinsAreRejected() throws Exception {
        Cookie owner = newUser();
        String artwork = clientComments(newToken(owner, commissionWithVersion(owner, "ARTWORK")), 1);
        String audio = clientComments(newToken(owner, commissionWithVersion(owner, "AUDIO")), 1);

        for (String pin : new String[]{"\"pinX\": 100.1, \"pinY\": 5", "\"pinX\": 5, \"pinY\": -0.1",
                "\"pinX\": 5", "\"pinY\": 5", "\"pinX\": \"NaN\", \"pinY\": 5"}) {
            addComment(artwork, "{\"authorName\": \"Mihai\", \"text\": \"Here\", " + pin + "}")
                    .andExpect(status().isBadRequest());
        }
        addComment(audio, MOMENT.replace("102000", "102000, \"pinX\": 5, \"pinY\": 5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Audio cannot have a pin"));
        mvc.perform(get(artwork)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void clientsCanGiveACommentAPriority() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String comments = clientComments(newToken(owner, id), 1);

        // Left out or empty means normal
        addComment(comments, MOMENT).andExpect(status().isCreated()).andExpect(jsonPath("$.priority").value("NORMAL"));
        addComment(comments, MOMENT.replace("102000", "103000, \"priority\": null"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value("NORMAL"));
        addComment(comments, MOMENT.replace("102000", "104000, \"priority\": \"LOW\"")).andExpect(status().isCreated());
        addComment(comments, MOMENT.replace("102000", "105000, \"priority\": \"HIGH\"")).andExpect(status().isCreated());
        addComment(comments, MOMENT.replace("102000", "106000, \"priority\": \"URGENT\""))
                .andExpect(status().isBadRequest());

        for (ResultActions list : new ResultActions[]{
                mvc.perform(get(comments)),
                mvc.perform(get("/api/commissions/" + id + "/versions/1/comments").cookie(owner))}) {
            list.andExpect(jsonPath("$.length()").value(4))
                    .andExpect(jsonPath("$[1].priority").value("NORMAL"))
                    .andExpect(jsonPath("$[2].priority").value("LOW"))
                    .andExpect(jsonPath("$[3].priority").value("HIGH"));
        }
    }

    // --- review

    private ResultActions markReady(Cookie session, int commissionId) throws Exception {
        return mvc.perform(post("/api/commissions/" + commissionId + "/ready-for-review").with(csrf()).cookie(session));
    }

    /** Without a session, like a client. The move is request-changes or approve. */
    private ResultActions decide(String token, int version, String move) throws Exception {
        return mvc.perform(post("/api/shared/" + token + "/versions/" + version + "/" + move).with(csrf()));
    }

    @Test
    void aCommissionGoesThroughReviewUntilTheClientApproves() throws Exception {
        Cookie owner = newUser();
        int id = JsonPath.read(createCommission(owner, MIX.replace("3}", "1}"))
                .andReturn().getResponse().getContentAsString(), "$.id");
        addVersion(id, 1);
        String token = newToken(owner, id);

        // Twice, while only one revision is included
        for (int used = 1; used <= 2; used++) {
            markReady(owner, id).andExpect(status().isNoContent());
            mvc.perform(get("/api/shared/" + token)).andExpect(jsonPath("$.status").value("IN_REVIEW"));
            decide(token, 1, "request-changes").andExpect(status().isNoContent());
            mvc.perform(get("/api/shared/" + token))
                    .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                    .andExpect(jsonPath("$.revisionsUsed").value(used));
        }

        markReady(owner, id).andExpect(status().isNoContent());
        decide(token, 1, "approve").andExpect(status().isNoContent());
        mvc.perform(get("/api/commissions/" + id).cookie(owner))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.revisionsIncluded").value(1))
                .andExpect(jsonPath("$.revisionsUsed").value(2));
    }

    @Test
    void movesThatAreNotPossibleNowAreRefused() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String token = newToken(owner, id);

        decide(token, 1, "approve").andExpect(status().isConflict());
        decide(token, 1, "request-changes").andExpect(status().isConflict());
        markReady(owner, id).andExpect(status().isNoContent());
        markReady(owner, id).andExpect(status().isConflict());

        mvc.perform(get("/api/shared/" + token))
                .andExpect(jsonPath("$.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.revisionsUsed").value(0));
    }

    @Test
    void aReviewNeedsAVersion() throws Exception {
        Cookie owner = newUser();
        int id = JsonPath.read(createCommission(owner, MIX).andReturn().getResponse().getContentAsString(), "$.id");

        markReady(owner, id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Upload a version first"));
    }

    @Test
    void clientsOnlyDecideAboutTheLatestVersion() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String token = newToken(owner, id);
        markReady(owner, id).andExpect(status().isNoContent());
        // The client still had v1 open while the creative uploaded v2
        addVersion(id, 2);

        decide(token, 1, "approve").andExpect(status().isConflict());
        decide(token, 1, "request-changes").andExpect(status().isConflict());
        decide(token, 3, "approve").andExpect(status().isConflict());
        decide(token, 2, "approve").andExpect(status().isNoContent());
    }

    @Test
    void nothingCanBeUploadedAfterTheApproval() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String versions = "/api/commissions/" + id + "/versions";
        // Started before the approval, finished after it
        String fileKey = newFileKey(owner, versions);
        doReturn(OptionalLong.of(1000)).when(storage).findSize(fileKey);
        markReady(owner, id).andExpect(status().isNoContent());
        decide(newToken(owner, id), 1, "approve").andExpect(status().isNoContent());

        finishUpload(owner, versions, fileKey).andExpect(status().isConflict());
        startUpload(owner, versions, "audio/wav", 1000).andExpect(status().isConflict());
        mvc.perform(get(versions).cookie(owner)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void onlyTheOwnerAndPeopleWithAWorkingLinkMoveACommission() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String links = "/api/commissions/" + id + "/share-links";
        String link = createLink(owner, links);
        String token = JsonPath.read(link, "$.token");
        int linkId = JsonPath.read(link, "$.id");

        markReady(newUser(), id).andExpect(status().isNotFound());
        mvc.perform(post("/api/commissions/" + id + "/ready-for-review").with(csrf()))
                .andExpect(status().isUnauthorized());
        markReady(owner, id).andExpect(status().isNoContent());

        mvc.perform(post("/api/shared/" + token + "/versions/1/approve")).andExpect(status().isForbidden()); // no CSRF token
        mvc.perform(delete(links + "/" + linkId).with(csrf()).cookie(owner)).andExpect(status().isNoContent());
        for (String wrong : new String[]{token, "made-up"}) {
            decide(wrong, 1, "approve").andExpect(status().isNotFound());
            decide(wrong, 1, "request-changes").andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/commissions/" + id).cookie(owner)).andExpect(jsonPath("$.status").value("IN_REVIEW"));
    }

    @Test
    void clicksAtTheSameMomentUseOneRevision() throws Exception {
        Cookie owner = newUser();
        int id = commissionWithVersion(owner, "AUDIO");
        String token = newToken(owner, id);
        markReady(owner, id).andExpect(status().isNoContent());

        int clicks = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> answers = new ArrayList<>();
        try (ExecutorService clients = Executors.newFixedThreadPool(clicks)) {
            for (int i = 0; i < clicks; i++) {
                answers.add(clients.submit(() -> {
                    start.await();
                    return decide(token, 1, "request-changes").andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
        }

        int accepted = 0;
        for (Future<Integer> answer : answers) {
            if (answer.get() == 204) {
                accepted++;
            } else {
                assertEquals(409, answer.get());
            }
        }
        assertEquals(1, accepted);
        mvc.perform(get("/api/shared/" + token)).andExpect(jsonPath("$.revisionsUsed").value(1));
    }
}
