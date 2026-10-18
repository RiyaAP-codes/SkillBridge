package com.example.demo.controller

import com.example.demo.service.RoleOption
import com.example.demo.service.SkillGapAnalysis
import com.example.demo.service.SkillGapService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
@RequestMapping("/api/skill-gaps")
class SkillGapController(private val skillGapService: SkillGapService) {

    @GetMapping("/roles")
    fun roles(): List<RoleOption> = skillGapService.roleOptions()

    @GetMapping
    fun analyze(
        @RequestParam role: String,
        principal: Principal
    ): SkillGapAnalysis = skillGapService.analyze(role, principal.name)
}