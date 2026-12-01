package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.UserDTO;
import com.iatechnology.platform.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ─── USER PROFILE ───────────────────────────────────────────────────────

    @GetMapping("/user/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserDTO> getProfile(Authentication authentication) {
        com.iatechnology.platform.entity.User user = (com.iatechnology.platform.entity.User) authentication.getPrincipal();
        return ResponseEntity.ok(userService.getUserProfile(user.getEmail()));
    }

    @PutMapping("/user/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserDTO> updateProfile(Authentication authentication, @RequestBody UserDTO dto) {
        com.iatechnology.platform.entity.User user = (com.iatechnology.platform.entity.User) authentication.getPrincipal();
        return ResponseEntity.ok(userService.updateProfile(user.getEmail(), dto));
    }

    public record PasswordChange(String ancien, String nouveau) {}

    /** Changement de son propre mot de passe : l'ancien est exigé. */
    @PutMapping("/user/password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.Map<String, String>> changePassword(Authentication authentication,
                                                                        @RequestBody PasswordChange body) {
        com.iatechnology.platform.entity.User user = (com.iatechnology.platform.entity.User) authentication.getPrincipal();
        userService.changePassword(user.getEmail(), body.ancien(), body.nouveau());
        return ResponseEntity.ok(java.util.Map.of("message", "Mot de passe modifié."));
    }

    // ─── ADMIN ──────────────────────────────────────────────────────────────

    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/admin/users/{id}/role")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<UserDTO> updateUserRole(@PathVariable("id") Long id, @RequestParam("role") String role,
                                                  Authentication auth) {
        requireOther(id, auth);
        return ResponseEntity.ok(userService.updateUserRole(id, role));
    }

    @PutMapping("/admin/users/{id}/actif")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<UserDTO> setActive(@PathVariable("id") Long id, @RequestParam("valeur") boolean valeur,
                                             Authentication auth) {
        requireOther(id, auth);
        return ResponseEntity.ok(userService.setActive(id, valeur));
    }

    /** Un administrateur ne peut ni se désactiver, ni changer son rôle, ni se supprimer : il resterait sans accès. */
    private static void requireOther(Long id, Authentication auth) {
        if (auth.getPrincipal() instanceof com.iatechnology.platform.entity.User me && id.equals(me.getId())) {
            throw new IllegalArgumentException("Action impossible sur votre propre compte.");
        }
    }

    @DeleteMapping("/admin/users/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable("id") Long id, Authentication auth) {
        requireOther(id, auth);
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
