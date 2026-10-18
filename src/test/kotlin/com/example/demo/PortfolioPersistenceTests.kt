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
class PortfolioPersistenceTests {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jwtService: JwtService

    @Test
    fun `projects and certificates persist privately and roll back after test`() {
        val ownerToken = bearer("portfolio-${UUID.randomUUID()}")
        val otherToken = bearer("other-${UUID.randomUUID()}")

        val createdProject = mockMvc.perform(
            post("/api/projects")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"SkillBridge Demo","description":"A learning dashboard","technologies":"Kotlin, React","projectUrl":"https://example.test/project","completedDate":"2026-10-01"}""")
        )
            .andExpect(status().isOk)
            .andReturn()
        val projectId = jsonId(createdProject.response.contentAsString)

        mockMvc.perform(
            get("/api/projects/$projectId")
                .header("Authorization", otherToken)
        ).andExpect(status().isNotFound)

        mockMvc.perform(
            put("/api/projects/$projectId")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Updated Demo","description":"Updated description","technologies":"Kotlin, React, MySQL","projectUrl":"https://example.test/project","completedDate":"2026-10-02"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("Updated Demo"))

        mockMvc.perform(
            get("/api/projects")
                .header("Authorization", ownerToken)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))

        val createdAchievement = mockMvc.perform(
            post("/api/achievements")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"CERTIFICATE","title":"SQL Foundations","issuer":"Example Academy","credentialUrl":"https://example.test/cert","issuedDate":"2026-09-20"}""")
        )
            .andExpect(status().isOk)
            .andReturn()
        val achievementId = jsonId(createdAchievement.response.contentAsString)

        mockMvc.perform(
            put("/api/achievements/$achievementId")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"ACHIEVEMENT","title":"SQL Analysis Project","issuer":"Course capstone","issuedDate":"2026-09-21"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.kind").value("ACHIEVEMENT"))

        mockMvc.perform(
            get("/api/achievements")
                .header("Authorization", otherToken)
        ).andExpect(status().isOk).andExpect(jsonPath("$.length()").value(0))

        mockMvc.perform(
            delete("/api/projects/$projectId")
                .header("Authorization", ownerToken)
        ).andExpect(status().isNoContent)

        mockMvc.perform(
            delete("/api/achievements/$achievementId")
                .header("Authorization", ownerToken)
        ).andExpect(status().isNoContent)
    }

    private fun bearer(username: String) = "Bearer ${jwtService.generateToken(username)}"

    private fun jsonId(json: String): String =
        Regex("\"id\"\\s*:\\s*(\\d+)")
            .find(json)
            ?.groupValues
            ?.get(1)
            ?: throw AssertionError("Expected a persisted record ID")
}
