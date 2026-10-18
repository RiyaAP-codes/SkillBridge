package com.example.demo.repository

import com.example.demo.entity.Internship
import org.springframework.data.jpa.repository.JpaRepository

interface InternshipRepository : JpaRepository<Internship, Long>
