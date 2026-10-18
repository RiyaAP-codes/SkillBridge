package com.example.demo.repository

import com.example.demo.entity.GoalMilestone
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface GoalMilestoneRepository : JpaRepository<GoalMilestone, Long> {
    fun findAllByGoalIdAndOwnerUsernameOrderByCreatedAtAsc(
        goalId: Long,
        ownerUsername: String
    ): List<GoalMilestone>

    fun findByIdAndGoalIdAndOwnerUsername(
        id: Long,
        goalId: Long,
        ownerUsername: String
    ): Optional<GoalMilestone>

    fun deleteAllByGoalIdAndOwnerUsername(goalId: Long, ownerUsername: String)
}