package ma.enset.cqrseventsourcingaxonspringcloud;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Review regressions: no 500 on missing resources and validate before storing events. */
@SpringBootTest
class ApiRegressionTest {
    @Autowired private WebApplicationContext context;
    @Autowired private Environment environment;
    private MockMvc mvc;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void missingAccountsProduce404ForReadsAndCommands() throws Exception {
        String unknown = UUID.randomUUID().toString();
        mvc.perform(get("/queries/accounts/{id}", unknown))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not found"));
        mvc.perform(get("/queries/accounts/{id}/statement", unknown))
                .andExpect(status().isNotFound());
        mvc.perform(get("/queries/accounts/{id}/watch", unknown)
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isNotFound());
        mvc.perform(post("/commands/accounts/{id}/credit", unknown)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":10,\"description\":\"Unknown account\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidIsoCurrencyIsRejectedBeforeCommandDispatch() throws Exception {
        mvc.perform(post("/commands/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"XYZ\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/commands/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"MAD\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void descriptionLongerThanDatabaseColumnIsRejected() throws Exception {
        String tooLong = "x".repeat(256);
        mvc.perform(post("/commands/accounts/{id}/credit", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1,\"description\":\""+tooLong+"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsecuredTeachingApplicationBindsOnlyToLoopbackByDefault() {
        assertEquals("127.0.0.1", environment.getProperty("server.address"));
    }
}
