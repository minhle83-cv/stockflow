package com.example.stockflow.service;

import com.example.stockflow.dto.UserManagement.Create;
import com.example.stockflow.dto.UserManagement.Details;
import com.example.stockflow.dto.UserManagement.Update;
import com.example.stockflow.dto.UserManagement.UserRole;
import com.example.stockflow.entity.Role;
import com.example.stockflow.entity.User;
import com.example.stockflow.exception.BadRequestException;
import com.example.stockflow.exception.ConflictException;
import com.example.stockflow.exception.ResourceNotFoundException;
import com.example.stockflow.repository.RoleRepository;
import com.example.stockflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserManagementService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    public Page<Details> list(String search, Boolean active, UserRole role, int page, int size, String sortBy, String sortDir) {
        return users.search(search, active, role == null ? null : role.name(),
                PageQuery.of(page, size, sortBy, sortDir, Set.of("id", "username", "email", "fullName")))
                .map(this::detail);
    }

    public Details find(Long id) {
        return detail(account(id));
    }

    @Transactional
    public Details create(Create dto) {
        if (users.existsByUsername(dto.username().trim())) throw new ConflictException("Username already exists");
        if (users.existsByEmail(dto.email())) throw new ConflictException("Email already exists");
        if (dto.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Password must be at most 72 bytes in UTF-8");
        }
        return detail(users.save(User.builder().username(dto.username().trim()).email(dto.email())
                .password(encoder.encode(dto.password())).fullName(dto.fullName()).phone(dto.phone())
                .isActive(!Boolean.FALSE.equals(dto.active())).role(role(dto.role())).build()));
    }

    @Transactional
    public Details update(Long id, Update dto, String actor) {
        User user = account(id);
        if (actor.equalsIgnoreCase(user.getUsername())
                && (Boolean.FALSE.equals(dto.active()) || (dto.role() != null && dto.role() != UserRole.ADMIN))) {
            throw new ConflictException("You cannot disable or remove the administrator role from your own account");
        }
        user.setEmail(dto.email());
        user.setFullName(dto.fullName());
        user.setPhone(dto.phone());
        if (dto.active() != null) user.setIsActive(dto.active());
        if (dto.role() != null) {
            Role selected = role(dto.role());
            user.setRoles(new HashSet<>(Set.of(selected)));
        }
        return detail(user);
    }

    private User account(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    private Role role(UserRole role) {
        return roles.findByName(role.name())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + role));
    }

    private Details detail(User user) {
        Set<String> names = user.getRoles().stream().map(Role::getName).collect(Collectors.toCollection(HashSet::new));
        return new Details(user.getId(), user.getUsername(), user.getEmail(), user.getFullName(), user.getPhone(),
                Boolean.TRUE.equals(user.getIsActive()), names);
    }
}
