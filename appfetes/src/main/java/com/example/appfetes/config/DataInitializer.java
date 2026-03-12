package com.example.appfetes.config;

import com.example.appfetes.model.User;
import com.example.appfetes.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Créer un admin par défaut s'il n'existe pas
        if (userRepository.findByEmail("admin@appfetes.com") == null) {
            User admin = new User();
            admin.setNom("Administrateur");
            admin.setEmail("admin@appfetes.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole("ADMIN");
            userRepository.save(admin);
            System.out.println("Admin créé avec succès !");
        }
    }
}