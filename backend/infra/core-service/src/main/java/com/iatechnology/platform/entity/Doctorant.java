package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "doctorants")
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Doctorant extends Etudiant {

    @Column(name = "sujet_these", columnDefinition = "TEXT")
    private String sujetThese;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "doctorant_directeur",
               joinColumns = @JoinColumn(name = "doctorant_id"),
               inverseJoinColumns = @JoinColumn(name = "chercheur_id"))
    @JsonIgnoreProperties({"domaines", "publications", "biographie", "motDirecteur"})
    private Set<Chercheur> directeurs = new HashSet<>();
}
