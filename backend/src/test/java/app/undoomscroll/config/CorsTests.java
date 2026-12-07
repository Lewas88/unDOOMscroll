package app.undoomscroll.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.undoomscroll.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "undoomscroll.cors.allowed-origins=http://frontend.test")
@AutoConfigureMockMvc
class CorsTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void allowsTheConfiguredOrigin() throws Exception {
        mockMvc.perform(get("/actuator/health").header("Origin", "http://frontend.test"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://frontend.test"));
    }

    @Test
    void answersPreflightRequestsWithoutAuthentication() throws Exception {
        mockMvc.perform(options("/api/anything")
                        .header("Origin", "http://frontend.test")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://frontend.test"));
    }

    @Test
    void rejectsOtherOrigins() throws Exception {
        mockMvc.perform(get("/actuator/health").header("Origin", "http://evil.test"))
                .andExpect(status().isForbidden());
    }
}
