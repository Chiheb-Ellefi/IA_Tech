package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Photo de la galerie d'un événement : url, légende, ordre d'affichage (cahier des charges §3.8). */
@Entity
@Table(name = "photos_evenement")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PhotoEvenement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evenement_id", nullable = false)
    private Evenement evenement;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(length = 300)
    private String legende;

    @Column(nullable = false)
    private int ordre;
}
