package com.example.demo.controller

import com.example.demo.entity.Internship
import com.example.demo.repository.InternshipRepository
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/internships")
class InternshipController(
	private val repository: InternshipRepository
) {

	@GetMapping
	fun getInternships(): ResponseEntity<List<Internship>> =
		ResponseEntity.ok(repository.findAll())

	@GetMapping("/{id}")
	fun getInternship(@PathVariable id: Long): ResponseEntity<Internship> {
		val internship = repository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()

		return ResponseEntity.ok(internship)
	}

	@PostMapping
	fun createInternship(
		@Valid @RequestBody internship: Internship
	): ResponseEntity<Internship> {
		val created = repository.save(internship.copy(id = null))
		return ResponseEntity.status(HttpStatus.CREATED).body(created)
	}

	@PutMapping("/{id}")
	fun updateInternship(
		@PathVariable id: Long,
		@Valid @RequestBody internship: Internship
	): ResponseEntity<Internship> {
		val existing = repository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()

		val updated = repository.save(internship.copy(id = existing.id))
		return ResponseEntity.ok(updated)
	}

	@DeleteMapping("/{id}")
	fun deleteInternship(@PathVariable id: Long): ResponseEntity<Void> {
		val existing = repository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()

		repository.delete(existing)
		return ResponseEntity.noContent().build()
	}
}
