package com.example.demo

import com.example.demo.entity.Internship
import com.example.demo.entity.User
import com.example.demo.repository.InternshipRepository
import com.example.demo.repository.StudentRepository
import com.example.demo.repository.UserRepository
import com.example.demo.service.JwtService
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.Optional

@SpringBootTest
@AutoConfigureMockMvc
class InternshipApiTests {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jwtService: JwtService

    @field:MockitoBean
    private lateinit var internshipRepository: InternshipRepository

    @field:MockitoBean
    private lateinit var userRepository: UserRepository

    @field:MockitoBean
    private lateinit var studentRepository: StudentRepository

    @Test
    fun `missing and invalid tokens are unauthorized while valid tokens can list internships`() {
        mockMvc.perform(get("/api/internships"))
            .andExpect(status().isUnauthorized)

        mockMvc.perform(
            get("/api/internships")
                .header("Authorization", "Bearer invalid-token")
        ).andExpect(status().isUnauthorized)

        Mockito.`when`(internshipRepository.findAll()).thenReturn(emptyList())
        mockMvc.perform(
            get("/api/internships")
                .header("Authorization", bearerToken())
        )
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))
    }

    @Test
    fun `login returns a JWT accepted by protected internship routes`() {
        val user = User(
            username = "demo-user",
            password = BCryptPasswordEncoder().encode("correct-password")!!
        )
        Mockito.`when`(userRepository.findByUsername("demo-user"))
            .thenReturn(Optional.of(user))

        val response = mockMvc.perform(
            post("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"username":"demo-user","password":"correct-password"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.token").isNotEmpty)
            .andReturn()

        val token = Regex("\"token\"\\s*:\\s*\"([^\"]+)\"")
            .find(response.response.contentAsString)
            ?.groupValues
            ?.get(1)
            ?: throw AssertionError("Login response did not contain a token")

        Mockito.`when`(internshipRepository.findAll()).thenReturn(emptyList())
        mockMvc.perform(
            get("/api/internships")
                .header("Authorization", "Bearer $token")
        ).andExpect(status().isOk)
    }

    @Test
    fun `invalid login credentials are unauthorized`() {
        Mockito.`when`(userRepository.findByUsername("missing-user"))
            .thenReturn(Optional.empty())

        mockMvc.perform(
            post("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"username":"missing-user","password":"wrong-password"}""")
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `student listing remains public`() {
        Mockito.`when`(studentRepository.findAll()).thenReturn(emptyList())

        mockMvc.perform(get("/api/students"))
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))
    }

    @Test
    fun `vite development origin can preflight bearer requests`() {
        mockMvc.perform(
            options("/api/internships")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization,content-type")
        )
            .andExpect(status().isOk)
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
    }

    @Test
    fun `internship endpoints support create list fetch update and delete`() {
        val token = bearerToken()
        val stored = Internship(
            id = 7L,
            company = "Acme",
            role = "Backend Intern"
        )
        Mockito.`when`(internshipRepository.save(Mockito.any(Internship::class.java)))
            .thenAnswer { invocation ->
                invocation.getArgument<Internship>(0).copy(id = 7L)
            }
        Mockito.`when`(internshipRepository.findAll()).thenReturn(listOf(stored))
        Mockito.`when`(internshipRepository.findById(7L))
            .thenReturn(Optional.of(stored))

        mockMvc.perform(
            post("/api/internships")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"company":"Acme","role":"Backend Intern"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(7))

        mockMvc.perform(
            get("/api/internships")
                .header("Authorization", token)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].company").value("Acme"))

        mockMvc.perform(
            get("/api/internships/7")
                .header("Authorization", token)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.role").value("Backend Intern"))

        mockMvc.perform(
            put("/api/internships/7")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"company":"Acme","role":"Platform Intern"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.role").value("Platform Intern"))

        mockMvc.perform(
            delete("/api/internships/7")
                .header("Authorization", token)
        ).andExpect(status().isNoContent)

        Mockito.verify(internshipRepository).delete(stored)
    }

    private fun bearerToken(): String =
        "Bearer ${jwtService.generateToken("demo-user")}"
}
