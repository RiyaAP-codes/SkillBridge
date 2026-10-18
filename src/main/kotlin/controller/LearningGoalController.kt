package com.example.demo.controller

import com.example.demo.entity.GoalMilestone
import com.example.demo.entity.LearningGoal
import com.example.demo.repository.GoalMilestoneRepository
import com.example.demo.repository.LearningGoalRepository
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
@RequestMapping("/api/goals")
class LearningGoalController(
    private val goalRepository: LearningGoalRepository,
    private val milestoneRepository: GoalMilestoneRepository
) {

    @GetMapping
    fun list(principal: Principal): List<LearningGoal> =
        goalRepository.findAllByOwnerUsernameOrderByUpdatedAtDesc(principal.name)

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long, principal: Principal): LearningGoal =
        findOwnedGoal(id, principal.name)

    @PostMapping
    fun create(
        @Valid @RequestBody request: GoalRequest,
        principal: Principal
    ): LearningGoal {
        val now = Instant.now()
        return goalRepository.save(
            LearningGoal(
                ownerUsername = principal.name,
                title = request.title.trim(),
                targetSkill = request.targetSkill.trim(),
                description = request.description.trim(),
                deadline = request.deadline,
                completed = request.completed,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: GoalRequest,
        principal: Principal
    ): LearningGoal {
        val existing = findOwnedGoal(id, principal.name)
        return goalRepository.save(
            existing.copy(
                title = request.title.trim(),
                targetSkill = request.targetSkill.trim(),
                description = request.description.trim(),
                deadline = request.deadline,
                completed = request.completed,
                updatedAt = Instant.now()
            )
        )
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long, principal: Principal): ResponseEntity<Void> {
        val goal = findOwnedGoal(id, principal.name)
        goal.id?.let { milestoneRepository.deleteAllByGoalIdAndOwnerUsername(it, principal.name) }
        goalRepository.delete(goal)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/{id}/milestones")
    fun milestones(@PathVariable id: Long, principal: Principal): List<GoalMilestone> {
        val goal = findOwnedGoal(id, principal.name)
        return milestoneRepository.findAllByGoalIdAndOwnerUsernameOrderByCreatedAtAsc(
            goal.id!!,
            principal.name
        )
    }

    @PostMapping("/{id}/milestones")
    fun addMilestone(
        @PathVariable id: Long,
        @Valid @RequestBody request: MilestoneRequest,
        principal: Principal
    ): GoalMilestone {
        val goal = findOwnedGoal(id, principal.name)
        val saved = milestoneRepository.save(
            GoalMilestone(
                ownerUsername = principal.name,
                goalId = goal.id!!,
                title = request.title.trim(),
                completed = request.completed,
                hoursLogged = request.hoursLogged
            )
        )
        refreshHours(goal)
        return saved
    }

    @PutMapping("/{goalId}/milestones/{milestoneId}")
    fun updateMilestone(
        @PathVariable goalId: Long,
        @PathVariable milestoneId: Long,
        @Valid @RequestBody request: MilestoneRequest,
        principal: Principal
    ): GoalMilestone {
        val goal = findOwnedGoal(goalId, principal.name)
        val milestone = milestoneRepository.findByIdAndGoalIdAndOwnerUsername(
            milestoneId,
            goal.id!!,
            principal.name
        ).orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Milestone not found") }
        val saved = milestoneRepository.save(
            milestone.copy(
                title = request.title.trim(),
                completed = request.completed,
                hoursLogged = request.hoursLogged
            )
        )
        refreshHours(goal)
        return saved
    }

    @DeleteMapping("/{goalId}/milestones/{milestoneId}")
    fun deleteMilestone(
        @PathVariable goalId: Long,
        @PathVariable milestoneId: Long,
        principal: Principal
    ): ResponseEntity<Void> {
        val goal = findOwnedGoal(goalId, principal.name)
        val milestone = milestoneRepository.findByIdAndGoalIdAndOwnerUsername(
            milestoneId,
            goal.id!!,
            principal.name
        ).orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Milestone not found") }
        milestoneRepository.delete(milestone)
        refreshHours(goal)
        return ResponseEntity.noContent().build()
    }

    private fun findOwnedGoal(id: Long, ownerUsername: String): LearningGoal =
        goalRepository.findByIdAndOwnerUsername(id, ownerUsername).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Learning goal not found")
        }

    private fun refreshHours(goal: LearningGoal) {
        val totalHours = milestoneRepository
            .findAllByGoalIdAndOwnerUsernameOrderByCreatedAtAsc(goal.id!!, goal.ownerUsername)
            .sumOf { it.hoursLogged }
        goalRepository.save(goal.copy(hoursLogged = totalHours, updatedAt = Instant.now()))
    }
}

data class GoalRequest(
    @field:NotBlank
    val title: String,
    @field:NotBlank
    val targetSkill: String,
    val description: String = "",
    @field:Pattern(regexp = "^$|\\d{4}-\\d{2}-\\d{2}")
    val deadline: String = "",
    val completed: Boolean = false
)

data class MilestoneRequest(
    @field:NotBlank
    val title: String,
    val completed: Boolean = false,
    @field:PositiveOrZero
    val hoursLogged: Double = 0.0
)