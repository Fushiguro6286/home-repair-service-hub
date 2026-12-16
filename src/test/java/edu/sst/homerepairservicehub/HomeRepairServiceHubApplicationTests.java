package edu.sst.homerepairservicehub;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HomeRepairServiceHubApplicationTests {

    @Autowired
    private MockMvc mvc;

    /** Unique per test, so tests do not clash on emails or tags in the shared in-memory database. */
    private final String run = UUID.randomUUID().toString().substring(0, 8);

    private long createProfile(String name, String email, String description, String tagsJson) throws Exception {
        MvcResult result = mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","email":"%s","description":"%s","tags":%s}
                                """.formatted(name, email, description, tagsJson)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/profiles/")))
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long createListing(String title, String description, String tagsJson, long ownerId) throws Exception {
        MvcResult result = mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","description":"%s","tags":%s,"ownerId":%d}
                                """.formatted(title, description, tagsJson, ownerId)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    void walkthroughSampleFromTheLabSheet() throws Exception {
        String area = "north-district-" + run;
        String category = "plumbing-" + run;
        long samId = createProfile("Sam Patel", "sam+" + run + "@example.test",
                "Customer in North District", "[\"" + area + "\"]");
        long tapId = createListing("Leaking kitchen tap", "Kitchen tap leaks at the base",
                "[\"" + category + "\"]", samId);

        mvc.perform(get("/api/profiles/search").param("tag", area.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(samId))
                .andExpect(jsonPath("$[0].name").value("Sam Patel"));

        mvc.perform(get("/api/listings/search").param("tag", category))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(tapId))
                .andExpect(jsonPath("$[0].ownerId").value(samId));

        mvc.perform(get("/api/listings/by-owner/{id}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$[0].ownerName").value("Sam Patel"));
    }

    @Test
    void tagSearchMatchesWholeTagsOnlyAndReturnsEachRecordOnce() throws Exception {
        String tag = "plumbing-" + run;
        long owner = createProfile("Tag Tester", "tags+" + run + "@example.test", "Customer in East District", "[]");
        // Same tag twice in different case: stored once, record returned once.
        createListing("Dripping shower", "Shower head drips", "[\"" + tag + "\", \"" + tag.toUpperCase() + "\"]", owner);

        mvc.perform(get("/api/listings/search").param("tag", tag))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tags", hasSize(1)));
        mvc.perform(get("/api/listings/search").param("tag", "plumb"))  // partial tag: no match
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings/search").param("tag", "  "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putReplacesEverythingAndPatchChangesOnlySuppliedFields() throws Exception {
        long id = createProfile("Patch Tester", "patch+" + run + "@example.test",
                "Customer in West District", "[\"west-district\"]");

        mvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Customer in South District\",\"name\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.description").value("Customer in South District"))
                .andExpect(jsonPath("$.name").value("Patch Tester"))          // explicit null: unchanged
                .andExpect(jsonPath("$.tags", contains("west-district")));    // omitted: unchanged

        mvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Replaced","email":"replaced+%s@example.test","description":"Customer in Central District","tags":[]}
                                """.formatted(run)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Replaced"))
                .andExpect(jsonPath("$.tags", hasSize(0)));

        // PUT must carry the full state.
        mvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Only name\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listingPatchKeepsOwnerAndOtherFields() throws Exception {
        long owner = createProfile("Owner", "owner+" + run + "@example.test", "Customer in North District", "[]");
        long listing = createListing("Broken hinge", "Cupboard hinge is loose", "[\"carpentry\"]", owner);

        mvc.perform(patch("/api/listings/{id}", listing).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Broken cupboard hinge\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Broken cupboard hinge"))
                .andExpect(jsonPath("$.description").value("Cupboard hinge is loose"))
                .andExpect(jsonPath("$.tags", contains("carpentry")))
                .andExpect(jsonPath("$.ownerId").value(owner));
    }

    @Test
    void errorStatuses() throws Exception {
        String email = "dup+" + run + "@example.test";
        long id = createProfile("First", email, "Customer in North District", "[]");

        // 409: same email in a different case
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Second","email":"%s","description":"Customer elsewhere"}
                                """.formatted(email.toUpperCase())))
                .andExpect(status().isConflict());

        // 400: invalid input
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"description\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No owner\",\"description\":\"x\"}"))
                .andExpect(status().isBadRequest());

        // 404: missing record or owner
        mvc.perform(get("/api/profiles/{id}", 999_999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/{id}", 999_999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/by-owner/{id}", 999_999)).andExpect(status().isNotFound());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Orphan\",\"description\":\"x\",\"ownerId\":999999}"))
                .andExpect(status().isNotFound());

        // Existing owner with no listings: empty array, not 404
        mvc.perform(get("/api/listings/by-owner/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Response is the DTO, not the entity graph
        mvc.perform(get("/api/profiles/{id}", id))
                .andExpect(jsonPath("$.repairRequests").doesNotExist())
                .andExpect(jsonPath("$.email").value(email));
    }
}
