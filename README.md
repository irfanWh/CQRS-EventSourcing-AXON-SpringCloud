# TP CQRS / Event Sourcing — Spring Boot & Axon Server

Projet pédagogique de gestion de comptes bancaires fictifs selon les sept étapes
du TP ENSET : **Command Side**, **Event Sourcing**, **PostgreSQL**,
**Query Side**, **SSE** et **Axon Server**.

## Architecture

    REST / Swagger / Navigateur SSE
                |
        Spring Boot 4.1.2 (Java 21)
                |
     +----------+----------+
     |                     |
     CommandGateway        QueryGateway
     AccountAggregate      Query Handlers
     (règles métier)           |
     |                     JPA read model
     événements                |
     |                     PostgreSQL
     v                         ^
     Axon Server  <--- TrackingEventProcessor
       gRPC 8124         |
                    QueryUpdateEmitter -> SSE

Les écritures sont décidées par AccountAggregate ; les @EventSourcingHandler
modifient son état après publication des événements. Les projections Account
et AccountOperation sont construites depuis le flux d'événements, pas directement
par les commandes.

## Démarrage de la version finale

Prérequis : Docker Desktop, Java 21 et Maven.

    cd ~/IdeaProjects/CQRS-EventSourcing-AXON-SpringCloud
    bash scripts/run-axonserver.sh

Le script prépare un fichier .env privé (ignoré par Git), démarre PostgreSQL,
PgAdmin et Axon Server, crée si nécessaire la base de lecture bankdb_axon,
puis lance Spring Boot avec les profils postgres,axonserver.

Interfaces locales :
- Swagger UI : http://127.0.0.1:8080/swagger-ui/index.html
- Démonstration SSE : http://127.0.0.1:8080/stream-demo.html
- Axon Server : http://127.0.0.1:8025/
- Recherche Event Store : http://127.0.0.1:8025/eventstore/search
- PgAdmin : http://127.0.0.1:5050/

Le port HTTP Axon Server du TP est 8025 car un autre projet sur le Mac
utilise 8024. Le transport gRPC de l'application utilise 8124.

## API

| Méthode | Endpoint | Description |
|---|---|---|
| POST | /commands/accounts | Création du compte |
| PATCH | /commands/accounts/{id}/status | Activation / suspension / fermeture |
| POST | /commands/accounts/{id}/credit | Crédit |
| POST | /commands/accounts/{id}/debit | Débit |
| GET | /queries/accounts | Liste des comptes |
| GET | /queries/accounts/{id} | Détails |
| GET | /queries/accounts/{id}/statement | Relevé et historique |
| GET | /queries/accounts/{id}/watch | Notifications SSE temps réel |

Exemple de création :

    curl -X POST http://127.0.0.1:8080/commands/accounts \
      -H 'Content-Type: application/json' -d '{"currency":"MAD"}'

Puis utiliser l'identifiant renvoyé pour activer le compte, le créditer
ou le débiter dans Swagger UI. Un découvert, une opération à montant non positif
ou une opération sur un compte inactif sont rejetés par l'agrégat.

## Étapes publiées

1. **Initialisation** — Spring Boot, JPA, Axon, Swagger, Java 21
2. **Command Side** — commandes, contrôleur, CommandGateway
3. **Event Sourcing** — AccountAggregate, cinq événements, validations
4. **PostgreSQL** — Docker Compose, PgAdmin, Event Store JPA persistant
5. **Query Side** — projections JPA, QueryGateway, relevés, captures Swagger
6. **Temps réel** — Reactor Flux, QueryUpdateEmitter, SSE et navigateur
7. **Axon Server** — Event Store gRPC et distribution, tests bout en bout

Chaque étape dispose d'un commit Git distinct publié sur main.

## Tests

    export JAVA_HOME=$(/usr/libexec/java_home -v 21)
    ./mvnw test

Les tests habituels utilisent H2 et n'exigent pas Axon Server. Pour les tests
d'intégration avec le vrai serveur gRPC, voir docs/STEP-7-AXON-SERVER.md.
Les captures provenant de Chrome/Playwright, Swagger et Axon Server sont dans
docs/screenshots/. La [revue générale du code et les correctifs](docs/REVIEW-2026-12-10.md)
documentent les erreurs HTTP, les règles métier, la sécurité locale
et les nouveaux tests de régression.

Documents :
- [PostgreSQL et PgAdmin](docs/STEP-4-POSTGRES.md)
- [Query Side](docs/STEP-5-QUERY-SIDE.md)
- [SSE](docs/STEP-6-SSE.md)
- [Axon Server et mode final](docs/STEP-7-AXON-SERVER.md)

## Limites du TP

Les comptes et montants sont fictifs. Axon Server standalone est configuré
sans TLS ni authentification ; l'application HTTP écoute seulement sur
`127.0.0.1` par défaut (`SERVER_ADDRESS` permet un changement volontaire)
et les ports Docker sont limités à localhost :
**ne pas exposer ce laboratoire sur Internet**.

Les événements des premières étapes, enregistrés dans l'Event Store JPA
de bankdb, ne sont pas automatiquement transférés dans Axon Server.
Le profil Axon Server utilise une nouvelle base de projection bankdb_axon.

Ne pas exécuter docker compose down -v sans vouloir supprimer les volumes de
démonstration et leurs événements persistants.
