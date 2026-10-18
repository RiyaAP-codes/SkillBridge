package com.example.demo.repository

import com.example.demo.entity.Skill
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface SkillRepository : JpaRepository<Skill, Long> {
    fun findAllByOwnerUsernameOrderByUpdatedAtDesc(ownerUsername: String): List<Skill>
    fun findByIdAndOwnerUsername(id: Long, ownerUsername: String): Optional<Skill>
}