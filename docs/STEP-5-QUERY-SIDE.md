# Étape 5 — CQRS Query Side et projections JPA

Ce module poursuit la démonstration du professeur : une **projection de lecture**
distincte de `AccountAggregate` reconstruit les soldes, statuts et opérations
à partir des événements de l'Event Store.

## Classes implémentées

- `entities/Account` : compte projeté (identifiant, devise, solde, statut).
- `entities/AccountOperation` : crédit/débit (montant, motif, date, solde après opération).
- `repositories/*Repository` : Spring Data JPA, requêtes sur l'historique.
- `projections/AccountEventHandler` : cinq `@EventHandler` en transaction.
- `queries/*Query`, `AccountQueryHandler` : lectures avec `@QueryHandler`.
- `controllers/AccountQueryController` : `QueryGateway` et Swagger.
- `config/AxonProjectionConfiguration` : **TrackingEventProcessor** pour
  rejouer les événements antérieurs et reconstruire les projections.

Le modèle de lecture n'est **pas** la source de vérité. Les commandes
modifient uniquement l'agrégat ; les projections peuvent être asynchrones.
Les réponses de listes utilisent une enveloppe typée `AccountsResponse`
interne pour éviter une conversion générique lors de la distribution Axon Server.
L'API HTTP continue à retourner un tableau JSON.

## Endpoints Query REST

| Méthode | Chemin | Réponse |
|---|---|---|
| GET | `/queries/accounts` | Tous les comptes |
| GET | `/queries/accounts/{id}` | Détails d'un compte |
| GET | `/queries/accounts/{id}/statement` | Compte et historique crédit/débit |

Swagger UI : http://127.0.0.1:8080/swagger-ui/index.html

## Tests réellement exécutés

- `mvn test` : **11 tests réussis**, dont la projection réelle
  du compte et de ses deux opérations dans la base H2 de test.
- Démarrage avec `SPRING_PROFILES_ACTIVE=postgres` : le TrackingEventProcessor
  a repris les quatre événements créés à l'étape 4.
- La requête `GET /queries/accounts` a renvoyé un compte actif
  avec un solde de **224,50 MAD** ; son relevé contenait le crédit 350
  et le débit 125,50 de l'étape précédente.
- Des tests **Playwright dans Swagger UI réel** ont envoyé : création 201,
  activation 200, crédit 200, débit 200, liste 200, relevé 200.
- Les tables PostgreSQL `bank_accounts` et `account_operations` contiennent
  les projections réelles de ces opérations.

## Captures réelles du navigateur

- `docs/screenshots/step5-swagger-create-account.png` — création 201.
- `docs/screenshots/step5-swagger-commands.png` — commandes crédit/débit/activation.
- `docs/screenshots/step5-swagger-query-accounts.png` — GET comptes et réponse JSON.
- `docs/screenshots/step5-swagger-statement.png` — relevé et historique.

Les identifiants et opérations affichés sont **synthétiques** et ont été
créés via les API du TP dans la base PostgreSQL locale. Il ne s'agit pas
de captures générées artificiellement.
