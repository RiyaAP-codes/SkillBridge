package com.example.demo.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "student_achievements")
data class StudentAchievement(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false)
    val ownerUsername: String,

    @Column(nullable = false)
    val kind: String,

    @Column(nullable = false)
    val title: String,

    @Column(nullable = false)
    val issuer: String = "",

    @Column(nullable = false, length = 1000)
    val credentialUrl: String = "",

    @Column(nullable = false)
    val issuedDate: String = "",

    @Column(nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(nullable = false)
    val updatedAt: Instant = Instant.now()
)