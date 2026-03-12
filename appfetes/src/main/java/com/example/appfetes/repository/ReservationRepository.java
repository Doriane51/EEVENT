package com.example.appfetes.repository;

import com.example.appfetes.model.Reservation;
import com.example.appfetes.model.User;
import com.example.appfetes.model.Salle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.time.LocalTime;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // Trouver les réservations d'un utilisateur
    List<Reservation> findByUserOrderByDateReservationDesc(User user);

    // Trouver les réservations par statut
    List<Reservation> findByStatutOrderByDateReservationDesc(String statut);

    // Vérifier si une salle est déjà réservée à une date/heure
    @Query("SELECT r FROM Reservation r WHERE r.salle.id = :salleId " +
            "AND r.dateReservation = :date " +
            "AND r.statut != 'ANNULEE' " +
            "AND ((r.heureDebut <= :heureFin AND r.heureFin >= :heureDebut))")
    List<Reservation> findConflits(
            @Param("salleId") Long salleId,
            @Param("date") LocalDate date,
            @Param("heureDebut") LocalTime heureDebut,
            @Param("heureFin") LocalTime heureFin
    );

    // Trouver toutes les réservations avec les détails (pour l'admin)
    @Query("SELECT r FROM Reservation r JOIN FETCH r.user JOIN FETCH r.salle ORDER BY r.dateReservation DESC")
    List<Reservation> findAllWithDetails();
}