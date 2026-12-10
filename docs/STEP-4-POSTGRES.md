# Étape 4 — PostgreSQL + PgAdmin + Event Store Axon JPA

Cette étape suit le TP du professeur : avant Axon Server, les événements Axon sont persistés dans PostgreSQL via JPA, à côté des futures projections CQRS.

## Préparation (Mac)

```bash
cd ~/IdeaProjects/CQRS-EventSourcing-AXON-SpringCloud
bash scripts/setup-local-env.sh
docker compose up -d --wait
```

Le script crée `.env` avec des mots de passe aléatoires, non versionnés.
Docker Compose lance PostgreSQL 16 sur `127.0.0.1:5432` et PgAdmin 8 sur
`http://127.0.0.1:5050` (redirige vers la connexion).

## Application avec PostgreSQL

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
set -a
source .env
set +a
SPRING_PROFILES_ACTIVE=postgres ./mvnw spring-boot:run
```

Le profil `postgres` utilise `DB_NAME`, `DB_USER`, `DB_PASSWORD`.
Le profil par défaut conserve H2 en mémoire pour les tests autonomes.
Le volume Docker `pg_data` conserve les données après un redémarrage.

## Vérifications réellement exécutées

- Les conteneurs PostgreSQL et PgAdmin ont démarré ; PostgreSQL est `healthy`.
- Swagger/OpenAPI `http://127.0.0.1:8080/v3/api-docs` a répondu HTTP 200.
- Création d'un compte (201), activation (200), crédit (200) et débit (200).
- La table PostgreSQL `domain_event_entry` contenait **4 événements**.
- Après `docker compose restart postgres`, la table contenait **toujours 4 événements**.

Pour consulter le nombre d'événements :

```bash
docker exec cqrs-banking-tp-postgres-1 \
  psql -U tpbank -d bankdb -c 'SELECT count(*) FROM domain_event_entry;'
```

**Attention :** ne pas exécuter `docker compose down -v` sans vouloir supprimer les volumes.
`docker compose down` seul conserve les données.

Les comptes et opérations de cet exercice sont fictifs. Ce POC n'a pas d'authentification,
de virements bancaires réels ni de contrôle d'accès en production.
