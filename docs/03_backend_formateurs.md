# 3. Backend – Module Formateurs (Trainer)

## 3.1 Objectif

Gérer les **formateurs** de Spoon Consulting :
- **Internes** : employés Spoon (données issues de Salesforce, identifiant `salesforce_employee_id`) → **importés depuis Salesforce : voir l'étape 14**
- **Externes** : consultants rattachés à une **entreprise partenaire** (`company_id`)

Fonctionnalités réalisées : liste, détail, création et modification d'un **externe**, activation/désactivation (interne ou externe), **historique champ par champ**.

**Tables utilisées :**
- `trainer` : prénom, nom, email (unique), téléphone, pays, spécialité, type, entreprise (externe), identifiant Salesforce (interne)
- `trainer_status_history` : **historique des statuts** (ACTIVE / INACTIVE) ; le statut actuel = la dernière ligne
- `trainer_type` : INTERNAL / EXTERNAL (table de référence)

**Endpoints :**

| Action | Méthode + adresse | Code réussite |
|---|---|---|
| Liste | `GET /api/trainers` | 200 |
| Détail | `GET /api/trainers/{id}` | 200 (404 si inexistant) |
| Création d'un externe | `POST /api/trainers/external` | 201 |
| Modification d'un externe | `PUT /api/trainers/external/{id}` | 200 |
| Désactivation | `PATCH /api/trainers/{id}/deactivate` | 200 |
| Réactivation | `PATCH /api/trainers/{id}/activate` | 200 |
| Historique | `GET /api/history/TRAINER/{id}` | 200 |

**Pourquoi `/external` dans l'adresse ?** La création d'un interne sera différente (données venant de Salesforce). L'adresse indique clairement quel type de formateur on crée.

---

## 3.2 Fichiers créés

| Couche | Fichier | Rôle |
|---|---|---|
| Migration | `R__v_trainer_list.sql` | Vue de la liste |
| Entity | `Trainer` | Table `trainer` |
| Entity (vue) | `TrainerListView` | Une ligne de la vue |
| Repository | `TrainerRepository`, `TrainerListViewRepository` | Accès table / vue |
| DTO | `TrainerListDto`, `TrainerDetailDto`, `ExternalTrainerRequest` | Sortie liste, sortie détail, entrée formulaire externe |
| Service | `TrainerService` | Règles métier + historique |
| Controller | `TrainerController` | Adresses de l'API |
| Tests | `requests/trainers.http` | Requêtes de test (REST Client) |

**Même méthode que les entreprises :** liste → détail → création → modification → activation, avec un test et un commit à chaque étape.

---

## 3.3 La liste : vue `v_trainer_list`

```sql
CREATE OR REPLACE VIEW v_trainer_list AS
SELECT t.id, t.first_name, t.last_name, t.email, t.phone, t.specialty,
       (ts.status_code = 'ACTIVE') AS is_active,
       tt.code  AS trainer_type_code,  tt.label AS trainer_type_label,
       t.country_id, co.name AS country_name, co.abbreviation AS country_code,
       t.company_id, c.name AS company_name, c.email AS company_email,
       t.salesforce_employee_id, t.created_at
FROM trainer t
JOIN trainer_type tt ON tt.id = t.trainer_type_id
JOIN country co                  ON co.id = t.country_id
JOIN v_trainer_current_status ts ON ts.trainer_id = t.id
LEFT JOIN company c              ON c.id = t.company_id;
```

| Élément | Explication |
|---|---|
| `JOIN trainer_type` | Récupère le code (`INTERNAL`) et le libellé (« Internal Staff ») du type |
| `JOIN country` | Récupère le nom et le **code** du pays (MG, MU) |
| **`LEFT JOIN company`** | Un **interne n'a pas d'entreprise**. Un `JOIN` simple l'exclurait de la liste ; `LEFT JOIN` le garde, avec une entreprise vide |

Java : `TrainerListView` (`@Immutable`) + `TrainerListViewRepository.findAllByOrderByLastNameAscFirstNameAsc()` (tri par nom puis prénom, SQL généré depuis le nom de la méthode).

---

## 3.4 L'entité `Trainer`

```java
@Getter @Setter @Entity @Table(name = "trainer")
public class Trainer extends TimestampedEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "trainer_type_id", nullable = false) private Short trainerTypeId;
    private String firstName, lastName, email, phone, specialty;
    @Column(name = "country_id", nullable = false) private Long countryId;
    @Column(name = "company_id") private Long companyId;                          // externe
    @Column(name = "salesforce_employee_id") private String salesforceEmployeeId; // interne
}
```

| Élément | Explication |
|---|---|
| Liens en **simples ids** | Même règle que les entreprises : type, pays et entreprise sont des ids ; les noms sont affichés grâce à la vue |
| `Short trainerTypeId` | La colonne est un `SMALLINT` (`trainer_type` utilise `SMALLSERIAL`) → type Java `Short` |
| `companyId` / `salesforceEmployeeId` | Chacun n'est rempli que pour un type de formateur : la base l'autorise (colonnes facultatives), **c'est le service qui contrôle** |
| `unique = true` sur `email` | Reflète la contrainte `UNIQUE` de la table |

---

## 3.5 Le repository `TrainerRepository`

```java
boolean existsByEmailIgnoreCase(String email);                    // création
boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);   // modification
```
- **`existsBy...`** renvoie `true` / `false` : une ligne correspond-elle ?
- **`AndIdNot`** : « en excluant ce formateur ». Sans ça, lors d'une modification, le formateur trouverait **son propre email** et serait refusé.

---

## 3.6 Les DTO

| DTO | Sens | Contenu |
|---|---|---|
| `TrainerListDto` | sortie (liste) | tous les champs de la vue : noms, type (code + libellé), pays (id, nom, code), entreprise (id, nom, email), statut |
| `TrainerDetailDto` | sortie (détail) | champs de la table en **ids** (pour le formulaire) + dates |
| `ExternalTrainerRequest` | entrée | firstName, lastName, email, phone, countryId, **companyId**, specialty |

**Validation de `ExternalTrainerRequest` :** `@NotBlank` (prénom, nom, email, spécialité), `@Email`, `@Size` (identique aux colonnes SQL), `@NotNull` (pays, **entreprise obligatoire pour un externe**).

---

## 3.7 Le service `TrainerService`

Dépendances injectées : `TrainerListViewRepository`, `TrainerRepository`, `CountryRepository`, `CompanyRepository`, `ReferenceDataService`, `AuditService`, `StatusHistoryService`,
et pour la désactivation : `TrainingRepository`, `TrainingSessionRepository`, `SessionListViewRepository`, `TrainingService`, `TrainingSessionService`.
Réglage lu dans `application.yaml` : `lms.trainers.deactivation-notice-days` (2), champ `noticeDays`.

### Méthodes publiques

| Méthode | Transaction | Étapes |
|---|---|---|
| `getAll()` | `readOnly` | Lit la vue → `TrainerListDto.from()` pour chaque ligne |
| `getById(id)` | `readOnly` | `findTrainer(id)` (404) → `TrainerDetailDto.from()` |
| `createExternal(request)` | oui | 1. règles (email libre, pays, entreprise) · 2. nouveau formateur + **type EXTERNAL** + `copyFields` · 3. `save` · 4. `logCreate` · 5. **statut ACTIVE** (`changeTrainerStatus`) |
| `updateExternal(id, request)` | oui | 1. trouver (404) + **vérifier que c'est un externe** · 2. règles · 3. photo avant → `copyFields` → `save` → photo après · 4. `logUpdate` |
| `setActive(id, active)` | oui | trouver (404) · refus si c'est déjà le statut actuel (400) · **réactivation** : `checkCompanyIsActive` puis ACTIVE · **désactivation** : 400 si `leadsSessionSoon`, sinon `deactivateAndUnassign`. Fonctionne pour **interne et externe** |
| `plannedOrInProgressSessions(trainerId)` | — | Sessions du formateur (`session_trainer`) lues dans `v_session_list`, gardées si PLANNED ou IN_PROGRESS |
| `isBlocking(session, today)` | — | **Règle** : PLANNED ou IN_PROGRESS **et** début ≤ aujourd'hui + 2 **et** fin ≥ aujourd'hui (une session en cours bloque toujours) |
| `leadsSessionSoon(trainerId, today)` | — | Vrai si une de ses sessions bloque |
| `deactivateAndUnassign(trainerId, today)` | oui | Retrait des sessions PLANNED qui commencent après aujourd'hui + 2 (`trainingSessionService.removeTrainer`) · retrait de toutes ses formations (`trainingService.unassignTrainer`) · INACTIVE. Le blocage est vérifié **avant** par l'appelant |

Ces 4 méthodes sont **publiques** parce que `CompanyService` les utilise aussi (désactivation d'une entreprise) :
la règle des 2 jours n'est écrite qu'**une seule fois**.

### Méthodes privées

| Méthode | Rôle |
|---|---|
| `findTrainer(id)` | `findById(id).orElseThrow(ResourceNotFoundException)` → 404. Écrite une fois, utilisée partout |
| `externalTypeId()` | `referenceDataService.getId("trainerTypes", "EXTERNAL")` : lit l'id du type à partir de son code. **Jamais écrit en dur** (`2`) |
| `copyFields(trainer, request)` | Recopie les champs du formulaire (`.trim()` sur les textes) |
| `checkEmailIsFree(email, idActuel)` | Email déjà utilisé par **un autre** formateur, **majuscules ignorées** → `This email is already used by another trainer` (message clair au lieu d'une erreur 409 de la base). L'email est enregistré **en minuscules** |
| `checkCountry(countryId)` | Le pays doit exister (`existsById`) |
| `checkCompanyIsActive(trainer)` | **Règle** : réactivation d'un externe refusée si son entreprise est inactive → « The company … is inactive: reactivate it first. » (un interne n'a pas d'entreprise : pas concerné) |
| `checkCompany(companyId, entrepriseActuelle)` | L'entreprise doit exister **et être active** (`statusHistoryService.isCompanyActive`) — sauf si c'est déjà l'entreprise actuelle du formateur |
| `snapshot(trainer)` | Photo pour l'historique : `firstName`, `lastName`, `email`, `phone`, `countryId`, `companyId`, `specialty` (le statut a sa propre table) |

### Les règles métier en détail

| Règle | Pourquoi |
|---|---|
| Un externe a **obligatoirement** une entreprise | Définition d'un formateur externe (validation `@NotNull`) |
| L'entreprise doit être **active** | On ne rattache pas un nouveau formateur à un partenaire désactivé |
| Exception : **entreprise actuelle** conservée | Si l'entreprise a été désactivée après coup, on peut quand même modifier le téléphone ou la spécialité du formateur sans le forcer à changer d'entreprise (variable `isNewCompany`) |
| Email **unique** | Contrainte de la base ; vérifiée avant pour un message compréhensible |
| `updateExternal` refuse un **interne** | Les données d'un interne viennent de Salesforce, pas de ce formulaire |
| **Désactiver au lieu de supprimer** | Le formateur reste dans l'historique et dans les sessions passées ; action réversible |
| **Blocage à 2 jours** | On ne laisse pas une session imminente sans formateur : l'admin le remplace d'abord |
| **Retrait des sessions à venir et des formations** | Un formateur inactif ne doit plus apparaître comme animateur prévu ; les sessions retirées apparaissent dans « Sessions without a trainer » du dashboard |
| **Réactivation après l'entreprise** | Un externe travaille pour une entreprise partenaire : si elle est inactive, lui aussi |

### Pourquoi `@Transactional` ?
Le formateur **et** son historique sont enregistrés ensemble. Si une étape échoue, rien n'est enregistré : jamais de modification sans trace.

---

## 3.8 Le controller `TrainerController`

Préfixe `@RequestMapping("/api/trainers")`. Chaque méthode appelle le service, **sans logique**.

| Méthode | Annotations |
|---|---|
| `getAll` | `@GetMapping` |
| `getById` | `@GetMapping("/{id}")` + `@PathVariable` |
| `createExternal` | `@PostMapping("/external")` + `@ResponseStatus(CREATED)` + `@Valid @RequestBody` |
| `updateExternal` | `@PutMapping("/external/{id}")` + `@PathVariable` + `@Valid @RequestBody` |
| `deactivate` / `activate` | `@PatchMapping("/{id}/deactivate")` / `("/{id}/activate")` |

`PUT` remplace tout le formulaire ; `PATCH` ne modifie qu'une partie (ici le statut).

---

## 3.9 Exemple complet : création d'un formateur externe

1. Vue envoie `POST /api/trainers/external` avec le formulaire.
2. `@Valid` vérifie les champs (sinon 400 + détail par champ, ex : entreprise manquante).
3. `checkEmailIsFree` → `checkCountry` → `checkCompany` (sinon 400 avec un message clair).
4. Nouveau `Trainer` : `trainerTypeId = externalTypeId()`, puis `copyFields`.
5. `save` : PostgreSQL génère l'id.
6. `logCreate` : une action CREATE + une ligne par champ rempli.
7. Fin de transaction → réponse **201** avec `TrainerDetailDto`.

---

## 3.10 Données de test

À cette étape, les formateurs internes ne pouvant pas encore être créés par l'interface, deux formateurs de test ont été ajoutés en SQL (ils ont été **désactivés** après l'étape 14, puisqu'ils n'ont pas d'Id Salesforce) :
```sql
INSERT INTO trainer (trainer_type_id, first_name, ..., country_id, ...)
VALUES ((SELECT id FROM trainer_type WHERE code = 'INTERNAL'), 'Aina', ...,
        (SELECT id FROM country WHERE abbreviation = 'MU'), ...);
```
Les **sous-requêtes** `(SELECT id FROM ... WHERE code = ...)` évitent de deviner les ids. Ces formateurs n'ont pas d'action CREATE dans l'historique (ajoutés hors API).

**Tests `requests/trainers.http` :** création (201), email déjà utilisé (400), sans entreprise (400 + `fieldErrors`), modification de la spécialité (200 + historique), modification d'un interne via `/external` (400), désactivation/réactivation, historique.

---


## 3.10 bis La fiche détaillée d'un formateur (EF-2.5)

**Adresse :** `GET /api/trainers/{id}/profile` → `TrainerProfileDto` (404 si le formateur n'existe pas) :

```java
public record TrainerProfileDto(
        TrainerListDto trainer,          // informations, statut, type, pays, entreprise (vue v_trainer_list)
        List<TrainingListDto> trainings, // ses formations (vue v_training_list), triées par titre
        List<SessionListDto> sessions    // ses sessions (vue v_session_list), date de début décroissante
) {}
```

| Élément | Rôle |
|---|---|
| `TrainerService.getProfile(id)` | lit le formateur dans la vue, puis les ids de ses formations et de ses sessions, puis leurs lignes dans les vues |
| `TrainingRepository.findIdsByTrainerId` | JPQL sur `Training.trainerIds` (table `training_trainer`) |
| `TrainingSessionRepository.findIdsByTrainerId` | JPQL sur `TrainingSession.trainerIds` (table `session_trainer`) |
| `TrainingListViewRepository.findByIdInOrderByTitleAsc`, `SessionListViewRepository.findByIdInOrderByStartDateDesc` | lignes des vues, triées par la base |

**Réutilisation :** les DTO de liste existants (`TrainerListDto`, `TrainingListDto`, `SessionListDto`) ; les vues **ne sont pas modifiées**.

**Deux niveaux d'affectation :** les *formations* viennent de l'affectation au niveau de la formation, les *sessions* de l'affectation au niveau de la session. Un formateur peut animer une session d'une formation sans être affecté à la formation elle-même (EF-7.2 : affectation à une session indépendante de celle de la formation).

**Tests :** `TrainerServiceTest` (formateur inexistant → 404 ; 2 formations triées par titre et 1 session) ; `trainers.http` (PROFILE, PROFILE-404).

---

## 3.11 Questions possibles du jury

**Que se passe-t-il si on désactive un formateur prévu sur une session la semaine prochaine ?** Il est retiré de cette session (historique de la session), de ses formations (historique de la formation), puis passe INACTIVE. La session apparaît dans « Sessions without a trainer » du dashboard. Si la session a lieu dans les 2 jours, la désactivation est refusée.

**Pourquoi ne pas avoir écrit cette règle aussi dans CompanyService ?** Elle est dans `TrainerService`, et `CompanyService` l'appelle pour chaque formateur : une seule règle, un seul endroit à modifier.

**Pourquoi ne peut-on pas réactiver un formateur externe dont l'entreprise est inactive ?** Ce serait incohérent avec la désactivation en cascade : on réactive d'abord l'entreprise, puis les formateurs choisis.

**Que montre la fiche d'un formateur ?** Ses informations, son statut, ses formations et ses sessions, en un seul appel (`/profile`), à partir des vues existantes.

**Quelle différence entre formateur interne et externe dans la base ?** Même table `trainer`, différenciée par `trainer_type_id`. L'interne a un `salesforce_employee_id`, l'externe un `company_id`. Le service contrôle ces règles.

**Pourquoi un `LEFT JOIN` dans la vue ?** Pour garder les formateurs internes, qui n'ont pas d'entreprise.

**Comment garantissez-vous l'unicité de l'email ?** Deux niveaux : contrainte `UNIQUE` en base (sécurité), et vérification dans le service (message clair). La vérification ignore les majuscules (`Jean@x.com` = `jean@x.com`) et l'email est enregistré en minuscules. En modification, `existsByEmailIgnoreCaseAndIdNot` exclut le formateur lui-même.

**Pourquoi ne pas écrire l'id du type EXTERNAL dans le code ?** Les ids dépendent de l'ordre d'insertion en base. On lit l'id à partir du **code** `EXTERNAL`, qui, lui, ne change pas.

**Que se passe-t-il si l'entreprise d'un formateur est désactivée ?** Le formateur la garde et reste modifiable ; en revanche, on ne peut plus y rattacher de **nouveau** formateur.

**Pourquoi ne supprime-t-on pas un formateur ?** Il peut être lié à des formations et des sessions ; la désactivation garde l'historique et reste réversible.
