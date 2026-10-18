package com.example.demo.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.validation.constraints.NotBlank
import java.time.Instant

@Entity
@Table(name = "learning_goals")
data class LearningGoal(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false)
    val ownerUsername: String,

    @field:NotBlank
    @Column(nullable = false)
    val title: String,

    @field:NotBlank
    @Column(nullable = false)
    val targetSkill: String,

    @Column(nullable = false, length = 2000)
    val description: String = "",

    @Column(nullable = false)
    val deadline: String = "",

    @Column(nullable = false)
    val completed: Boolean = false,

    @Column(nullable = false)
    val hoursLogged: Double = 0.0,

    @Column(nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(nullable = false)
    val updatedAt: Instant = Instant.now()
)