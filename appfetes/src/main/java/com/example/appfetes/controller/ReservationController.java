package com.example.appfetes.controller;

import com.example.appfetes.model.Reservation;
import com.example.appfetes.model.User;
import com.example.appfetes.model.Salle;
import com.example.appfetes.repository.ReservationRepository;
import com.example.appfetes.repository.UserRepository;
import com.example.appfetes.repository.SalleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
public class ReservationController {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SalleRepository salleRepository;

    // Client : créer une réservation
    @PostMapping
    public ResponseEntity<?> createReservation(@RequestBody Map<String, Object> payload, HttpSession session) {
        // Vérifier si l'utilisateur est connecté
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Vous devez être connecté pour réserver");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }

        try {

            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Utilisateur non trouvé");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            }

            // Récupérer la salle
            Long salleId = Long.parseLong(payload.get("salleId").toString());
            Salle salle = salleRepository.findById(salleId).orElse(null);
            if (salle == null) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Salle non trouvée");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            }

            // Récupérer les dates et heures
            LocalDate date = LocalDate.parse(payload.get("date").toString());
            LocalTime heureDebut = LocalTime.parse(payload.get("heureDebut").toString());
            LocalTime heureFin = LocalTime.parse(payload.get("heureFin").toString());

            // Vérifier que l'heure de fin est après l'heure de début
            if (heureFin.isBefore(heureDebut) || heureFin.equals(heureDebut)) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "L'heure de fin doit être après l'heure de début");
                return ResponseEntity.badRequest().body(error);
            }

            // Vérifier les conflits de réservation
            List<Reservation> conflits = reservationRepository.findConflits(
                    salleId,
                    date,
                    heureDebut,
                    heureFin
            );

            if (!conflits.isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Cette salle est déjà réservée pour cette période");
                return ResponseEntity.badRequest().body(error);
            }

            // Créer la réservation
            Reservation reservation = new Reservation();
            reservation.setUser(user);
            reservation.setSalle(salle);
            reservation.setDateReservation(date);
            reservation.setHeureDebut(heureDebut);
            reservation.setHeureFin(heureFin);
            reservation.setStatut("EN_ATTENTE");
            reservation.setCreatedAt(LocalDateTime.now());

            Reservation newReservation = reservationRepository.save(reservation);

            // Pour éviter les références circulaires dans la réponse
            newReservation.getUser().setPassword(null);

            return ResponseEntity.status(HttpStatus.CREATED).body(newReservation);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, String> error = new HashMap<>();
            error.put("error", "Erreur lors de la réservation : " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // Client : voir ses réservations
    @GetMapping("/mes-reservations")
    public ResponseEntity<?> getMesReservations(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Non authentifié");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Utilisateur non trouvé");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        List<Reservation> reservations = reservationRepository.findByUserOrderByDateReservationDesc(user);

        // Ne pas renvoyer les mots de passe
        for (Reservation r : reservations) {
            if (r.getUser() != null) {
                r.getUser().setPassword(null);
            }
        }

        return ResponseEntity.ok(reservations);
    }

    // Client : annuler sa réservation
    @PutMapping("/{id}/annuler")
    public ResponseEntity<?> annulerReservation(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Non authentifié");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }

        Optional<Reservation> reservationOpt = reservationRepository.findById(id);
        if (!reservationOpt.isPresent()) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Réservation non trouvée");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        Reservation reservation = reservationOpt.get();

        // Vérifier que la réservation appartient bien à l'utilisateur
        if (!reservation.getUser().getId().equals(userId)) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Vous n'êtes pas autorisé à annuler cette réservation");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        // Vérifier que la réservation n'est pas déjà validée ou annulée
        if (!reservation.getStatut().equals("EN_ATTENTE")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Seules les réservations en attente peuvent être annulées");
            return ResponseEntity.badRequest().body(error);
        }

        reservation.setStatut("ANNULEE");
        reservationRepository.save(reservation);

        Map<String, String> message = new HashMap<>();
        message.put("message", "Réservation annulée avec succès");
        message.put("statut", "ANNULEE");
        return ResponseEntity.ok(message);
    }

    // ADMIN : voir toutes les réservations
    @GetMapping("/admin/toutes")
    public ResponseEntity<?> getAllReservations(HttpSession session) {
        String userRole = (String) session.getAttribute("userRole");
        if (userRole == null || !userRole.equals("ADMIN")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Accès non autorisé. Role admin requis.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        List<Reservation> reservations = reservationRepository.findAllWithDetails();

        // Ne pas renvoyer les mots de passe
        for (Reservation r : reservations) {
            if (r.getUser() != null) {
                r.getUser().setPassword(null);
            }
        }

        return ResponseEntity.ok(reservations);
    }

    // ADMIN : voir les réservations en attente
    @GetMapping("/admin/en-attente")
    public ResponseEntity<?> getReservationsEnAttente(HttpSession session) {
        String userRole = (String) session.getAttribute("userRole");
        if (userRole == null || !userRole.equals("ADMIN")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Accès non autorisé");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        List<Reservation> reservations = reservationRepository.findByStatutOrderByDateReservationDesc("EN_ATTENTE");

        // Ne pas renvoyer les mots de passe
        for (Reservation r : reservations) {
            if (r.getUser() != null) {
                r.getUser().setPassword(null);
            }
        }

        return ResponseEntity.ok(reservations);
    }

    // ADMIN : valider une réservation
    @PutMapping("/admin/{id}/valider")
    public ResponseEntity<?> validerReservation(@PathVariable Long id, HttpSession session) {
        String userRole = (String) session.getAttribute("userRole");
        if (userRole == null || !userRole.equals("ADMIN")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Accès non autorisé");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        Optional<Reservation> reservationOpt = reservationRepository.findById(id);
        if (!reservationOpt.isPresent()) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Réservation non trouvée");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        Reservation reservation = reservationOpt.get();

        // Vérifier que la réservation est en attente
        if (!reservation.getStatut().equals("EN_ATTENTE")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Seules les réservations en attente peuvent être validées");
            return ResponseEntity.badRequest().body(error);
        }

        reservation.setStatut("VALIDEE");
        reservationRepository.save(reservation);

        Map<String, String> message = new HashMap<>();
        message.put("message", "Réservation validée avec succès");
        message.put("statut", "VALIDEE");
        return ResponseEntity.ok(message);
    }

    // ADMIN : refuser une réservation
    @PutMapping("/admin/{id}/refuser")
    public ResponseEntity<?> refuserReservation(@PathVariable Long id, HttpSession session) {
        String userRole = (String) session.getAttribute("userRole");
        if (userRole == null || !userRole.equals("ADMIN")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Accès non autorisé");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        Optional<Reservation> reservationOpt = reservationRepository.findById(id);
        if (!reservationOpt.isPresent()) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Réservation non trouvée");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        Reservation reservation = reservationOpt.get();

        // Vérifier que la réservation est en attente
        if (!reservation.getStatut().equals("EN_ATTENTE")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Seules les réservations en attente peuvent être refusées");
            return ResponseEntity.badRequest().body(error);
        }

        reservation.setStatut("REFUSEE");
        reservationRepository.save(reservation);

        Map<String, String> message = new HashMap<>();
        message.put("message", "Réservation refusée");
        message.put("statut", "REFUSEE");
        return ResponseEntity.ok(message);
    }

    // ADMIN : supprimer une réservation (si nécessaire)
    @DeleteMapping("/admin/{id}")
    public ResponseEntity<?> deleteReservation(@PathVariable Long id, HttpSession session) {
        String userRole = (String) session.getAttribute("userRole");
        if (userRole == null || !userRole.equals("ADMIN")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Accès non autorisé");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        if (!reservationRepository.existsById(id)) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Réservation non trouvée");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        try {
            reservationRepository.deleteById(id);
            Map<String, String> message = new HashMap<>();
            message.put("message", "Réservation supprimée avec succès");
            return ResponseEntity.ok(message);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Erreur lors de la suppression");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}