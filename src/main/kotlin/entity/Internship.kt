package com.example.demo.entity

import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.validation.constraints.NotBlank

@Entity
data class Internship(
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	val id: Long? = null,

	@field:NotBlank
	val company: String,

	@field:NotBlank
	val role: String,

	val requiredSkills: String = "",
	val status: String = "APPLIED",
	val deadline: String = "",
	val jobUrl: String = ""
)
