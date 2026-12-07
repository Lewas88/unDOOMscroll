package app.undoomscroll.connection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.undoomscroll.TestcontainersConfiguration;
import app.undoomscroll.blocking.DnsBlockerException;
import app.undoomscroll.blocking.DnsBlockerPort;
import app.undoomscroll.blocking.DnsProfile;
import app.undoomscroll.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class DnsConnectionApiTests {

    private static final String API_KEY = "nextdns-test-key-0123456789";
    private static final String PATH = "/api/nextdns/connection";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private DnsConnectionRepository connections;

    @Autowired
    private DnsConnectionService service;

    @MockitoBean
    private DnsBlockerPort dnsBlocker;

    private String token;

    @BeforeEach
    void signUp() throws Exception {
        connections.deleteAll();
        users.deleteAll();
        token = tokenFor("ana@example.com");
    }

    @Test
    void savesTheConnectionAfterCheckingItWithNextDns() throws Exception {
        connect(" abc123 ", API_KEY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value("abc123"))
                .andExpect(jsonPath("$.connectedAt").isNotEmpty())
                .andExpect(content().string(Matchers.not(Matchers.containsString(API_KEY))));

        verify(dnsBlocker).verify(new DnsProfile("abc123", API_KEY));
        mockMvc.perform(get(PATH).header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value("abc123"))
                .andExpect(content().string(Matchers.not(Matchers.containsString(API_KEY))));
    }

    @Test
    void storesTheKeyEncryptedAndCanStillUseIt() throws Exception {
        connect("abc123", API_KEY).andExpect(status().isOk());

        UUID userId = users.findByEmail("ana@example.com").orElseThrow().getId();
        DnsConnection stored = connections.findById(userId).orElseThrow();
        assertThat(stored.getEncryptedApiKey()).isNotBlank().doesNotContain(API_KEY);
        assertThat(service.profileOf(userId)).contains(new DnsProfile("abc123", API_KEY));
    }

    @Test
    void doesNotSaveAKeyThatNextDnsRejects() throws Exception {
        doThrow(new DnsBlockerException.InvalidCredentials()).when(dnsBlocker).verify(any());

        connect("abc123", "wrong-key")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors.apiKey").value("NextDNS rejected this API key"));

        assertThat(connections.count()).isZero();
    }

    @Test
    void reportsAnUnknownProfile() throws Exception {
        doThrow(new DnsBlockerException.ProfileNotFound("zzz")).when(dnsBlocker).verify(any());

        connect("zzz", API_KEY)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors.profileId").isNotEmpty());
    }

    @Test
    void reportsWhenNextDnsIsDown() throws Exception {
        doThrow(new DnsBlockerException.Unavailable("down", null))
                .when(dnsBlocker)
                .verify(any());

        connect("abc123", API_KEY).andExpect(status().isBadGateway());
    }

    @Test
    void validatesTheFormBeforeCallingNextDns() throws Exception {
        connect("not valid!", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.profileId").value("Enter the ID shown in your NextDNS profile"))
                .andExpect(jsonPath("$.errors.apiKey").value("API key is required"));

        verify(dnsBlocker, never()).verify(any());
    }

    @Test
    void replacesAnExistingConnection() throws Exception {
        connect("abc123", API_KEY);
        connect("def456", "another-key").andExpect(status().isOk());

        assertThat(connections.count()).isOne();
        mockMvc.perform(get(PATH).header("Authorization", bearer()))
                .andExpect(jsonPath("$.profileId").value("def456"));
    }

    @Test
    void removesTheConnection() throws Exception {
        connect("abc123", API_KEY);

        mockMvc.perform(delete(PATH).header("Authorization", bearer())).andExpect(status().isNoContent());

        mockMvc.perform(get(PATH).header("Authorization", bearer())).andExpect(status().isNotFound());
    }

    @Test
    void eachUserOnlySeesTheirOwnConnection() throws Exception {
        connect("abc123", API_KEY);
        String other = tokenFor("bob@example.com");

        mockMvc.perform(get(PATH).header("Authorization", "Bearer " + other)).andExpect(status().isNotFound());
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(PATH).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions connect(String profileId, String apiKey) throws Exception {
        return mockMvc.perform(put(PATH)
                .header("Authorization", bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"profileId": "%s", "apiKey": "%s"}
                        """.formatted(profileId, apiKey)));
    }

    private String bearer() {
        return "Bearer " + token;
    }

    private String tokenFor(String email) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "correct horse battery"}
                                """.formatted(email)))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
