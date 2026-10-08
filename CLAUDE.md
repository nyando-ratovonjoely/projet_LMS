# Projet LMS – Back-office administrateur (Spoon Consulting)

Mémoire de fin d'études (Licence Informatique). Back-office admin d'une plateforme LMS
pour Spoon Consulting (Maurice, Madagascar, France, Kenya).
**Priorité absolue : code simple, peu de fichiers, explicable devant un jury.**
Échéance : développement gelé le 15 novembre 2026, tout terminé le 30 novembre 2026.

Réponds toujours en **français**, avec des explications claires (je suis débutant).

## Structure du dépôt
- `lms-backend/` : Spring Boot 4.1 / Java 17 (Temurin) / Maven Wrapper (`mvnw.cmd`) / port 8080
- `lms-frontend/` : Vue 3 + Vite + Tailwind / port 5173
- `docs/` : documentation du projet, **toujours en 2 fichiers séparés : un backend, un frontend**
- Base : PostgreSQL 18, base `lms_db`, user `postgres`, mot de passe dans `$env:DB_PASSWORD`
- Environnement : Windows, PowerShell, VS Code

## Architecture

### Backend : `Controller → Service → Repository → Entity`
Package `com.spoonconsulting.lms` : `config`, `controller`, `service`, `repository`
(+ `repository/status`, `repository/dashboard`), `entity` (+ `entity/view`, `entity/status`,
`entity/enums`), `dto/<module>`, `exception`.

### Frontend : `Page (.vue) → service (src/services/*.js) → api.js (axios) → API`
- Plus de Pinia pour les pages branchées. Pas de fichier utilitaire partagé.
- **Aucune donnée en dur** : tout vient de la base via l'API (pays, statuts, salles…).
- Exceptions volontaires : `src/data/internalEmployees.js` (simulation Salesforce) et
  `src/stores/formations.js` (encore utilisé par la maquette du quiz IA).

## Base de données (Flyway)
- `V1` structure, `V2` données de référence, `V3` compétences, `V4` historique des statuts,
  `V5` sessions (salles, mode, lieu, lien), `V6` salles.
- Vues en fichiers `R__` (répétables, `CREATE OR REPLACE VIEW`) ; une nouvelle colonne de vue
  va **toujours à la fin**.
- **Ne jamais modifier une migration `V` déjà appliquée** : toute évolution = nouveau fichier `V7…`.
- **Arrêter le backend avant de créer un fichier de migration** (DevTools applique sinon un fichier vide).
- Sauvegarde : `pg_dump -U postgres -f backup.sql lms_db` (jamais `>` dans PowerShell : UTF-16).
- `spring.jpa.hibernate.ddl-auto: validate` : les entités doivent correspondre exactement aux tables.
- Dates : `TIMESTAMPTZ` / `Instant` partout ; `DATE` / `LocalDate` pour les dates de session.

## Principes de conception (décisions importantes)
1. **Statuts historisés** : aucun élément n'a de colonne de statut. Chaque élément a une table
   `*_status_history` (company, trainer, training, learning_path, training_session, quiz).
   Changer un statut = **ajouter une ligne**. Statut actuel = **dernière ligne**
   (vues `v_*_current_status`, `DISTINCT ON`). Tout passe par `StatusHistoryService`.
2. **Deux historiques séparés** : `admin_action_history` (+ `admin_action_field_change`) pour le
   **contenu** (via `AuditService`, photo avant/après, seuls les champs modifiés) ;
   `*_status_history` pour le **cycle de vie**. Un statut n'apparaît jamais dans les photos du contenu.
3. **Jamais d'id écrit en dur** : `referenceDataService.getId("type", "CODE")` et `getCode("type", id)`.
4. **Retirer plutôt que supprimer** : ARCHIVED (formations, learning paths), INACTIVE
   (entreprises, formateurs), CANCELLED (sessions). Tout est réversible.
5. Une structure (modules/leçons, sections de parcours) est **remplacée** à la modification
   (`clear()` + `flush()` + recréation).
6. Une règle métier = une petite méthode privée dans le service ; `BusinessException` (400),
   `ResourceNotFoundException` (404).
7. Les listes et statistiques sont calculées par des **vues SQL** (exigence de l'école).

## Cycles de vie
- Formation / learning path : DRAFT → PUBLISHED → ARCHIVED → PUBLISHED (republication) ;
  une formation ARCHIVED modifiée repasse en DRAFT.
- Entreprise / formateur : ACTIVE ⇄ INACTIVE.
- Session : PLANNED → IN_PROGRESS → COMPLETED ; PLANNED / IN_PROGRESS → CANCELLED (motif
  obligatoire dans `comment`) ; CANCELLED → PLANNED (replanification), autant de fois que voulu.
- Quiz : NOT_GENERATED → GENERATED → VALIDATED.

## État d'avancement (≈ 60 %)
Terminé : entreprises, formateurs externes, formations (création, catalogue, modification,
publication, archivage, duplication, détail, affectation de formateurs), learning paths
(création, liste, publication, archivage), sessions (création, liste, modification,
annulation, replanification), dashboard (vues `v_dashboard_*`).

Reste à faire : exports CSV, sessions IN_PROGRESS → COMPLETED, modification des learning paths,
**quiz IA**, **authentification admin** (BCrypt, `admin_id` dans les historiques), affichage des
historiques manquants, formateurs internes (Salesforce simulé), téléversement réel des fichiers.

## Conventions de code
- Commentaires en français, méthodes courtes, boucles `for` simples (éviter les streams complexes).
- Records Java pour les DTO (records imbriqués pour les structures).
- Tests manuels dans `lms-backend/requests/*.http` (REST Client, avec variables `@...`).
- Ne pas changer le design (classes Tailwind, HTML) sans demande explicite.
- Ne pas créer de nouveaux fichiers « utilitaires » ni de nouveaux stores.
- Ne pas faire de commit : je les fais moi-même.
- Messages visibles par l'utilisateur (BusinessException, validation, erreurs) : en ANGLAIS.
  Commentaires du code : en français.
- Tout id de référence venant du client est vérifié avec `referenceDataService.checkExists(...)`
  (erreur 400, jamais 500).
- Emails (formateurs, entreprises) enregistrés en minuscules, unicité sans tenir compte des majuscules.
- Tests unitaires des règles métier dans `src/test/java/.../service/` (Mockito, sans base).

## Documentation de référence (dans `docs/`, voir `00_sommaire.md`)
Lire le document de l'étape concernée avant de modifier un module (`NN_backend_…` / `NN_frontend_…`) :
- 01 initialisation · 02 entreprises · 03 formateurs · 04 création d'une formation
- 05 catalogue des formations · 06 détail d'une formation · 07 **historique des statuts** (V4)
- 08 learning paths · 09 sessions · 10 dashboard
