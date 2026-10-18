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
class LearningGoalPersistenceTests {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jwtService: JwtService

    @Test
    fun `learning goals and milestones persist privately and roll back after test`() {
        val owner = "goal-test-${UUID.randomUUID()}"
        val ownerToken = bearer(owner)
        val otherToken = bearer("other-${UUID.randomUUID()}")
        val created = mockMvc.perform(
            post("/api/goals")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":"Build a React project","targetSkill":"React","deadline":"2030-05-01"}""")
        )
            .andExpect(status().isOk)
            .andReturn()
        val goalId = jsonId(created.response.contentAsString)

        mockMvc.perform(
            get("/api/goals/$goalId")
                .header("Authorization", otherToken)
        ).andExpect(status().isNotFound)

        val createdMilestone = mockMvc.perform(
            post("/api/goals/$goalId/milestones")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":"Build the UI","hoursLogged":2.5}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.completed").value(false))
            .andReturn()
        val milestoneId = jsonId(createdMilestone.response.contentAsString)

        mockMvc.perform(
            get("/api/goals/$goalId")
                .header("Authorization", ownerToken)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.hoursLogged").value(2.5))

        mockMvc.perform(
            put("/api/goals/$goalId/milestones/$milestoneId")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":"Build and deploy the UI","hoursLogged":4,"completed":true}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.completed").value(true))

        mockMvc.perform(
            get("/api/goals/$goalId/milestones")
                .header("Authorization", ownerToken)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].hoursLogged").value(4.0))

        mockMvc.perform(
            get("/api/goals/$goalId")
                .header("Authorization", ownerToken)
        ).andExpect(status().isOk).andExpect(jsonPath("$.hoursLogged").value(4.0))

        mockMvc.perform(
            delete("/api/goals/$goalId/milestones/$milestoneId")
                .header("Authorization", ownerToken)
        ).andExpect(status().isNoContent)

        mockMvc.perform(
            delete("/api/goals/$goalId")
                .header("Authorization", ownerToken)
        ).andExpect(status().isNoContent)

        mockMvc.perform(
            get("/api/goals/$goalId")
                .header("Authorization", ownerToken)
        ).andExpect(status().isNotFound)
    }

    private fun bearer(username: String) = "Bearer ${jwtService.generateToken(username)}"

    private fun jsonId(json: String): String =
        Regex("\"id\"\\s*:\\s*(\\d+)")
            .find(json)
            ?.groupValues
            ?.get(1)
            ?: throw AssertionError("Expected a persisted record ID")
}
