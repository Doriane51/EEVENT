package com.example.appfetes.controller;

import com.example.appfetes.model.Salle;
import com.example.appfetes.repository.SalleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/salles")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
public class SalleController {

    @Autowired
    private SalleRepository salleRepository;

    // GET toutes les salles (accessible à tous)
    @GetMapping
    public List<Salle> getAllSalles() {
        return salleRepository.findAll();
    }

    // GET une salle par ID (accessible à tous)
    @GetMapping("/{id}")
    public ResponseEntity<?> getSalleById(@PathVariable Long id) {
        Optional<Salle> salle = salleRepository.findById(id);
        if (salle.isPresent()) {
            return ResponseEntity.ok(salle.get());
        } else {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Salle non trouvée");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }

    // POST créer une salle (admin seulement)
    @PostMapping
    public ResponseEntity<?> createSalle(@RequestBody Salle salle, HttpSession session) {
        // Vérifier si l'utilisateur est admin
        String userRole = (String) session.getAttribute("userRole");
        if (userRole == null || !userRole.equals("ADMIN")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Accès non autorisé");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        try {
            salle.setCreatedAt(LocalDateTime.now());
            Salle newSalle = salleRepository.save(salle);
            return ResponseEntity.status(HttpStatus.CREATED).body(newSalle);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Erreur lors de la création de la salle");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // PUT modifier une salle (admin seulement)
    @PutMapping("/{id}")
    public ResponseEntity<?> updateSalle(@PathVariable Long id, @RequestBody Salle salleDetails, HttpSession session) {
        // Vérifier si l'utilisateur est admin
        String userRole = (String) session.getAttribute("userRole");
        if (userRole == null || !userRole.equals("ADMIN")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Accès non autorisé");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        Optional<Salle> salleOptional = salleRepository.findById(id);
        if (!salleOptional.isPresent()) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Salle non trouvée");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        try {
            Salle salle = salleOptional.get();
            salle.setNom(salleDetails.getNom());
            salle.setDescription(salleDetails.getDescription());
            salle.setAdresse(salleDetails.getAdresse());
            salle.setCapacite(salleDetails.getCapacite());
            salle.setPrixHeure(salleDetails.getPrixHeure());
            salle.setImages(salleDetails.getImages());
            salle.setEquipements(salleDetails.getEquipements());

            Salle updatedSalle = salleRepository.save(salle);
            return ResponseEntity.ok(updatedSalle);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Erreur lors de la modification");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // DELETE supprimer une salle (admin seulement)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSalle(@PathVariable Long id, HttpSession session) {
        // Vérifier si l'utilisateur est admin
        String userRole = (String) session.getAttribute("userRole");
        if (userRole == null || !userRole.equals("ADMIN")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Accès non autorisé");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        if (!salleRepository.existsById(id)) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Salle non trouvée");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        try {
            salleRepository.deleteById(id);
            Map<String, String> message = new HashMap<>();
            message.put("message", "Salle supprimée avec succès");
            return ResponseEntity.ok(message);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Erreur lors de la suppression");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // GET recherche de salles
    @GetMapping("/recherche")
    public List<Salle> searchSalles(
            @RequestParam(required = false) String nom,
            @RequestParam(required = false) Integer capaciteMin,
            @RequestParam(required = false) Double prixMax) {

        if (nom != null && !nom.isEmpty()) {
            return salleRepository.findByNomContainingIgnoreCase(nom);
        } else if (capaciteMin != null) {
            return salleRepository.findByCapaciteGreaterThanEqual(capaciteMin);
        } else if (prixMax != null) {
            return salleRepository.findByPrixHeureLessThanEqual(prixMax);
        }

        return salleRepository.findAll();
    }
}