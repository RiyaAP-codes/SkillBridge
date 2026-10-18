package com.example.demo.repository

import com.example.demo.entity.PortfolioProject
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface PortfolioProjectRepository : JpaRepository<PortfolioProject, Long> {
    fun findAllByOwnerUsernameOrderByUpdatedAtDesc(ownerUsername: String): List<PortfolioProject>
    fun findByIdAndOwnerUsername(id: Long, ownerUsername: String): Optional<PortfolioProject>
}