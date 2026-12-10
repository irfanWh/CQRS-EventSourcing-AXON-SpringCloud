# Étape 7 — Intégration d'Axon Server avec gRPC

## Objectif du TP

La dernière étape de la démonstration consiste à remplacer l'Event Store JPA
local utilisé aux étapes 1 à 6 par **Axon Server**, afin de déléguer
l'enregistrement des événements, le dispatching des commandes et requêtes,
ainsi que le transport gRPC à un composant spécialisé.

Les projections de lecture restent dans **PostgreSQL**. Elles ne deviennent
pas la source de vérité : les événements d'Axon Server continuent d'être
consommés par `AccountEventHandler` et projetés dans les tables JPA.

## Architecture vérifiée

```text
Swagger UI / browser SSE (localhost:8080)
              |
       Spring Boot / Axon 4.13
              |
       +------+------+
       |             |
  Command Side    Query Side
  AccountAggregate  @QueryHandler + QueryGateway
       |             ^
       |             |
   Axon Server 2025.2.14 (gRPC localhost:8124)
    Event Store / Message Routing
       |
  TrackingEventProcessor
       |
  AccountEventHandler -> PostgreSQL bankdb_axon
  bank_accounts + account_operations
       |
  QueryUpdateEmitter -> SubscriptionQuery -> SSE Flux -> navigateur
```

**Important** : l'application du TP tourne sur le Mac ; Axon Server,
PostgreSQL et PgAdmin tournent dans Docker. Il ne s'agit pas d'une architecture
en microservices déjà déployée. L'ajout d'Axon Server prépare cette
distribution en séparant le broker/stockage des événements de l'application.

## Changements effectués

- `pom.xml` : réactivation du module `axon-server-connector` du starter Axon.
- `application-axonserver.properties` : connexion gRPC à `localhost:8124`,
  contexte `default`.
- `application.properties` : connecteur **désactivé par défaut** pour que les
  tests H2 des six étapes précédentes restent autonomes.
- `compose.yaml` : service `axonserver`, healthcheck, volumes
  `axon_data`, `axon_events`, `axon_log`.
- `scripts/run-axonserver.sh` : lancement reproductible, préparation
  du modèle de lecture PostgreSQL `bankdb_axon`.
- `AxonServerIntegrationTest` : test d'intégration optionnel avec le vrai serveur.

## Démarrer sur le Mac

```bash
cd ~/IdeaProjects/CQRS-EventSourcing-AXON-SpringCloud
bash scripts/run-axonserver.sh
```

Le script vérifie/prépare les mots de passe locaux dans `.env`,
démarre les trois conteneurs, crée le schéma `bankdb_axon` si nécessaire
et lance Spring Boot avec les profils `postgres,axonserver`.

| Composant | Adresse |
|---|---|
| Axon Server dashboard | http://127.0.0.1:8025/ |
| Axon Server Event Store Search | http://127.0.0.1:8025/eventstore/search |
| Axon gRPC | `localhost:8124` |
| Swagger UI | http://127.0.0.1:8080/swagger-ui/index.html |
| Flux SSE | http://127.0.0.1:8080/stream-demo.html |
| PgAdmin | http://127.0.0.1:5050/ |

Le serveur Axon de ce TP est exposé sur le port **8025**, et non 8024,
car un autre projet Docker utilise déjà le port 8024 sur le Mac. À
l'intérieur du conteneur, son port HTTP reste 8024. Toutes les expositions
sont limitées à `127.0.0.1`.

Laisser le terminal Java ouvert durant la démonstration. Ctrl+C arrête
l'application, mais pas les conteneurs ni les volumes. Arrêt des
conteneurs du TP uniquement :

```bash
docker compose stop
```

`docker compose down` conserve les volumes. **Ne pas utiliser
`docker compose down -v`** sauf si la suppression définitive des
événements, projections et données du TP est souhaitée.

## Base de lecture séparée et migration

La base `bankdb` des étapes 4–6 contient des événements dans
`domain_event_entry` : cet Event Store JPA reste indépendant d'Axon Server.
Les événements **ne sont pas migrés automatiquement** vers Axon Server.

Pour éviter les incohérences, l'étape 7 utilise `bankdb_axon` :
cette base conserve uniquement les tables de projection JPA et les
tokens de tracking. **Axon Server** est maintenant l'Event Store.

Les événements de démonstration déjà présents dans `bankdb` restent
conservés et ne sont pas supprimés.

## Tests réellement exécutés

1. `mvn test` sans profil Axon Server : **12 tests réussis**,
   aucun échec ; l'environnement H2 fonctionne seul.
2. Test réel sous profil `postgres,axonserver` :

   ```bash
   cd ~/IdeaProjects/CQRS-EventSourcing-AXON-SpringCloud
   set -a; source .env; set +a
   export JAVA_HOME=$(/usr/libexec/java_home -v 21)
   export DB_NAME=bankdb_axon
   mvn -B -ntp -Dtest=AxonServerIntegrationTest \
       -DrunAxonServerIntegration=true test
   ```

   Résultat : **BUILD SUCCESS**. Ce test confirme que le véritable
   `AxonServerEventStore` conserve quatre événements, que la projection
   PostgreSQL calcule correctement le solde et qu'un découvert est refusé.

3. Via les API HTTP, création de compte **201**, activation **200**,
   crédit **200**, débit **200**, puis relevé **200** avec deux opérations
   et solde **324,75 DH**. Débit excédentaire refusé en **400**.
4. Après redémarrage complet de l'application Spring Boot, l'agrégat a été
   reconstruit depuis Axon Server : un nouveau débit de **25 DH** a
   été accepté et la projection indique **299,75 DH** avec trois opérations.
5. Interface Axon Server : les événements
   `AccountCreatedEvent`, `AccountActivatedEvent`,
   `AccountCreditedEvent`, `AccountDebitedEvent` sont visibles
   dans la recherche de l'Event Store avec l'identifiant de l'agrégat.
6. Test Chrome/Playwright : ouverture SSE, crédit de **12,30 DH**,
   réception dans la fenêtre de suivi sans rechargement.

## Captures réelles de preuve

Les fichiers suivants ont été produits via **Chrome headless/Playwright**,
sur les vraies interfaces du projet :

- `docs/screenshots/step7-axonserver-dashboard.png` : Axon Server relié
  à l'application `CQRS-EventSourcing-AXON-SpringCloud`.
- `docs/screenshots/step7-axonserver-eventstore.png` : séquence des quatre
  événements dans l'Event Store distribué.
- `docs/screenshots/step7-swagger-axonserver-statement.png` :
  requête Swagger du relevé via Axon Server et PostgreSQL.
- `docs/screenshots/step7-axonserver-sse-live.png` :
  opération temps réel reçue dans le navigateur.
- `docs/screenshots/step7-swagger-sse-endpoint.png` :
  endpoint `/queries/accounts/{id}/watch` visible dans Swagger UI.

Les données utilisées pour les captures sont synthétiques.

## Limites du TP

- Axon Server tourne en standalone sur un seul nœud ; pas de cluster HA.
- Authentification et TLS sont désactivés dans cette instance locale ;
  ne pas publier les ports au-delà de `127.0.0.1` ni utiliser de vraies
  données bancaires.
- Aucun mécanisme de migration automatique de l'Event Store JPA vers Axon
  Server n'est livré.
- Les projections sont asynchrones et peuvent nécessiter un court délai ;
  le SSE est pédagogique, sans reprise fiable `Last-Event-ID` après coupure.
- Pour déployer aussi le client Java dans Docker, adapter les adresses
  réseau et noms d'hôtes annoncés par Axon Server ; ici le client utilise
  explicitement `localhost:8124` depuis le Mac.
