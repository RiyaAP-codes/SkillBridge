package com.example.demo

import com.example.demo.service.JwtService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SkillPersistenceTests {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jwtService: JwtService

    @Test
    fun `skills progress and gap analysis persist per student and roll back after test`() {
        val owner = "skill-test-${UUID.randomUUID()}"
        val ownerToken = bearer(owner)
        val otherToken = bearer("other-${UUID.randomUUID()}")
        val created = mockMvc.perform(
            post("/api/skills")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"React","category":"Development","currentLevel":"BEGINNER","targetLevel":"ADVANCED","hours":2}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.ownerUsername").value(owner))
            .andReturn()

        val id = Regex("\"id\"\\s*:\\s*(\\d+)")
            .find(created.response.contentAsString)
            ?.groupValues
            ?.get(1)
            ?: throw AssertionError("Created skill response did not contain an ID")

        mockMvc.perform(
            get("/api/skills")
                .header("Authorization", otherToken)
        ).andExpect(status().isOk).andExpect(jsonPath("$.length()").value(0))

        mockMvc.perform(
            get("/api/skills/$id/progress")
                .header("Authorization", ownerToken)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].totalHours").value(2.0))

        mockMvc.perform(
            get("/api/skill-gaps")
                .param("role", "Web Developer")
                .header("Authorization", ownerToken)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.readinessScore").value(20))
            .andExpect(jsonPath("$.missingSkills.length()").value(4))

        mockMvc.perform(
            post("/api/skills/$id/progress")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"proficiencyLevel":"INTERMEDIATE","hoursLogged":3.5}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.currentLevel").value("INTERMEDIATE"))
            .andExpect(jsonPath("$.hours").value(5.5))

        mockMvc.perform(
            put("/api/skills/$id")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"React","category":"Development","currentLevel":"ADVANCED","targetLevel":"ADVANCED","hours":5.5}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.currentLevel").value("ADVANCED"))

        mockMvc.perform(
            get("/api/skills/$id/progress")
                .header("Authorization", ownerToken)
        ).andExpect(status().isOk).andExpect(jsonPath("$.length()").value(3))

        mockMvc.perform(
            delete("/api/skills/$id")
                .header("Authorization", ownerToken)
        ).andExpect(status().isNoContent)

        mockMvc.perform(
            get("/api/skills/$id")
                .header("Authorization", ownerToken)
        ).andExpect(status().isNotFound)
    }

    private fun bearer(username: String) = "Bearer ${jwtService.generateToken(username)}"
}
