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
@Table(name = "portfolio_projects")
data class PortfolioProject(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false)
    val ownerUsername: String,

    @field:NotBlank
    @Column(nullable = false)
    val name: String,

    @Column(nullable = false, length = 4000)
    val description: String = "",

    @Column(nullable = false, length = 1000)
    val technologies: String = "",

    @Column(nullable = false, length = 1000)
    val projectUrl: String = "",

    @Column(nullable = false)
    val completedDate: String = "",

    @Column(nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(nullable = false)
    val updatedAt: Instant = Instant.now()
)