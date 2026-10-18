package com.example.demo.controller

import com.example.demo.entity.Student
import com.example.demo.repository.StudentRepository
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api")
class StudentController(
    private val repository: StudentRepository
) {

    // GET all students
    @GetMapping("/students")
    fun getStudents(): List<Student> {
        return repository.findAll()
    }

    // POST a new student
    @PostMapping("/students")
    fun addStudent(@RequestBody student: Student): Student {
        return repository.save(student)
    }
}