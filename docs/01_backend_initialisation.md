# 1. Backend – Création et initialisation

## 1.1 Rôle du backend

Le backend est une **API REST** : il reçoit les requêtes du frontend, applique les règles métier, lit et écrit dans PostgreSQL, et renvoie du JSON.

```
Vue.js → Controller → Service → Repository → PostgreSQL
Vue.js ← Controller ← Service (Entity → DTO) ← Repository ← PostgreSQL
```

---

## 1.2 Choix techniques

| Outil | Version | Pourquoi |
|---|---|---|
| PostgreSQL | 18.6 | Dernière version **stable** (la 19 est en bêta), supportée jusqu'en 2030, gratuite, performante, types avancés (TIMESTAMPTZ, JSONB) |
| Java | 17 (Temurin) | Version **LTS** (support long terme), déjà installée, minimum requis par Spring Boot 4 |
| Spring Boot | 4.1.1 | Génération stable actuelle ; configure automatiquement le serveur web, la base et JPA |
| Maven | via `mvnw.cmd` | Standard Java ; dépendances dans `pom.xml` ; le wrapper évite de l'installer |
| Flyway | fourni par Spring Boot | Crée et fait évoluer la base avec des scripts versionnés |
| VS Code | — | IDE déjà utilisé pour le frontend (extensions Java + Spring) |

**Pourquoi pas les toutes dernières versions ?** En entreprise, on privilégie une version stable et maintenue plutôt qu'une version en test.

---

## 1.3 Installation et création

1. **PostgreSQL 18** installé avec l'installateur EDB (serveur + pgAdmin + outils), port `5432`, dossier `bin` ajouté au PATH.
2. **Base vide** : `CREATE DATABASE lms_db;` → ce sont les migrations Flyway qui créent les tables.
3. **Projet** généré sur start.spring.io : Maven, Java 17, Spring Boot 4.1.1, Group `com.spoonconsulting`, Artifact `lms-backend`, Package `com.spoonconsulting.lms`, Packaging Jar, Configuration YAML.
4. Dézippé dans `projet_LMS/lms-backend/`, à côté du frontend, dans **un seul dépôt Git**.

### Dépendances

| Dépendance | Pourquoi |
|---|---|
| **Spring Web** | Créer l'API REST (controllers) + serveur Tomcat intégré |
| **Spring Data JPA** | Manipuler la base avec des objets Java (Hibernate) sans écrire de SQL |
| **PostgreSQL Driver** | Permettre à Java de se connecter à PostgreSQL |
| **Validation** | Vérifier les données reçues (`@NotBlank`, `@Email`, `@Size`…) |
| **Flyway Migration** | Versionner la structure de la base |
| **Lombok** | Générer automatiquement getters, setters, constructeurs (moins de code) |
| **DevTools** | Redémarrer automatiquement l'application pendant le développement |

**Ajoutées ensuite :** Spring Security + client OAuth2 (`spring-boot-starter-security-oauth2-client`, étape 13), **Apache POI** 5.5.1 (Excel) et **OpenPDF** 2.0.5 (PDF, dernière version compatible Java 17) (étape 15).

---

## 1.4 Configuration : `application.yaml`

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/lms_db
    username: postgres
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
    properties:
      hibernate:
        jdbc:
          time_zone: UTC
  flyway:
    enabled: true
  servlet:
    multipart:
      max-file-size: 20MB
      max-request-size: 20MB
server:
  port: 8080
lms:
  ai:
    provider: gemini        # fake | gemini (étape 11)
    gemini:
      api-key: ${LMS_GEMINI_API_KEY:}
      model: gemini-3.5-flash
      url: https://generativelanguage.googleapis.com/v1beta/models
  files:
    dir: uploads            # dossier des PDF importés (étape 12)
```

| Réglage | Pourquoi |
|---|---|
| `password: ${DB_PASSWORD}` | Le mot de passe vient d'une **variable d'environnement** Windows : jamais dans le code ni sur Git (sécurité) |
| `ddl-auto: validate` | Hibernate **vérifie** au démarrage que les entités Java correspondent aux tables, mais ne **modifie jamais** la base. C'est Flyway qui décide de la structure |
| `open-in-view: false` | Les accès à la base restent dans les services (transactions maîtrisées), jamais dans les controllers |
| `time_zone: UTC` | Les dates circulent toujours en UTC entre Java et PostgreSQL |
| `flyway.enabled: true` | Les migrations s'exécutent automatiquement au démarrage |
| `servlet.multipart` | Taille maximum d'un envoi de fichier (étape 12) |
| `lms.ai` | Fournisseur d'IA du quiz, clé (variable `LMS_GEMINI_API_KEY`), modèle (étape 11) |
| `lms.files.dir` | Dossier de rangement des PDF, ignoré par Git (étape 12) |

Variable d'environnement (une seule fois, puis redémarrer VS Code) :
```powershell
[Environment]::SetEnvironmentVariable("DB_PASSWORD", "mot_de_passe", "User")
```

Même principe pour la clé de l'IA (étape 11) : `setx LMS_GEMINI_API_KEY "…"`.

**Packages ajoutés ensuite :** `ai/` (interface `QuizAiClient` et ses implémentations, étape 11), `file/` (module d'import des PDF, étape 12), `security/` (connexion de l'admin, étape 13) et `salesforce/` (lecture des employés, étape 14).

**Les secrets** (identifiant et secret Salesforce, admin initial) sont dans `config/secrets.yaml`, **exclu de Git**, importé par `spring.config.import: optional:file:./config/secrets.yaml` ; un modèle sans valeurs (`config/secrets.example.yaml`) est versionné. Voir étape 13.

---

## 1.5 Architecture en couches

| Package | Rôle |
|---|---|
| `controller` | Adresses de l'API. Reçoit la requête, appelle le service. **Aucune logique** |
| `service` | **Règles métier**, transactions, conversion entité → DTO, historique |
| `repository` | Accès à la base (interfaces Spring Data). `repository/status` = historiques des statuts, `repository/dashboard` = statistiques |
| `entity` | Classes Java = tables. `entity/view` = vues SQL, `entity/status` = historiques des statuts, `entity/enums` = listes fixes |
| `dto` | Objets échangés avec le frontend (entrée et sortie) |
| `exception` | Gestion centralisée des erreurs |
| `config` | Configuration (CORS) |

**Pourquoi des couches ?** Une responsabilité par couche : code lisible, facile à tester et à modifier sans tout casser.

---

## 1.6 Notions clés à maîtriser

| Notion | Explication simple |
|---|---|
| **JPA / Hibernate** | JPA est la norme Java pour relier objets et tables ; Hibernate l'implémente. Une classe `@Entity` = une table, un champ = une colonne |
| **Repository** | Interface qui hérite de `JpaRepository` : `findAll`, `findById`, `save` sont fournis. Une méthode comme `findAllByOrderByNameAsc()` génère le SQL **à partir de son nom** |
| **DTO** (`record`) | Objet simple envoyé ou reçu par l'API. On n'expose jamais une entité : on choisit ce qu'on envoie. Méthode `from()` = conversion entité → DTO |
| **`@Transactional`** | Toutes les opérations de la méthode forment **un seul bloc** : si une étape échoue, **tout est annulé**. `readOnly = true` pour les lectures (plus sûr, plus rapide) |
| **Injection de dépendances** | Spring crée les objets et les donne aux classes qui en ont besoin. `@RequiredArgsConstructor` (Lombok) crée le constructeur qui les reçoit |
| **Lombok** | `@Getter` / `@Setter` : getters/setters ; `@NoArgsConstructor` : constructeur vide ; `@RequiredArgsConstructor` : constructeur avec les champs `final` |
| **`Optional`** | « Boîte » qui contient un résultat ou rien. `findById(id).orElseThrow(...)` = « si rien, lance une erreur » |

---

## 1.7 La base avec Flyway

**Principe :** les tables ne sont jamais créées à la main. Flyway exécute des scripts SQL au démarrage, dans l'ordre, et les note dans la table `flyway_schema_history`.

| Fichier (`src/main/resources/db/migration/`) | Contenu |
|---|---|
| `V1__init_schema.sql` | **Structure** : tables, contraintes, index (identique à `schema2.sql`, dates en TIMESTAMPTZ) |
| `V2__seed_reference_data.sql` | **Données de référence** : catégories, niveaux, statuts…, 4 pays (MG, MU, FR, KE), identifiants fiscaux (NIF, STAT, BRN, TAN) |
| `V3__seed_competences.sql` | Les 6 compétences de départ |
| `V4__status_history.sql` | **Historique des statuts** : tables de statuts, 6 tables d'historique, reprise des données, suppression des anciennes colonnes de statut, 6 vues de statut actuel, corrections (`PUBLISH` supprimé, `competence` → `competency`, statut `VALIDATED` du quiz) |
| `V5__session_details.sql` | Sessions : table `room` (salles par pays) et colonnes mode, places, lien, pays, salle |
| `V6__seed_rooms.sql` | Les salles de formation |
| `R__v_reference_data.sql` | Vue des 14 tables de référence |
| `R__v_admin_action_history.sql` | Vue de l'historique du contenu |
| `R__v_company_list.sql`, `R__v_trainer_list.sql`, `R__v_training_list.sql`, `R__v_learning_path_list.sql`, `R__v_session_list.sql` | Vues des listes (entreprises, formateurs, catalogue, learning paths, sessions) |
| `R__v_dashboard_kpi.sql`, `R__v_dashboard_training_by_category.sql`, `R__v_dashboard_trainer_workload.sql` | Vues des statistiques du dashboard |

**Règles :**
- Nommage : `V` + numéro + `__` (deux underscores) + description + `.sql`. Avec un seul underscore, le fichier est **ignoré sans erreur**.
- Un fichier `V` déjà appliqué **ne se modifie jamais** (Flyway compare une empreinte, le *checksum*, et refuse de démarrer). Toute évolution = nouveau fichier `V3__...sql`.
- Les fichiers `R__` (répétables) sont réexécutés à chaque modification : idéal pour les vues (`CREATE OR REPLACE VIEW`). Nouvelle colonne d'une vue = **à la fin**.
- Structure (V1) et données (V2) séparées : ajouter un pays ne touche pas la structure.

---

## 1.8 TIMESTAMPTZ

- `TIMESTAMP` = date + heure **sans fuseau** : « 22h39 », mais de quel pays ?
- `TIMESTAMPTZ` = **instant absolu**, stocké en UTC, converti dans le fuseau de celui qui lit.
- **Pourquoi :** Spoon Consulting travaille sur plusieurs fuseaux (Madagascar UTC+3, Maurice UTC+4, France…). L'historique doit dire **exactement** quand une modification a eu lieu.
- **En Java :** type `Instant`. **En JSON :** `"2026-09-26T19:39:30Z"` (Z = UTC). **Dans Vue :** `toLocaleString()` affiche l'heure locale.

---

## 1.9 Les vues SQL (exigence de l'école)

Une vue = une requête SQL enregistrée, interrogée comme une table, sans stocker de données.

Le projet compte **17 vues** :

| Vue | Rôle |
|---|---|
| `v_reference_data` | Empile les 14 tables de référence avec `UNION ALL` (colonnes `ref_type`, `ref_id`, `code`, `label`, clé unique `row_key`) |
| `v_admin_action_history` | Historique du contenu lisible : action + type + admin + champ + ancienne/nouvelle valeur |
| `v_company_current_status`, `v_trainer_current_status`, `v_training_current_status`, `v_learning_path_current_status`, `v_session_current_status`, `v_quiz_current_status` | **Statut actuel** de chaque élément = dernière ligne de sa table d'historique (`DISTINCT ON` + tri par date décroissante) |
| `v_company_list` | Entreprise + pays + statut actuel + nombre de formateurs + adresse |
| `v_trainer_list` | Formateur + type + pays + entreprise + statut actuel |
| `v_training_list` | Formation + libellés + statut actuel + rôles cibles + nombre de modules |
| `v_learning_path_list` | Parcours + statut actuel + nombre de sections et de formations + durée totale |
| `v_session_list` | Session + formation + mode + lieu + statut actuel + formateurs + motif d'annulation |
| `v_dashboard_kpi`, `v_dashboard_training_by_category`, `v_dashboard_trainer_workload` | Statistiques du dashboard |

Les 6 vues de statut actuel sont créées dans `V4` (et non dans des fichiers `R__`) : les vues de liste en dépendent, et Flyway exécute les `R__` par ordre alphabétique.

**Pourquoi :** jointures écrites une seule fois dans la base, code Java plus simple, une seule requête.
**Limite :** on n'écrit jamais dans une vue. **En Java :** entité `@Immutable` (lecture seule) dans `entity/view/`.

---

## 1.10 Le socle commun

### CORS (`config/CorsConfig`)
Autorise le frontend (`http://localhost:5173`) à appeler `/api/**` (GET, POST, PUT, PATCH, DELETE). Sans ça, le navigateur bloque les appels.

### `TimestampedEntity`
Classe mère (`@MappedSuperclass`) avec `createdAt` et `updatedAt` (`Instant`), remplies automatiquement par `@CreationTimestamp` / `@UpdateTimestamp`. Les entités qui ont ces colonnes en héritent (**principe DRY** : ne pas se répéter). Pas de setter : personne ne modifie ces dates à la main.

### Les exceptions (package `exception`)

| Fichier | Rôle |
|---|---|
| `ErrorResponse` | **Format unique** du JSON d'erreur : `status`, `error`, `message`, `fieldErrors`, `timestamp` |
| `ResourceNotFoundException` | Erreur à lancer quand un élément **n'existe pas** → 404 |
| `BusinessException` | Erreur à lancer quand une **règle métier** n'est pas respectée → 400 |
| `GlobalExceptionHandler` | **Attrape toutes les erreurs** (`@RestControllerAdvice`) et renvoie le bon code HTTP |

| Erreur attrapée | Code | Cas |
|---|---|---|
| `ResourceNotFoundException` | 404 | élément introuvable |
| `NoResourceFoundException` | 404 | adresse inexistante (ex : `/favicon.ico`) |
| `BusinessException` | 400 | règle métier |
| `MethodArgumentTypeMismatchException` | 400 | paramètre invalide (ex : `/api/history/TOTO/1`) |
| `MethodArgumentNotValidException` | 400 | champs invalides (`@Valid`), avec le détail par champ |
| `DataIntegrityViolationException` | 409 | la base refuse (doublon, donnée liée) |
| `Exception` | 500 | erreur imprévue : message générique, détail uniquement dans les logs |

**Langue des messages :** tout ce que l'utilisateur voit (règles métier, validation, erreurs) est en **anglais**, comme l'interface. Les commentaires du code restent en français. Exemples : `Training not found (id 5)`, `Some fields are invalid`, `An internal error occurred`.

**Ids de référence venant du client :** ils sont vérifiés avec `referenceDataService.checkExists(...)`. Un id inconnu (ex : `deliveryModeId: 99`) donne une **400** claire (`Invalid delivery mode (id 99)`), jamais une 500.

**Pourquoi des fichiers séparés ?** Chaque exception a un **sens** précis (introuvable ≠ règle métier), donc un code HTTP différent. Le handler centralise tout : les services font juste `throw`, sans `try/catch` dans les controllers. **Sécurité :** aucun détail technique n'est envoyé à l'utilisateur.

---

## 1.11 Les données de référence

| Endpoint | Renvoie | Fichiers |
|---|---|---|
| `GET /api/references` | Toutes les listes code/label, rangées par nom de liste | vue `v_reference_data`, `ReferenceDataView`, `ReferenceDataViewRepository`, `ReferenceDto`, `ReferenceDataService.getAllReferences()`, `ReferenceDataController` |
| `GET /api/countries` | Pays triés par nom + leurs identifiants fiscaux | `Country`, `TaxIdType`, `CountryRepository` (`findAllByOrderByNameAsc()`), `CountryDto`, `TaxIdTypeDto`, `getCountries()` |

- **Pourquoi des tables de référence ?** Intégrité (clé étrangère), source unique, évolution par migration, `code` technique séparé du `label` affiché.
- **Pourquoi une vue pour les 12 tables ?** Elles ont la même forme : 1 vue + 1 entité au lieu de 12 entités + 12 repositories.
- **Pourquoi `Country` et `TaxIdType` à part ?** Structure différente (id `BIGINT`, clé étrangère `country_id`, code unique par pays, dates). `Country` a un `@OneToMany` vers ses `TaxIdType`.
- Données **en lecture seule** dans l'API : elles changent uniquement par migration.
- **Tri par méthode nommée** (`findAllByOrderByNameAsc()`) plutôt que `findAll(Sort.by("name"))` : Spring vérifie le nom du champ **au démarrage**, une faute est donc détectée tout de suite.
- **`getId(refType, code)`** : renvoie l'id d'une valeur de référence à partir de son code (ex : `getId("actionTypes", "CREATE")`). Méthode unique utilisée par tous les services : aucun id écrit en dur.
- **`getCode(refType, id)`** : l'inverse (ex : `getCode("lessonTypes", 1)` → `THEORY`), utilisé pour lire le code d'un statut ou d'un type de leçon.
- **`checkExists(refType, id, libellé)`** : vérifie qu'un id envoyé par le client existe dans la liste ; sinon `BusinessException` (400) `Invalid <libellé> (id n)`.

---

## 1.12 L'historique des actions (traçabilité)

**Objectif :** savoir **qui** a modifié **quoi**, **quand**, avec l'**ancienne** et la **nouvelle** valeur, pour retrouver la valeur d'un champ à un instant T.

| Table | Contenu |
|---|---|
| `admin_action_history` | une ligne **par action** : admin, type (CREATE/UPDATE/DELETE), entité, id, date |
| `admin_action_field_change` | une ligne **par champ** : nom, ancienne valeur, nouvelle valeur |

**`AuditService`**

| Méthode | Rôle |
|---|---|
| `logCreate(entité, id, valeurs)` | Enregistre toutes les valeurs de départ |
| `logUpdate(entité, id, avant, après)` | Compare les deux « photos » ; enregistre **uniquement les champs modifiés** (y compris les champs disparus). Rien si rien n'a changé |
| `logDelete(entité, id, valeurs)` | Enregistre les dernières valeurs (prévu pour les modules suivants) |
| `getHistory(entité, id)` | Lit l'historique via la vue `v_admin_action_history` |
| `str(valeur)` | Convertit une valeur en texte (`null` reste `null`) |

- **Photo (`snapshot`)** : une `LinkedHashMap` « nom du champ → valeur en texte », faite par chaque service métier.
- **`@Transactional`** : l'historique est écrit **dans la même transaction** que la modification → jamais de modification sans trace.
- **Entités** : `AdminActionHistory` (avec `@OneToMany` + `cascade` vers ses changements), `AdminActionFieldChange`. **Enum** `AuditedEntity` (COMPANY, TRAINER…) pour éviter les fautes de frappe.
- **`admin_id`** est rempli avec l'admin connecté depuis l'étape 13 (`CurrentAdminService`).
- **Endpoint :** `GET /api/history/{entité}/{id}`.

### Deux historiques séparés

| Historique | Trace | Tables |
|---|---|---|
| **Contenu** | quel champ a changé (titre, email, structure, formateurs affectés…) | `admin_action_history` + `admin_action_field_change` |
| **Cycle de vie (statuts)** | par quels statuts l'élément est passé (ACTIVE/INACTIVE, DRAFT/PUBLISHED/ARCHIVED…) | une table `*_status_history` par élément |

Un changement de statut va **uniquement** dans l'historique des statuts : les photos de l'historique du contenu ne contiennent plus `active` ni `statusId`. Les statuts sont gérés par **`StatusHistoryService`** (étape 7).

---

## 1.13 Les tests

| Type | Où | Ce qui est testé |
|---|---|---|
| Tests manuels de l'API | `lms-backend/requests/*.http` (REST Client, avec variables `@...`) | chaque adresse : cas valides, erreurs de validation, règles métier, 404 |
| Test de démarrage | `LmsBackendApplicationTests` | l'application démarre (Flyway + validation Hibernate) ; **nécessite la base** (`DB_PASSWORD`) |
| **Tests unitaires des règles métier** | `src/test/java/.../service/TrainingServiceTest`, `TrainingSessionServiceTest` | 4 règles, **sans base de données** |

**Tests unitaires (JUnit 5 + Mockito)** : les repositories et les autres services sont remplacés par des **faux objets** (`@Mock`) ; le vrai service est construit avec ces faux objets (`@InjectMocks`). Chaque test vérifie le **message exact** de l'erreur et qu'**aucune donnée n'a été enregistrée** (`verify(..., never())`).

| Test | Règle |
|---|---|
| `publish_trainingWithoutLesson_isRefused` | une formation sans leçon ne peut pas être publiée |
| `archive_alreadyArchivedTraining_isRefused` | une formation archivée ne peut pas être archivée à nouveau |
| `cancel_completedSession_isRefused` | une session terminée ne peut pas être annulée |
| `create_endDateBeforeStartDate_isRefused` | la date de fin doit être ≥ la date de début |

Lancement : `.\mvnw.cmd test "-Dtest=*ServiceTest"` (sans base) ou `.\mvnw.cmd test` (tous, avec la base). Mockito et JUnit 5 sont fournis par les starters de test de Spring Boot.

---

## 1.14 Problèmes rencontrés

| Problème | Cause | Solution |
|---|---|---|
| Erreur VS Code `sts.java.addClasspathListener` | Conflit d'extensions au chargement | Recharger la fenêtre, nettoyer le cache Java |
| `checksum mismatch` | Migration V1 modifiée après application | Recréer la base (`DROP DATABASE lms_db WITH (FORCE)`), ne plus modifier une migration appliquée |
| `password authentication failed` | `DB_PASSWORD` absent du terminal | Variable d'environnement permanente |
| `checksum mismatch` sur la V4, « Applied to database : 0 » | Backend allumé à la création du fichier V4 encore **vide** : DevTools a redémarré et Flyway a enregistré une V4 vide | Supprimer la fausse ligne de `flyway_schema_history` (jamais `flyway repair`) ; garder le backend arrêté pendant l'écriture d'une migration |
| Sauvegarde illisible (`ÿ_` au début) | `pg_dump ... > fichier` dans PowerShell écrit en UTF-16 | `pg_dump -U postgres -f fichier.sql lms_db` |
| Erreurs `favicon.ico` en 500 | Icône demandée par le navigateur | Handler `NoResourceFoundException` → 404 |
| `Unresolved compilation problem` | Fichier Java en erreur compilé par VS Code | Corriger, puis `.\mvnw.cmd clean compile` |
| ≈ 50 fichiers difficiles à expliquer | Code trop générique | Simplification : vue `v_reference_data`, `from()` dans les DTO, boucles `for` → ≈ 25 fichiers |

---

## 1.15 Commandes utiles (dans `lms-backend/`)

| Action | Commande |
|---|---|
| Compiler (proprement) | `.\mvnw.cmd clean compile` |
| Lancer | `.\mvnw.cmd spring-boot:run` |
| Se connecter à la base | `psql -U postgres -d lms_db` |
| Lister les vues | `psql -U postgres -d lms_db -c "\dv"` |
| Décrire une table | `psql -U postgres -d lms_db -c "\d company"` |
| Tester l'API | fichiers `.http` dans `requests/` (extension REST Client) |

---

## 1.16 Questions possibles du jury

**Pourquoi `ddl-auto: validate` et pas `update` ?** `update` laisse Hibernate modifier la base tout seul, sans trace. Avec `validate`, la structure est décidée uniquement par les migrations Flyway, versionnées et rejouables.

**Pourquoi Flyway ?** La base évolue avec des scripts versionnés : on sait quelle version est appliquée, et on peut recréer la même base sur n'importe quel poste.

**À quoi sert `@Transactional` ?** À regrouper plusieurs opérations en un bloc indivisible. Exemple : enregistrer une entreprise **et** son historique ; si l'un échoue, rien n'est enregistré.

**Pourquoi des DTO ?** Pour contrôler ce qui entre et sort de l'API, et ne jamais exposer la structure interne de la base.

**Pourquoi TIMESTAMPTZ ?** Pour un historique fiable sur plusieurs fuseaux horaires : chaque date est un instant absolu.

**Pourquoi des vues SQL ?** Centraliser les jointures dans la base, simplifier le Java, répondre à l'exigence de l'école.

**Comment avez-vous testé les règles métier ?** Avec des fichiers `.http` pour chaque adresse de l'API, et des tests unitaires JUnit 5 + Mockito qui vérifient les règles principales sans base de données (message exact et aucune donnée enregistrée).
