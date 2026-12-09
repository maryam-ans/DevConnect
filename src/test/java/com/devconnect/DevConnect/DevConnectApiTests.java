package com.devconnect.DevConnect;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:devconnect-api;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class DevConnectApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void developerAndProjectEndpointsUseDtosAndPersistRelationships() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        MvcResult ownerResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(developerJson("Owner", "owner" + suffix + "@example.test", "555" + suffix,
                                "[\"Java\"]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skills[0]").value("Java"))
                .andExpect(jsonPath("$.ownedProjects").doesNotExist())
                .andReturn();
        long ownerId = idFrom(ownerResult);

        MvcResult memberResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(developerJson("Member", "member" + suffix + "@example.test", "556" + suffix,
                                "[]")))
                .andExpect(status().isCreated())
                .andReturn();
        long memberId = idFrom(memberResult);

        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").isNotEmpty());
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ownerId));
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "missing"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(patch("/api/v1/developers/{id}", ownerId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"city\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Owner"))
                .andExpect(jsonPath("$.city").doesNotExist());
        mockMvc.perform(get("/api/v1/developers/{id}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner" + suffix + "@example.test"));
        mockMvc.perform(put("/api/v1/developers/{id}", ownerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Owner Updated\",\"email\":\"owner" + suffix
                                + "@example.test\",\"phoneNumber\":\"555" + suffix
                                + "\",\"bio\":\"Updated profile\",\"skills\":[\"Kotlin\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Owner Updated"))
                .andExpect(jsonPath("$.skills[0]").value("Kotlin"));
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(developerJson("Duplicate", "owner" + suffix + "@example.test",
                                "999" + suffix, "[]")))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/developers/999999999"))
                .andExpect(status().isNotFound());

        MvcResult projectResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectTitle\":\"API Test\",\"projectDescription\":\"Test project\","
                                + "\"skills\":[\"Spring\"],\"ownerId\":" + ownerId
                                + ",\"memberIds\":[" + memberId + "],\"gitHubUrl\":\"https://example.test/repo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(ownerId))
                .andExpect(jsonPath("$.memberIds[0]").value(memberId))
                .andExpect(jsonPath("$.projectOwner").doesNotExist())
                .andReturn();
        long projectId = idFrom(projectResult);

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "spring"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(projectId));
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(projectId));
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectCreatedAt").exists());

        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"projectTitle\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("Updated"))
                .andExpect(jsonPath("$.gitHubUrl").value("https://example.test/repo"));
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"gitHubUrl\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gitHubUrl").doesNotExist());
        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectTitle\":\"Replaced\",\"projectDescription\":\"Replaced project\","
                                + "\"skills\":[],\"ownerId\":" + ownerId + ",\"memberIds\":[],\"gitHubUrl\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("Replaced"))
                .andExpect(jsonPath("$.memberIds").isEmpty());
        mockMvc.perform(get("/api/v1/projects/999999999"))
                .andExpect(status().isNotFound());
    }

    private String developerJson(String name, String email, String phone, String skills) {
        return "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"phoneNumber\":\"" + phone
                + "\",\"bio\":\"API test profile\",\"skills\":" + skills + "}";
    }

    private long idFrom(MvcResult result) throws Exception {
        Matcher matcher = Pattern.compile("\"(?:id|projectId)\"\\s*:\\s*(\\d+)")
                .matcher(result.getResponse().getContentAsString());
        if (!matcher.find()) {
            throw new AssertionError("Response did not contain a generated ID");
        }
        return Long.parseLong(matcher.group(1));
    }
}
