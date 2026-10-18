package com.example.demo.repository

import com.example.demo.entity.SkillProgress
import org.springframework.data.jpa.repository.JpaRepository

interface SkillProgressRepository : JpaRepository<SkillProgress, Long> {
    fun findAllBySkillIdAndOwnerUsernameOrderByRecordedAtAsc(
        skillId: Long,
        ownerUsername: String
    ): List<SkillProgress>

    fun deleteAllBySkillIdAndOwnerUsername(skillId: Long, ownerUsername: String)
}