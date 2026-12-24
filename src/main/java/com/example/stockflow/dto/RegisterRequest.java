package com.example.stockflow.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

@Data
@JsonIgnoreProperties({"roleId", "roles", "isActive"})
public class RegisterRequest {
    @NotBlank(message = "Username is required")
    @Size(max = 50)
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 72)
    @ToString.Exclude
    private String password;

    @Size(max = 100)
    private String fullName;

    @Size(max = 20)
    private String phone;
}
