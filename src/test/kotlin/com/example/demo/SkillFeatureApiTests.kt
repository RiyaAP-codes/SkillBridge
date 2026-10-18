package com.example.demo

import com.example.demo.entity.Skill
import com.example.demo.entity.SkillProgress
import com.example.demo.repository.SkillProgressRepository
import com.example.demo.repository.SkillRepository
import com.example.demo.service.JwtService
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.Optional

@SpringBootTest
@AutoConfigureMockMvc
class SkillFeatureApiTests {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jwtService: JwtService

    @field:MockitoBean
    private lateinit var skillRepository: SkillRepository

    @field:MockitoBean
    private lateinit var progressRepository: SkillProgressRepository

    @Test
    fun `skill APIs require authentication and isolate records by token subject`() {
        Mockito.`when`(skillRepository.findAllByOwnerUsernameOrderByUpdatedAtDesc("alice"))
            .thenReturn(listOf(skill(owner = "alice", id = 12L)))
        Mockito.`when`(skillRepository.findByIdAndOwnerUsername(12L, "bob"))
            .thenReturn(Optional.empty())

        mockMvc.perform(get("/api/skills"))
            .andExpect(status().isUnauthorized)

        mockMvc.perform(
            get("/api/skills")
                .header("Authorization", token("alice"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].name").value("Python"))
            .andExpect(jsonPath("$[0].ownerUsername").value("alice"))

        mockMvc.perform(
            get("/api/skills/12")
                .header("Authorization", token("bob"))
        ).andExpect(status().isNotFound)

        Mockito.verify(skillRepository).findAllByOwnerUsernameOrderByUpdatedAtDesc("alice")
        Mockito.verify(skillRepository).findByIdAndOwnerUsername(12L, "bob")
    }

    @Test
    fun `skill creation and practice logging persist owner scoped progress`() {
        Mockito.`when`(skillRepository.save(Mockito.any(Skill::class.java)))
            .thenAnswer { invocation -> invocation.getArgument<Skill>(0).copy(id = 41L) }
        Mockito.`when`(skillRepository.findByIdAndOwnerUsername(41L, "alice"))
            .thenReturn(Optional.of(skill(owner = "alice", id = 41L, hours = 2.0)))
        Mockito.`when`(progressRepository.save(Mockito.any(SkillProgress::class.java)))
            .thenAnswer { invocation -> invocation.getArgument<SkillProgress>(0) }

        mockMvc.perform(
            post("/api/skills")
                .header("Authorization", token("alice"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Python","category":"Programming","currentLevel":"BEGINNER","targetLevel":"ADVANCED","hours":2}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(41))

        mockMvc.perform(
            post("/api/skills/41/progress")
                .header("Authorization", token("alice"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"proficiencyLevel":"INTERMEDIATE","hoursLogged":3.5}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.currentLevel").value("INTERMEDIATE"))
            .andExpect(jsonPath("$.hours").value(5.5))

        Mockito.verify(progressRepository, Mockito.times(2))
            .save(Mockito.argThat { it.ownerUsername == "alice" && it.skillId == 41L })
    }

    @Test
    fun `skill gap score explains equal weighted proficiency match`() {
        Mockito.`when`(skillRepository.findAllByOwnerUsernameOrderByUpdatedAtDesc("alice"))
            .thenReturn(listOf(skill(owner = "alice", id = 5L, name = "React", level = "BEGINNER")))

        mockMvc.perform(
            get("/api/skill-gaps")
                .param("role", "Web Developer")
                .header("Authorization", token("alice"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.role").value("Web Developer"))
            .andExpect(jsonPath("$.readinessScore").value(20))
            .andExpect(jsonPath("$.matchedSkills[0].name").value("React"))
            .andExpect(jsonPath("$.missingSkills.length()").value(4))
            .andExpect(jsonPath("$.scoringExplanation").isNotEmpty)
    }

    @Test
    fun `unsupported target roles are rejected`() {
        mockMvc.perform(
            get("/api/skill-gaps")
                .param("role", "Astronaut")
                .header("Authorization", token("alice"))
        ).andExpect(status().isBadRequest)
    }

    private fun token(username: String): String =
        "Bearer ${jwtService.generateToken(username)}"

    private fun skill(
        owner: String,
        id: Long,
        name: String = "Python",
        level: String = "BEGINNER",
        hours: Double = 2.0
    ) = Skill(
        id = id,
        ownerUsername = owner,
        name = name,
        category = "Programming",
        currentLevel = level,
        targetLevel = "ADVANCED",
        hours = hours
    )
}