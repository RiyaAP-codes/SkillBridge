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

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InternshipPersistenceTests {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jwtService: JwtService

    @Test
    fun `internship CRUD persists through MySQL within a rollback-only test transaction`() {
        val token = "Bearer ${jwtService.generateToken("mysql-crud-test")}"
        val created = mockMvc.perform(
            post("/api/internships")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"company":"Test Company","role":"Test Intern"}""")
        )
            .andExpect(status().isCreated)
            .andReturn()

        val id = Regex("\"id\"\\s*:\\s*(\\d+)")
            .find(created.response.contentAsString)
            ?.groupValues
            ?.get(1)
            ?: throw AssertionError("Created internship response did not contain an ID")

        mockMvc.perform(
            get("/api/internships")
                .header("Authorization", token)
        ).andExpect(status().isOk)

        mockMvc.perform(
            get("/api/internships/$id")
                .header("Authorization", token)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.company").value("Test Company"))

        mockMvc.perform(
            put("/api/internships/$id")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"company":"Updated Company","role":"Platform Intern"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.role").value("Platform Intern"))

        mockMvc.perform(
            delete("/api/internships/$id")
                .header("Authorization", token)
        ).andExpect(status().isNoContent)

        mockMvc.perform(
            get("/api/internships/$id")
                .header("Authorization", token)
        ).andExpect(status().isNotFound)
    }
}
