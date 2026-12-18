package com.ebank.discoveryservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Test de chargement du contexte du serveur Eureka (aucun appel reseau necessaire :
 * le serveur est autonome et ecoute sur un port aleatoire).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "eureka.client.register-with-eureka=false",
        "eureka.client.fetch-registry=false",
        "eureka.server.wait-time-in-ms-when-sync-empty=0"
})
class DiscoveryServiceApplicationTests {

    @Test
    void contextLoads() {
        // Le contexte Spring (serveur Eureka) doit demarrer sans erreur.
    }
}
