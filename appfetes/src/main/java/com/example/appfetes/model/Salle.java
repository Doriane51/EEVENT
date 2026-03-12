package com.example.appfetes.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "salles")
public class Salle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(length = 1000)
    private String description;

    private String adresse;

    private Integer capacite;

    private Double prixHeure;

    @ElementCollection
    @CollectionTable(name = "salle_images", joinColumns = @JoinColumn(name = "salle_id"))
    @Column(name = "image_url")
    private List<String> images = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "salle_equipements", joinColumns = @JoinColumn(name = "salle_id"))
    @Column(name = "equipement")
    private List<String> equipements = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;


    public Salle() {}

    public Salle(String nom, String description, String adresse, Integer capacite, Double prixHeure) {
        this.nom = nom;
        this.description = description;
        this.adresse = adresse;
        this.capacite = capacite;
        this.prixHeure = prixHeure;
        this.createdAt = LocalDateTime.now();
    }

    // Getters et Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    public Integer getCapacite() { return capacite; }
    public void setCapacite(Integer capacite) { this.capacite = capacite; }

    public Double getPrixHeure() { return prixHeure; }
    public void setPrixHeure(Double prixHeure) { this.prixHeure = prixHeure; }

    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }

    public List<String> getEquipements() { return equipements; }
    public void setEquipements(List<String> equipements) { this.equipements = equipements; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}