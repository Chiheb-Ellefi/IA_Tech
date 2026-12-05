package com.iatechnology.platform.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Hibernate a créé une contrainte CHECK listant les anciens rôles ; « ddl-auto: update » ne la met pas à jour,
 * ce qui bloquerait CHERCHEUR et SUPER_ADMIN. Elle est supprimée au démarrage (sans effet si elle n'existe pas).
 */
@Component
@Order(0)
public class RoleColumnMigration implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(RoleColumnMigration.class);
    private final JdbcTemplate jdbc;

    public RoleColumnMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbc.execute("ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check");
        } catch (RuntimeException e) {
            LOG.warn("Contrainte users_role_check non supprimée : {}", e.getMessage());
        }
    }
}
