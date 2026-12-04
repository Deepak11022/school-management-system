package com.school.management.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/api/test")
    @PreAuthorize("isAuthenticated()")
    public String testApi() {
        return "School Management System API is working!";
    }
}
