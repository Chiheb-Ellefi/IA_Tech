package com.iatechnology.platform.entity;

public enum Role {
    UTILISATEUR,
    /** Membre du laboratoire : modifie sa fiche, propose ses publications (§4.2). */
    CHERCHEUR,
    MODERATEUR,
    ADMIN,
    /** Accès total : comptes utilisateurs et paramètres du site (§4.2). */
    SUPER_ADMIN
}
