package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.PageResponse;
import com.example.stockflow.dto.UserManagement.*;
import com.example.stockflow.service.UserManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserManagementController {

    private final UserManagementService users;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<Details>>> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) Boolean active, @RequestParam(required = false) UserRole role,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy, @RequestParam(defaultValue = "asc") String sortDir) {
        return ApiResponse.ok("Fetched users", PageResponse.from(users.list(search, active, role, page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Details>> detail(@PathVariable @Positive Long id) {
        return ApiResponse.ok("Fetched user", users.find(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Details>> create(@Valid @RequestBody Create dto) {
        return ApiResponse.created("User created", users.create(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Details>> update(@PathVariable @Positive Long id, @Valid @RequestBody Update dto,
            Principal actor) {
        return ApiResponse.ok("User updated", users.update(id, dto, actor.getName()));
    }
}
