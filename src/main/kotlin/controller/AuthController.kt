package com.example.demo.controller

import com.example.demo.entity.User
import com.example.demo.repository.UserRepository
import com.example.demo.service.JwtService
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

@RestController
class AuthController(
    private val repository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService
) {

    @PostMapping("/register")
    fun register(@RequestBody user: User): String {

        user.password = passwordEncoder.encode(user.password)!!

        repository.save(user)

        return "User registered successfully"
    }

    @PostMapping("/login")
    fun login(
        @RequestBody request: LoginRequest
    ): Map<String, String> {

        val user = repository.findByUsername(request.username)
            .orElseThrow {
                ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password"
                )
            }

        if (!passwordEncoder.matches(
                request.password,
                user.password
            )
        ) {
            throw ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid username or password"
            )
        }

        val token = jwtService.generateToken(user.username)

        return mapOf("token" to token)
    }
}

data class LoginRequest(
    val username: String,
    val password: String
)