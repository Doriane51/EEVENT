package com.example.appfetes.repository;

import com.example.appfetes.model.Salle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SalleRepository extends JpaRepository<Salle, Long> {


    List<Salle> findByNomContainingIgnoreCase(String nom);


    List<Salle> findByCapaciteGreaterThanEqual(Integer capacite);


    List<Salle> findByPrixHeureLessThanEqual(Double prixMax);
}