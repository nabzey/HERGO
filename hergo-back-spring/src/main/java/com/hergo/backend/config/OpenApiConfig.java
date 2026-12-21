package com.hergo.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Documentation OpenAPI 3 de l'API HERGO.
 * Interface : /api/swagger-ui.html — Spécification JSON : /api/v3/api-docs
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI hergoOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("API HERGO")
                .version("1.0.0")
                .contact(new Contact().name("Équipe HERGO")))
            .servers(List.of(new Server().url("/api").description("Serveur courant")))
            .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("Token JWT obtenu via /auth/login ou /auth/register")))
            // Par défaut toutes les routes exigent le token ; les routes publiques l'annulent avec @SecurityRequirements()
            .addSecurityItem(new SecurityRequirement().addList(BEARER))
            .tags(List.of(
                new Tag().name("Authentification").description("Inscription, connexion, jetons et mot de passe oublié"),
                new Tag().name("Logements").description("Recherche publique et gestion des annonces par l'hôte"),
                new Tag().name("Réservations").description("Création, suivi, confirmation et annulation"),
                new Tag().name("Paiements (simulés)").description("Simulation Wave / Orange Money"),
                new Tag().name("Avis").description("Notes et commentaires après un séjour"),
                new Tag().name("Favoris").description("Logements mis de côté par le voyageur"),
                new Tag().name("Réclamations").description("Signalement d'un problème par le voyageur"),
                new Tag().name("Notifications").description("Messages envoyés à l'utilisateur"),
                new Tag().name("Utilisateur connecté").description("Profil, mot de passe, avatar et historique"),
                new Tag().name("Paramètres").description("Préférences de l'utilisateur"),
                new Tag().name("Administration").description("Réservé au rôle ADMIN")
            ));
    }
}
