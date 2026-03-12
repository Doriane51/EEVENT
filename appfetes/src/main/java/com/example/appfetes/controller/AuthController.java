package com.example.appfetes.controller;

import com.example.appfetes.dto.LoginRequest;
import com.example.appfetes.dto.RegisterRequest;
import com.example.appfetes.model.User;
import com.example.appfetes.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        try {
            // Vérifier si l'email existe déjà
            if (userRepository.existsByEmail(request.getEmail())) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Cet email est déjà utilisé");
                return ResponseEntity.badRequest().body(error);
            }

            // Créer le nouvel utilisateur
            User user = new User();
            user.setNom(request.getNom());
            user.setEmail(request.getEmail());
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            user.setRole("CLIENT");
            user.setCreatedAt(LocalDateTime.now());

            userRepository.save(user);

            // Ne pas renvoyer le mot de passe
            user.setPassword(null);

            return ResponseEntity.ok(user);

        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Erreur lors de l'inscription");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpSession session) {
        try {
            // Chercher l'utilisateur par email
            User user = userRepository.findByEmail(request.getEmail());

            if (user == null) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Email ou mot de passe incorrect");
                return ResponseEntity.badRequest().body(error);
            }

            // Vérifier le mot de passe
            if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Email ou mot de passe incorrect");
                return ResponseEntity.badRequest().body(error);
            }

            // Stocker en session
            session.setAttribute("userId", user.getId());
            session.setAttribute("userRole", user.getRole());
            session.setAttribute("userName", user.getNom());

            // Ne pas renvoyer le mot de passe
            user.setPassword(null);

            return ResponseEntity.ok(user);

        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Erreur lors de la connexion");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        Map<String, String> message = new HashMap<>();
        message.put("message", "Déconnexion réussie");
        return ResponseEntity.ok(message);
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Non authentifié");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            session.invalidate();
            Map<String, String> error = new HashMap<>();
            error.put("error", "Utilisateur non trouvé");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }

        // Ne pas renvoyer le mot de passe
        user.setPassword(null);

        return ResponseEntity.ok(user);
    }

    @GetMapping("/check")
    public ResponseEntity<?> checkSession(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        Map<String, Boolean> response = new HashMap<>();
        response.put("authenticated", userId != null);
        return ResponseEntity.ok(response);
    }
}