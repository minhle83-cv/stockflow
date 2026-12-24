package com.example.stockflow.security;

import com.example.stockflow.entity.User;
import com.example.stockflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        // Chuyển đổi từ com.example.stockflow.entity.User sang UserDetails của Spring Security
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .disabled(!Boolean.TRUE.equals(user.getIsActive()))
                .authorities(user.getRoles().stream()
                        .map(role -> authorityName(role.getName()))
                        .distinct()
                        .map(SimpleGrantedAuthority::new)
                        .toList())
                .build();
    }

    private String authorityName(String storedName) {
        String name = storedName.trim().toUpperCase(Locale.ROOT);
        while (name.startsWith("ROLE_")) {
            name = name.substring("ROLE_".length());
        }
        return "ROLE_" + name;
    }
}