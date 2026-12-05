# Projet LMS – Back-office administrateur (Spoon Consulting)

Mémoire de fin d'études (Licence Informatique). Back-office admin d'une plateforme LMS
pour Spoon Consulting (Maurice, Madagascar, France, Kenya).
**Priorité absolue : code simple, peu de fichiers, explicable devant un jury.**
Échéance (soutenance repoussée) : nouvelles fonctionnalités jusqu'au **10 décembre 2026** ; après cette date, **seulement des corrections**.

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

Modules indépendants (chacun dans son package, derrière une interface quand c'est un service externe) :
- `ai/` : génération du quiz par IA — interface `QuizAiClient`, implémentations `FakeQuizAiClient`
  et `GeminiQuizAiClient`, choisies par `lms.ai.provider` (`fake` | `gemini`).
- `file/` : import des PDF — `FileController`, `FileStorageService`, `UploadedFileDto`.
- `security/` : connexion de l'admin — `AdminLoginSuccessHandler`, `CurrentAdminService`,
  `InitialAdminCreator` (+ `config/SecurityConfig`, `controller/AuthController`).
- Administrateurs : `AdminService`, `AdminController`, `dto/admin` (étape 17).
- `salesforce/` : lecture des employés — interface `SalesforceClient`, implémentation `SalesforceApiClient`.
- Exports (dans `service/`, un service par export) : `SessionExportService` et `TrainerExportService`
  (Excel, Apache POI 5.5.1), `TrainingPdfService` (PDF, **OpenPDF 2.0.5** : les versions suivantes exigent Java 21).

### Frontend : `Page (.vue) → service (src/services/*.js) → api.js (axios) → API`
- **Plus de Pinia, plus de dossier `data/`** : **aucune donnée en dur**, tout vient de l'API.
- Pas de fichier utilitaire partagé, pas de store.
- `api.js` : `withCredentials: true` (cookie de session) + intercepteur 401 → `/login`.
- `authService.js` garde l'admin connecté dans un simple `ref`.
- **Pagination dans le navigateur** (5 listes) : `components/Pagination.vue` + `pagedXxx = filteredXxx.slice(...)` ;
  10 lignes (9 cartes pour le catalogue). KPI et exports utilisent toujours **toute la liste filtrée**. Backend non paginé.
- **Exception : le journal d'activité** (`ActivityLogView.vue`) est filtré et paginé **par le backend**
  (`GET /api/activity-log?page=&size=`), car il grandit sans fin (docs étape 18).

## Configuration et secrets
- `application.yaml` (sur Git) : tous les réglages, avec des **valeurs vides** pour les secrets.
- `lms-backend/config/secrets.yaml` (**hors Git**, dans `.gitignore`) : identifiant et secret Salesforce,
  domaine de l'organisation, admin initial. Importé par `spring.config.import: optional:file:./config/secrets.yaml`.
- `lms-backend/config/secrets.example.yaml` (sur Git) : modèle **sans vraies valeurs**.
- **Ne jamais lire, afficher ni modifier les valeurs de `secrets.yaml`.**
- Clé Gemini : variable d'environnement `LMS_GEMINI_API_KEY` (`lms.ai.gemini.api-key`).
- Fichiers importés : dossier `lms-backend/uploads/` (hors Git).
- Lancer le backend **depuis `lms-backend`** (chemins relatifs `./config`, `uploads`).

## Base de données (Flyway)
- `V1` structure, `V2` données de référence, `V3` compétences, `V4` historique des statuts,
  `V5` sessions (salles, mode, lieu, lien), `V6` salles,
  `V7` `admin.password` facultatif (connexion par Salesforce),
  `V8` index unique sur `trainer.salesforce_employee_id`, `V9`/`V10` (unicités), `V11` administrateurs
  (`admin_role`, `admin.role_id`, `admin_status_history`, `v_admin_current_status`).
- Vue `v_activity_log` (`R__v_activity_log.sql`) : le contenu + les 7 historiques des statuts réunis (`UNION ALL`,
  premier statut ignoré, « Ancien → Nouveau »), avec le nom de l'élément.
- Vues en fichiers `R__` (répétables, `CREATE OR REPLACE VIEW`) ; une nouvelle colonne de vue
  va **toujours à la fin**.
- **Ne jamais modifier une migration `V` déjà appliquée** : toute évolution = nouveau fichier `V9…`.
- **Arrêter le backend avant de créer un fichier de migration** (DevTools applique sinon un fichier vide).
- Sauvegarde : `pg_dump -U postgres -f backup.sql lms_db` (jamais `>` dans PowerShell : UTF-16).
- `spring.jpa.hibernate.ddl-auto: validate` : les entités doivent correspondre exactement aux tables.
- Dates : `TIMESTAMPTZ` / `Instant` partout ; `DATE` / `LocalDate` pour les dates de session.

## Principes de conception (décisions importantes)
1. **Statuts historisés** : aucun élément n'a de colonne de statut. Chaque élément a une table
   `*_status_history` (company, trainer, training, learning_path, training_session, quiz, admin).
   Pour `admin_status_history` : `admin_id` = l'admin concerné, `changed_by_admin_id` = l'auteur.
   Changer un statut = **ajouter une ligne**. Statut actuel = **dernière ligne**
   (vues `v_*_current_status`, `DISTINCT ON`). Tout passe par `StatusHistoryService`.
2. **Deux historiques séparés** : `admin_action_history` (+ `admin_action_field_change`) pour le
   **contenu** (via `AuditService`, photo avant/après, seuls les champs modifiés) ;
   `*_status_history` pour le **cycle de vie**. Un statut n'apparaît jamais dans les photos du contenu.
   `admin_id` est rempli avec l'admin connecté (`CurrentAdminService`).
3. **Jamais d'id écrit en dur** : `referenceDataService.getId("type", "CODE")` et `getCode("type", id)`.
4. **Retirer plutôt que supprimer** : ARCHIVED (formations, learning paths), INACTIVE
   (entreprises, formateurs, admins), CANCELLED (sessions). Tout est réversible.
5. Une structure (modules/leçons, sections de parcours, questions du quiz) est **remplacée** à la
   modification (`clear()` + `flush()` + recréation).
6. Une règle métier = une petite méthode privée dans le service ; `BusinessException` (400),
   `ResourceNotFoundException` (404).
7. Les listes et statistiques sont calculées par des **vues SQL** (exigence de l'école).
8. **Services externes derrière une interface** (IA, Salesforce) : l'implémentation peut changer
   sans toucher aux règles de gestion ; les tests utilisent Mockito.
9. **On ne fait jamais confiance aux données du navigateur** quand une source officielle existe
   (ex : un employé est relu dans Salesforce avant de créer le formateur interne).

## Cycles de vie
- Formation / learning path : DRAFT → PUBLISHED → ARCHIVED → PUBLISHED (republication) ;
  une formation ou un parcours ARCHIVED modifié repasse en DRAFT.
- Entreprise / formateur / admin : ACTIVE ⇄ INACTIVE.
- Session : PLANNED → IN_PROGRESS → COMPLETED ; PLANNED / IN_PROGRESS → CANCELLED (motif
  obligatoire dans `comment`) ; CANCELLED → PLANNED (replanification), autant de fois que voulu.
- Les passages PLANNED → IN_PROGRESS → COMPLETED sont **automatiques** (dates), commentaire « Automatic update (dates) », sans admin.
- Quiz : NOT_GENERATED (pas de ligne) → GENERATED → VALIDATED (définitif).

## Modules particuliers

### Quiz IA (docs étape 11)
- Un quiz par formation, **généré une seule fois** ; au moins une leçon ; formation non archivée.
- 2 questions par heure de **durée réelle des leçons** (minimum 5) = nombre **proposé** ; l'admin peut en choisir un autre
  avant la création (1 à 50 avec l'IA : `lms.quiz.ai-max-questions` ; 1 à 100 à la main : `lms.quiz.max-questions`) ; 1,5 min par question.
- Relecture (quiz non validé) : ajouter / supprimer des questions (1 à 100) ; nombre et durée **recalculés par le backend**.
- 4 réponses, une seule correcte (`correctIndex`) ; réponse de l'IA **vérifiée** avant enregistrement.
- GENERATED : corrigeable ; VALIDATED : définitif. Les deux historiques sont tenus.
- Gemini : modèle dans la configuration, température, essais (3) et attente en cas de surcharge (503) dans la configuration, JSON imposé (`responseSchema`).
- L'IA reçoit aussi les **PDF importés** de la formation (10 Mo max au total).
- **Trois modes de création** (mêmes conditions, `checkCanCreateQuiz`) : IA, à la main (« Created manually »), **import Excel**
  (« Imported from Excel ») : `QuizExcelService` (POI), format strict à 6 colonnes, 1 à 100 questions (nombre du fichier,
  `lms.quiz.max-questions`), 2 Mo (`lms.quiz.import.max-size-mb`), tout ou rien ; erreurs par ligne dans `ErrorResponse.details`.
  `POST /api/trainings/{id}/quiz/import`, modèle `GET /api/quiz/import-template` (`QuizTemplateController`).

### Import des PDF (docs étape 12)
- PDF uniquement, 10 Mo, signature `%PDF-`, nom aléatoire (UUID), format du nom vérifié à l'ouverture.
- La formation n'enregistre que l'adresse (`lesson_attachment.file_url`, `@Pattern`).

### Connexion de l'admin (docs étape 13)
- « Sign in with Salesforce » : OAuth 2.0 Authorization Code + OpenID Connect, **PKCE** obligatoire.
- Seuls les emails de la table `admin` **actifs** entrent (`AdminRepository.isActiveAdmin`) ; aucun mot de passe stocké.
- **Vérification à chaque requête** (`SecurityConfig`, `.access(activeAdmin(...))`) : un admin désactivé reçoit 401.
- Session `JSESSIONID` ; **toute l'API est protégée** (401), y compris `/api/files/**`.
- Ouvert sans connexion : `/oauth2/**`, `/login/**`, `/error`.
- Admin initial créé au démarrage à partir de `secrets.yaml` (`lms.security.initial-admin`), via
  `AdminService.saveNewAdmin` (rôle ADMIN, `logCreate`, ligne ACTIVE).

### Administrateurs (docs étape 17)
- `GET/POST /api/admins`, `PATCH /api/admins/{id}/deactivate|activate` ; ajout avec l'**email seulement**
  (prénom/nom déduits : `AdminService.splitName`) ; pas de suppression ni de modification.
- Règles : email unique ; ne pas se désactiver soi-même ; au moins un admin actif.
- Rôle `ADMIN` rempli automatiquement, utilisé par **aucune** règle. Page `AdminListView` (`/administrators`).
- Tests manuels en **fenêtre de navigation privée** ; toujours `localhost` (jamais `127.0.0.1`).

### Invitations de calendrier (docs étape 9, section 9.11)
- `SessionInvitationService` (une seule classe : .ics + email, `spring-boot-starter-mail`), appelée par `TrainingSessionController`
  **après** le service (aucune règle dans le contrôleur) : création → `invite` ; modification → `currentTrainerIds` puis `inviteAdded` ;
  annulation → `cancel` ; replanification → `invite`. Rien d'autre n'envoie d'email.
- `lms.mail.enabled` (false par défaut) ; SMTP dans `config/mail.yaml` (**hors Git**, modèle `mail.example.yaml`) ; `ObjectProvider<JavaMailSender>`
  pour démarrer sans SMTP ; toute erreur d'envoi est capturée (`log.error`), jamais bloquante.
- Envoyé au nom de l'application : expéditeur et organisateur « Spoon LMS » (`lms.mail.from-name`) ; avec Gmail, l'adresse reste celle
  du compte ; une adresse noreply@spoonconsulting.com demandera le serveur d'emails de l'entreprise (configuration seulement).

### Exports (docs étape 15)
- `POST /api/trainers/export` et `POST /api/sessions/export` (Excel) : le corps contient les **ids des lignes
  affichées** (filtres appliqués), le fichier respecte leur ordre ; `GET /api/trainings/{id}/export/pdf` (fiche PDF).
  Vues non modifiées.
- Frontend : `responseType: 'blob'` + lien `<a download>` temporaire ; nom du fichier construit côté frontend.

### Historique simple (docs étape 16)
- `GET /api/history/{entity}/{id}/timeline` (TRAINING, TRAINING_SESSION, LEARNING_PATH, COMPANY, TRAINER) : `HistoryTimelineService`
  fusionne le contenu (regroupé par action : Created / Updated + noms des champs) et les statuts (premier statut ignoré,
  « Draft → Published », motif d'annulation, « System » pour l'automatique). Composant `HistoryTimeline.vue`.
  Statuts lus **uniquement** via `StatusHistoryService` (`get…StatusHistory`). Entreprises et formateurs : `HistoryTable`
  + « Status changes » au-dessus (`HistoryTimeline` avec `statusOnly`). Pas d'historique affiché pour le quiz.

### Formateurs internes (docs étape 14)
- Employés = Users Salesforce **actifs** avec un `EmployeeNumber`, lus par `SalesforceClient`
  (flux Client Credentials + requête SOQL).
- L'admin choisit l'employé et la **spécialité** (pré-remplie avec le poste) ; seule la spécialité
  est modifiable dans le LMS ; un employé ne devient formateur qu'une fois ; pays trouvé par son nom.
- Les informations sont copiées à l'import, puis tenues à jour par la **synchronisation** (bouton « Sync with Salesforce »
  + tâche de nuit `TrainerSyncScheduler`, `lms.salesforce.sync.enabled` / `cron`) : `TrainerSyncService.synchronize(automatic)`,
  une transaction par formateur ; prénom, nom, email, téléphone, pays (jamais la spécialité) ; absent de Salesforce → même règle
  que la désactivation manuelle ; jamais de réactivation automatique. La nuit, pas d'auteur (« — ») ; seul le statut INACTIVE
  porte un commentaire (« Automatic sync (Salesforce) » / « Salesforce sync »).

## État d'avancement (≈ 90 %)
Terminé : entreprises, formateurs externes et **internes (Salesforce)**, formations (création,
catalogue, modification, publication, archivage, duplication, détail, affectation de formateurs,
**PDF importés**, ouverts dans un nouvel onglet), learning paths (création, liste, **modification**, publication,
archivage), sessions (création, liste, modification, annulation, replanification), dashboard,
**quiz IA** (fausse IA + Gemini, à partir des PDF), **connexion de l'admin avec Salesforce**,
`admin_id` dans les historiques, **exports** (formateurs en Excel, fiche de formation en PDF, sessions en Excel ; les exports Excel suivent les filtres), **onglet Sessions** de la page détail.

Fait aussi : **statuts automatiques des sessions** (`SessionStatusScheduler`, chaque nuit et au démarrage),
**fiche détaillée d'un formateur** (`GET /api/trainers/{id}/profile`, page `/trainers/:id`).

Fait aussi : **historique simple** des formations, sessions et learning paths (EF-6.2).

Fait aussi : **gestion des administrateurs** (V11, étape 17).

Fait aussi : **journal d'activité global** (étape 18) : `GET /api/activity-log` (filtres admin / `SYSTEM`, type,
action, période — 7 derniers jours par défaut —, recherche ; page et taille), page `/activity-log`. « System » seulement
pour les passages automatiques (`AUTOMATIC_COMMENT`), « — » pour une autre ligne sans auteur.

Reste à faire : finalisation (données de démo, tests, revue, vidéo).

## Conventions de code
- Commentaires en français, méthodes courtes, boucles `for` simples (éviter les streams complexes).
- Records Java pour les DTO (records imbriqués pour les structures).
- Tests manuels dans `lms-backend/requests/*.http` (REST Client, avec variables `@...`) ; chaque
  requête envoie `Cookie: JSESSIONID={{session}}` (valeur copiée dans le navigateur après connexion).
- Ne pas changer le design (classes Tailwind, HTML) sans demande explicite.
- Ne pas créer de nouveaux fichiers « utilitaires » ni de nouveaux stores.
- Ne pas faire de commit : je les fais moi-même.
- Messages visibles par l'utilisateur (BusinessException, validation, erreurs) : en ANGLAIS.
  Commentaires du code : en français.
- Tout id de référence venant du client est vérifié avec `referenceDataService.checkExists(...)`
  (erreur 400, jamais 500).
- Emails (formateurs, entreprises, admins) enregistrés en minuscules, unicité sans tenir compte des majuscules.
- Tests unitaires des règles métier dans `src/test/java/.../service/` et `.../security/`
  (Mockito, sans base ni service externe).
- Après la modification d'un **record** ou d'une **entité** : arrêt complet du backend +
  `.\mvnw.cmd clean compile` (DevTools garde sinon l'ancienne version de la classe).
- Erreurs d'un service externe : message simple pour l'utilisateur, détail dans le journal (`log.error`).

## Documentation de référence (dans `docs/`, voir `00_sommaire.md`)
Lire le document de l'étape concernée avant de modifier un module (`NN_backend_…` / `NN_frontend_…`) :
- 01 initialisation · 02 entreprises · 03 formateurs · 04 création d'une formation
- 05 catalogue des formations · 06 détail d'une formation · 07 **historique des statuts** (V4)
- 08 learning paths · 09 sessions · 10 dashboard
- 11 quiz IA · 12 import des PDF · 13 connexion Salesforce · 14 formateurs internes · 15 exports · 16 historique simple
- 17 administrateurs · 18 journal d'activité
