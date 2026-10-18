package com.example.demo.controller

import com.example.demo.entity.PortfolioProject
import com.example.demo.entity.StudentAchievement
import com.example.demo.repository.PortfolioProjectRepository
import com.example.demo.repository.StudentAchievementRepository
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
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
class PortfolioController(
    private val projectRepository: PortfolioProjectRepository,
    private val achievementRepository: StudentAchievementRepository
) {

    @GetMapping("/api/projects")
    fun projects(principal: Principal): List<PortfolioProject> =
        projectRepository.findAllByOwnerUsernameOrderByUpdatedAtDesc(principal.name)

    @GetMapping("/api/projects/{id}")
    fun project(@PathVariable id: Long, principal: Principal): PortfolioProject =
        projectRepository.findByIdAndOwnerUsername(id, principal.name).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }

    @PostMapping("/api/projects")
    fun createProject(
        @Valid @RequestBody request: ProjectRequest,
        principal: Principal
    ): PortfolioProject {
        val now = Instant.now()
        return projectRepository.save(
            PortfolioProject(
                ownerUsername = principal.name,
                name = request.name.trim(),
                description = request.description.trim(),
                technologies = request.technologies.trim(),
                projectUrl = request.projectUrl.trim(),
                completedDate = request.completedDate,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    @PutMapping("/api/projects/{id}")
    fun updateProject(
        @PathVariable id: Long,
        @Valid @RequestBody request: ProjectRequest,
        principal: Principal
    ): PortfolioProject {
        val existing = projectRepository.findByIdAndOwnerUsername(id, principal.name).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }
        return projectRepository.save(
            existing.copy(
                name = request.name.trim(),
                description = request.description.trim(),
                technologies = request.technologies.trim(),
                projectUrl = request.projectUrl.trim(),
                completedDate = request.completedDate,
                updatedAt = Instant.now()
            )
        )
    }

    @DeleteMapping("/api/projects/{id}")
    fun deleteProject(@PathVariable id: Long, principal: Principal): ResponseEntity<Void> {
        val existing = projectRepository.findByIdAndOwnerUsername(id, principal.name).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }
        projectRepository.delete(existing)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/api/achievements")
    fun achievements(principal: Principal): List<StudentAchievement> =
        achievementRepository.findAllByOwnerUsernameOrderByUpdatedAtDesc(principal.name)

    @GetMapping("/api/achievements/{id}")
    fun achievement(@PathVariable id: Long, principal: Principal): StudentAchievement =
        achievementRepository.findByIdAndOwnerUsername(id, principal.name).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Achievement not found")
        }

    @PostMapping("/api/achievements")
    fun createAchievement(
        @Valid @RequestBody request: AchievementRequest,
        principal: Principal
    ): StudentAchievement {
        val now = Instant.now()
        return achievementRepository.save(
            StudentAchievement(
                ownerUsername = principal.name,
                kind = request.kind.uppercase(),
                title = request.title.trim(),
                issuer = request.issuer.trim(),
                credentialUrl = request.credentialUrl.trim(),
                issuedDate = request.issuedDate,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    @PutMapping("/api/achievements/{id}")
    fun updateAchievement(
        @PathVariable id: Long,
        @Valid @RequestBody request: AchievementRequest,
        principal: Principal
    ): StudentAchievement {
        val existing = achievementRepository.findByIdAndOwnerUsername(id, principal.name).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Achievement not found")
        }
        return achievementRepository.save(
            existing.copy(
                kind = request.kind.uppercase(),
                title = request.title.trim(),
                issuer = request.issuer.trim(),
                credentialUrl = request.credentialUrl.trim(),
                issuedDate = request.issuedDate,
                updatedAt = Instant.now()
            )
        )
    }

    @DeleteMapping("/api/achievements/{id}")
    fun deleteAchievement(@PathVariable id: Long, principal: Principal): ResponseEntity<Void> {
        val existing = achievementRepository.findByIdAndOwnerUsername(id, principal.name).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Achievement not found")
        }
        achievementRepository.delete(existing)
        return ResponseEntity.noContent().build()
    }
}

data class ProjectRequest(
    @field:NotBlank
    val name: String,
    val description: String = "",
    val technologies: String = "",
    val projectUrl: String = "",
    @field:Pattern(regexp = "^$|\\d{4}-\\d{2}-\\d{2}")
    val completedDate: String = ""
)

data class AchievementRequest(
    @field:Pattern(regexp = "(?i)CERTIFICATE|ACHIEVEMENT")
    val kind: String = "CERTIFICATE",
    @field:NotBlank
    val title: String,
    val issuer: String = "",
    val credentialUrl: String = "",
    @field:Pattern(regexp = "^$|\\d{4}-\\d{2}-\\d{2}")
    val issuedDate: String = ""
)