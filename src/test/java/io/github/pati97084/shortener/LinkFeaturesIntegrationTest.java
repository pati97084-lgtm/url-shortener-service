package io.github.pati97084.shortener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
        "shortener.admin-token=test-admin-token",
        "shortener.base-url=https://sho.rt"
})
@AutoConfigureMockMvc
class LinkFeaturesIntegrationTest {

    private static final String API_KEY = "X-API-Key";

    @Autowired
    private MockMvc mvc;

    private String apiKey;

    @BeforeEach
    void createClient() throws Exception {
        String response = mvc.perform(post("/admin/clients")
                        .header("X-Admin-Token", "test-admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Features\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        apiKey = JsonPath.read(response, "$.apiKey");
    }

    @Test
    void appendsUtmParametersToTheDestination() throws Exception {
        String expected = "https://example.com/sale?ref=home&utm_source=newsletter&utm_medium=email"
                + "&utm_campaign=spring+sale#top";

        createLink("""
                {"url": "https://example.com/sale?ref=home#top", "alias": "utm-sale",
                 "utm": {"source": "newsletter", "medium": "email", "campaign": "spring sale"}}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetUrl").value(expected));

        mvc.perform(get("/utm-sale"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, expected));
    }

    @Test
    void tagsCanBeSetFilteredAndCleared() throws Exception {
        createLink("{\"url\": \"https://example.com/1\", \"alias\": \"tagged-one\", \"tags\": [\"Spring\", \"email\", \"spring\"]}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tags", hasSize(2)))
                .andExpect(jsonPath("$.tags[0]").value("email"))
                .andExpect(jsonPath("$.tags[1]").value("spring"));
        createLink("{\"url\": \"https://example.com/2\", \"alias\": \"tagged-two\", \"tags\": [\"email\"]}")
                .andExpect(status().isCreated());

        mvc.perform(get("/api/links").param("tag", "SPRING").header(API_KEY, apiKey))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].code").value("tagged-one"));
        mvc.perform(get("/api/links").param("tag", "email").header(API_KEY, apiKey))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/links").param("tag", "email").param("q", "two").header(API_KEY, apiKey))
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(patch("/api/links/tagged-one").header(API_KEY, apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", hasSize(0)));
        mvc.perform(get("/api/links").param("tag", "spring").header(API_KEY, apiKey))
                .andExpect(jsonPath("$.totalElements").value(0));

        createLink("{\"url\": \"https://example.com/3\", \"tags\": [\"no spaces allowed\"]}")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void exportsClicksAsCsv() throws Exception {
        createLink("{\"url\": \"https://example.com/report\", \"alias\": \"csv-export\"}")
                .andExpect(status().isCreated());
        mvc.perform(get("/csv-export")
                        .header(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                                + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                        .header(HttpHeaders.REFERER, "https://www.google.com/"))
                .andExpect(status().isFound());
        mvc.perform(get("/csv-export").header(HttpHeaders.USER_AGENT, "curl/8.0").header("CF-IPCountry", "FR"))
                .andExpect(status().isFound());

        String csv = mvc.perform(get("/api/links/csv-export/clicks.csv").header(API_KEY, apiKey))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("csv-export-clicks-")))
                .andReturn().getResponse().getContentAsString();

        String[] lines = csv.split("\r\n");
        assertThat(lines).hasSize(3);
        assertThat(lines[0]).isEqualTo("occurred_at,referrer_host,browser,device,country");
        assertThat(lines[1]).endsWith(",google.com,CHROME,DESKTOP,");
        assertThat(lines[2]).endsWith(",,OTHER,BOT,FR");

        mvc.perform(get("/api/links/csv-export/clicks.csv")
                        .param("from", "2027-01-02").param("to", "2027-01-01")
                        .header(API_KEY, apiKey))
                .andExpect(status().isUnprocessableEntity());
    }

    private ResultActions createLink(String json) throws Exception {
        return mvc.perform(post("/api/links")
                .header(API_KEY, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
