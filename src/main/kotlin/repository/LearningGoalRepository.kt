package com.example.demo.repository

import com.example.demo.entity.LearningGoal
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface LearningGoalRepository : JpaRepository<LearningGoal, Long> {
    fun findAllByOwnerUsernameOrderByUpdatedAtDesc(ownerUsername: String): List<LearningGoal>
    fun findByIdAndOwnerUsername(id: Long, ownerUsername: String): Optional<LearningGoal>
}