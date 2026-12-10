# Étape 6 — Streaming temps réel avec SSE et Project Reactor

Le TP ajoute un canal **Server-Sent Events (SSE)** en complément du
Command Side, de l'Event Store et des projections du Query Side.

## Architecture

1. Le navigateur ouvre `EventSource("/queries/accounts/{id}/watch")`.
2. Le contrôleur crée une **Subscription Query Axon** portant sur
   `GetAccountStatementQuery`, avec des mises à jour `AccountOperationView`.
3. Le `TrackingEventProcessor` consomme les événements
   `AccountCreditedEvent` et `AccountDebitedEvent`.
4. La projection JPA est enregistrée dans PostgreSQL ; **après commit**,
   `QueryUpdateEmitter.emit()` publie la nouvelle opération correspondant
   à l'identifiant du compte.
5. Un `Flux<ServerSentEvent<Object>>` écrit les trames SSE :
   `event:ready` pour l'ouverture et `event:operation` pour chaque nouvelle opération.
6. Le navigateur affiche la transaction et le solde actualisé sans refresh.
   La connexion est refermée quand le client se déconnecte.

## Démonstration

Démarrer l'application en profil PostgreSQL comme indiqué dans
`STEP-4-POSTGRES.md`, puis :

- Swagger UI : http://127.0.0.1:8080/swagger-ui/index.html
- Interface de suivi : http://127.0.0.1:8080/stream-demo.html

Entrer l'UUID d'un compte `ACTIVATED` et cliquer sur
**Surveiller ce compte**. Attendre l'état **Connecté — SSE**.
Déclencher ensuite un crédit/débit avec Swagger UI. La nouvelle opération
doit apparaître automatiquement.

Test terminal :

```bash
curl -N http://127.0.0.1:8080/queries/accounts/<UUID>/watch
```

Les données sont **fictives**. L'interface évite d'interpréter les motifs
d'opération en HTML : ils sont affichés avec `textContent`.

## Tests et preuves vérifiés

- Lors de la première implémentation : **12 tests réussis** avec un test
  d'intégration d'abonnement Axon. Après la revue générale : **20 tests
  réussis et 1 test optionnel ignoré** avec `mvn clean verify`.
- Test HTTP SSE avec `curl -N` : événements `ready` et `operation`
  reçus, avec JSON de l'opération.
- Test Google Chrome automatisé avec Playwright : ouverture du flux,
  commande de crédit de **12,30 DH**, réception de l'événement et mise à jour
  de l'interface sans rechargement.
- `docs/screenshots/step6-sse-live.png` : interface de suivi avec
  transaction réellement reçue en direct.
- `docs/screenshots/step6-swagger-watch-endpoint.png` : endpoint SSE
  documenté dans Swagger UI.

**Après la revue technique**, l'événement `ready` n'est émis qu'une
fois l'abonnement aux mises à jour installé. Aucun délai fixe n'est
nécessaire avant d'envoyer une commande depuis le navigateur.
Une connexion SSE vers un identifiant inexistant renvoie HTTP 404.
Le SSE demeure un POC pédagogique : en production, prévoir une
reconnexion robuste, un identifiant d'événement, la reprise après coupure,
le contrôle d'accès par compte et le traitement des clients lents.
