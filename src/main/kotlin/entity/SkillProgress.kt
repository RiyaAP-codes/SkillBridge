package com.example.demo.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "skill_progress")
data class SkillProgress(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false)
    val ownerUsername: String,

    @Column(nullable = false)
    val skillId: Long,

    @Column(nullable = false)
    val proficiencyLevel: String,

    @Column(nullable = false)
    val totalHours: Double,

    @Column(nullable = false)
    val hoursLogged: Double,

    @Column(nullable = false)
    val recordedAt: Instant = Instant.now()
)