package com.example.stockflow.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.util.Set;

public final class UserManagement {
    private UserManagement() {}

    public enum UserRole { ADMIN, WAREHOUSE_STAFF, SALES_STAFF, USER }

    public record Create(@NotBlank @Size(max = 50) String username,
                         @NotBlank @Email @Size(max = 100) String email,
                         @NotBlank @Size(min = 6, max = 72) @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password,
                         @Size(max = 100) String fullName, @Size(max = 20) String phone,
                         @NotNull UserRole role, Boolean active) {
        @Override public String toString() { return "Create user " + username; }
    }

    public record Update(@NotBlank @Email @Size(max = 100) String email,
                         @Size(max = 100) String fullName, @Size(max = 20) String phone,
                         UserRole role, Boolean active) {}

    public record Details(Long id, String username, String email, String fullName, String phone,
                          boolean active, Set<String> roles) {}
}
