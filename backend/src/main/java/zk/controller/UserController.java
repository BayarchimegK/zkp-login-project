package zk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import zk.entity.UserEntity;
import zk.repository.UserRepo;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin("*")
public class UserController {

    private final UserRepo userRepo;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody UserEntity user) {
        if (user.getIdentityHash() == null || user.getIdentityHash().isBlank()
                || user.getUsername() == null || user.getUsername().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Missing username or identityHash"));
        }

        Optional<UserEntity> existing = userRepo.findByIdentityHash(user.getIdentityHash());
        if (existing.isPresent()) {
            return ResponseEntity.status(409).body(Map.of("success", false, "error", "User already exists"));
        }

        UserEntity saved = userRepo.save(user);
        return ResponseEntity.ok(Map.of("success", true, "user", Map.of("id", saved.getId(), "username", saved.getUsername(), "identityHash", saved.getIdentityHash())));
    }
}
