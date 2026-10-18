package com.example.demo.repository

import com.example.demo.entity.StudentAchievement
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface StudentAchievementRepository : JpaRepository<StudentAchievement, Long> {
    fun findAllByOwnerUsernameOrderByUpdatedAtDesc(ownerUsername: String): List<StudentAchievement>
    fun findByIdAndOwnerUsername(id: Long, ownerUsername: String): Optional<StudentAchievement>
}