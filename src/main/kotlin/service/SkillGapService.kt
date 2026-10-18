package com.example.demo.service

import com.example.demo.entity.Skill
import com.example.demo.repository.SkillRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import kotlin.math.roundToInt

private val proficiencyRank = mapOf("BEGINNER" to 1, "INTERMEDIATE" to 2, "ADVANCED" to 3)

private data class RoleRequirement(val name: String, val level: String)

private data class RoleDefinition(val name: String, val requirements: List<RoleRequirement>)

data class RoleOption(val id: String, val name: String, val requiredSkills: List<String>)

data class SkillGapItem(
    val name: String,
    val requiredLevel: String,
    val currentLevel: String?,
    val progressPercent: Int
)

data class SkillGapAnalysis(
    val role: String,
    val readinessScore: Int,
    val matchedSkills: List<SkillGapItem>,
    val missingSkills: List<SkillGapItem>,
    val proficiencyGaps: List<SkillGapItem>,
    val recommendations: List<String>,
    val scoringExplanation: String
)

@Service
class SkillGapService(private val skillRepository: SkillRepository) {

    private val roles = listOf(
        RoleDefinition(
            "Data Analyst",
            listOf(
                RoleRequirement("SQL", "INTERMEDIATE"),
                RoleRequirement("Excel", "INTERMEDIATE"),
                RoleRequirement("Python", "BEGINNER"),
                RoleRequirement("Data Visualization", "INTERMEDIATE"),
                RoleRequirement("Statistics", "BEGINNER")
            )
        ),
        RoleDefinition(
            "Python Developer",
            listOf(
                RoleRequirement("Python", "INTERMEDIATE"),
                RoleRequirement("Git", "BEGINNER"),
                RoleRequirement("REST APIs", "INTERMEDIATE"),
                RoleRequirement("SQL", "BEGINNER"),
                RoleRequirement("Testing", "BEGINNER")
            )
        ),
        RoleDefinition(
            "Web Developer",
            listOf(
                RoleRequirement("HTML", "INTERMEDIATE"),
                RoleRequirement("CSS", "INTERMEDIATE"),
                RoleRequirement("JavaScript", "INTERMEDIATE"),
                RoleRequirement("React", "BEGINNER"),
                RoleRequirement("Git", "BEGINNER")
            )
        )
    )

    fun roleOptions(): List<RoleOption> = roles.map { role ->
        RoleOption(
            id = role.name,
            name = role.name,
            requiredSkills = role.requirements.map { "${it.name} (${it.level.lowercase().replaceFirstChar(Char::uppercase)})" }
        )
    }

    fun analyze(roleName: String, ownerUsername: String): SkillGapAnalysis {
        val role = roles.firstOrNull { it.name.equals(roleName, ignoreCase = true) }
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a supported target role")
        val skills = skillRepository.findAllByOwnerUsernameOrderByUpdatedAtDesc(ownerUsername)
            .associateBy { normalize(it.name) }
        val items = role.requirements.map { requirement ->
            val currentSkill = skills[normalize(requirement.name)]
            val currentRank = currentSkill?.let { proficiencyRank[it.currentLevel.uppercase()] } ?: 0
            val requiredRank = proficiencyRank.getValue(requirement.level)
            SkillGapItem(
                name = requirement.name,
                requiredLevel = requirement.level,
                currentLevel = currentSkill?.currentLevel,
                progressPercent = ((currentRank.toDouble() / requiredRank).coerceAtMost(1.0) * 100).roundToInt()
            )
        }
        val matched = items.filter { item ->
            (proficiencyRank[item.currentLevel?.uppercase()] ?: 0) >= proficiencyRank.getValue(item.requiredLevel)
        }
        val missing = items.filter { it.currentLevel == null }
        val gaps = items.filter { item ->
            item.currentLevel != null && (proficiencyRank[item.currentLevel.uppercase()] ?: 0) < proficiencyRank.getValue(item.requiredLevel)
        }
        val readiness = (items.sumOf { it.progressPercent } / items.size.toDouble()).roundToInt()
        val recommendations = (missing + gaps).take(4).map { item ->
            if (item.currentLevel == null) {
                "Add ${item.name} to your skills and log a first practice session."
            } else {
                "Build ${item.name} from ${item.currentLevel.lowercase().replaceFirstChar(Char::uppercase)} toward ${item.requiredLevel.lowercase().replaceFirstChar(Char::uppercase)}."
            }
        }
        return SkillGapAnalysis(
            role = role.name,
            readinessScore = readiness,
            matchedSkills = matched,
            missingSkills = missing,
            proficiencyGaps = gaps,
            recommendations = recommendations,
            scoringExplanation = "Each role skill contributes equally. A skill earns min(current level / required level, 1) of its points; Beginner, Intermediate, Advanced are 1, 2, 3. Missing skills score zero. Rounded to the nearest whole percent."
        )
    }

    private fun normalize(value: String): String = value.trim().lowercase()
}

private fun normalize(value: String): String = value.trim().lowercase()