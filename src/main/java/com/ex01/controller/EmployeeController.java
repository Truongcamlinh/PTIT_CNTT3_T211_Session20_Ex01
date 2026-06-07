package com.ex01.controller;

import com.ex01.dto.EmployeeResponse;
import com.ex01.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping("/me")
    public EmployeeResponse me(Authentication authentication) {
        return employeeService.getByUsername(authentication.getName());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public List<EmployeeResponse> getAll() {
        return employeeService.getAllEmployees();
    }
}
