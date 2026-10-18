package com.example.demo.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "goal_milestones")
data class GoalMilestone(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false)
    val ownerUsername: String,

    @Column(nullable = false)
    val goalId: Long,

    @Column(nullable = false)
    val title: String,

    @Column(nullable = false)
    val completed: Boolean = false,

    @Column(nullable = false)
    val hoursLogged: Double = 0.0,

    @Column(nullable = false)
    val createdAt: Instant = Instant.now()
)