package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "masteriens")
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Masterien extends Etudiant {

    @Column(name = "sujet_memoire", columnDefinition = "TEXT")
    private String sujetMemoire;

    /** Année académique, ex. "2024-2025". */
    @Column(length = 20)
    private String promotion;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "masterien_encadrant",
               joinColumns = @JoinColumn(name = "masterien_id"),
               inverseJoinColumns = @JoinColumn(name = "chercheur_id"))
    @JsonIgnoreProperties({"domaines", "publications", "biographie", "motDirecteur"})
    private Set<Chercheur> encadrants = new HashSet<>();
}
