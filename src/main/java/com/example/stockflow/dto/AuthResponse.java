package com.example.stockflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {

    @ToString.Exclude
    private String accessToken;
    @Builder.Default
    private String tokenType = "Bearer";
    private String username;
    private Set<String> roles;
}