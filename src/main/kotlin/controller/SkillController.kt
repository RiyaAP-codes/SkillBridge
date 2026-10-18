package com.example.demo.controller

import com.example.demo.entity.Skill
import com.example.demo.entity.SkillProgress
import com.example.demo.repository.SkillProgressRepository
import com.example.demo.repository.SkillRepository
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.PositiveOrZero
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.security.Principal
import java.time.Instant

@RestController
@RequestMapping("/api/skills")
class SkillController(
    private val skillRepository: SkillRepository,
    private val progressRepository: SkillProgressRepository
) {

    @GetMapping
    fun list(principal: Principal): List<Skill> =
        skillRepository.findAllByOwnerUsernameOrderByUpdatedAtDesc(principal.name)

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long, principal: Principal): Skill =
        findOwnedSkill(id, principal.name)

    @PostMapping
    fun create(
        @Valid @RequestBody request: SkillRequest,
        principal: Principal
    ): Skill {
        val now = Instant.now()
        val skill = skillRepository.save(
            Skill(
                ownerUsername = principal.name,
                name = request.name.trim(),
                category = request.category.trim().ifBlank { "General" },
                currentLevel = request.currentLevel.uppercase(),
                targetLevel = request.targetLevel.uppercase(),
                hours = request.hours,
                createdAt = now,
                updatedAt = now
            )
        )
        saveProgress(skill, request.hours)
        return skill
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: SkillRequest,
        principal: Principal
    ): Skill {
        val existing = findOwnedSkill(id, principal.name)
        val hoursLogged = (request.hours - existing.hours).coerceAtLeast(0.0)
        val progressChanged =
            request.currentLevel.uppercase() != existing.currentLevel ||
                request.hours != existing.hours
        val updated = skillRepository.save(
            existing.copy(
                name = request.name.trim(),
                category = request.category.trim().ifBlank { "General" },
                currentLevel = request.currentLevel.uppercase(),
                targetLevel = request.targetLevel.uppercase(),
                hours = request.hours,
                updatedAt = Instant.now()
            )
        )
        if (progressChanged) {
            saveProgress(updated, hoursLogged)
        }
        return updated
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long, principal: Principal): ResponseEntity<Void> {
        val skill = findOwnedSkill(id, principal.name)
        skill.id?.let { skillId ->
            progressRepository.deleteAllBySkillIdAndOwnerUsername(skillId, principal.name)
        }
        skillRepository.delete(skill)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/{id}/progress")
    fun progress(@PathVariable id: Long, principal: Principal): List<SkillProgress> {
        val skill = findOwnedSkill(id, principal.name)
        return progressRepository.findAllBySkillIdAndOwnerUsernameOrderByRecordedAtAsc(
            skill.id!!,
            principal.name
        )
    }

    @PostMapping("/{id}/progress")
    fun logProgress(
        @PathVariable id: Long,
        @Valid @RequestBody request: SkillProgressRequest,
        principal: Principal
    ): Skill {
        val existing = findOwnedSkill(id, principal.name)
        val updated = skillRepository.save(
            existing.copy(
                currentLevel = request.proficiencyLevel.uppercase(),
                hours = existing.hours + request.hoursLogged,
                updatedAt = Instant.now()
            )
        )
        saveProgress(updated, request.hoursLogged)
        return updated
    }

    private fun findOwnedSkill(id: Long, ownerUsername: String): Skill =
        skillRepository.findByIdAndOwnerUsername(id, ownerUsername).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Skill not found")
        }

    private fun saveProgress(skill: Skill, hoursLogged: Double) {
        progressRepository.save(
            SkillProgress(
                ownerUsername = skill.ownerUsername,
                skillId = skill.id!!,
                proficiencyLevel = skill.currentLevel,
                totalHours = skill.hours,
                hoursLogged = hoursLogged
            )
        )
    }
}

data class SkillRequest(
    @field:NotBlank
    val name: String,
    val category: String = "General",
    @field:Pattern(regexp = "(?i)BEGINNER|INTERMEDIATE|ADVANCED")
    val currentLevel: String = "BEGINNER",
    @field:Pattern(regexp = "(?i)BEGINNER|INTERMEDIATE|ADVANCED")
    val targetLevel: String = "INTERMEDIATE",
    @field:PositiveOrZero
    val hours: Double = 0.0
)

data class SkillProgressRequest(
    @field:Pattern(regexp = "(?i)BEGINNER|INTERMEDIATE|ADVANCED")
    val proficiencyLevel: String,
    @field:PositiveOrZero
    val hoursLogged: Double
)