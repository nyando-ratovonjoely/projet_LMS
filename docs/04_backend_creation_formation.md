# 4. Backend – Module Formations (Training) : création

## 4.1 Objectif

Créer une **formation complète** en une seule fois : informations générales, public cible, compétences, et toute la structure **modules → leçons → pièces jointes**. La formation est créée au statut **DRAFT** (brouillon).

**Pièces jointes :** pour un **lien**, on enregistre l'adresse ; pour un **PDF**, on enregistre son nom, son extension et son adresse **`file_url`**, renvoyée par le module d'import (**étape 12**). À l'origine, seuls le nom et l'extension étaient enregistrés.

**Tables utilisées :**

| Table | Contenu | Relation |
|---|---|---|
| `training` | titre, description, catégorie, jours, mode, niveau, fournisseur, places, outline, outcomes, statut | — |
| `training_target_role` | rôles cibles (F0, G1…) | plusieurs par formation |
| `training_competency` | compétence + niveau | plusieurs par formation |
| `module` | titre, position | plusieurs par formation |
| `lesson` | titre, position, type, durée | plusieurs par module |
| `lesson_attachment` | type (FILE/LINK), nom, extension, lien, position | plusieurs par leçon |
| `competency` | liste des compétences (Business Acumen…) | table de référence |

**Endpoints :**

| Action | Adresse | Code |
|---|---|---|
| Créer une formation | `POST /api/trainings` | 201 (renvoie l'id) |
| Liste des compétences | `GET /api/competencies` | 200 |
| Historique | `GET /api/history/TRAINING/{id}` | 200 |

---

## 4.2 Fichiers créés

| Couche | Fichier | Rôle |
|---|---|---|
| Migration | `V3__seed_competences.sql` | Les 6 compétences de départ |
| Entity | `Training`, `TrainingModule`, `Lesson`, `LessonAttachment` | Tables de la formation |
| Embeddable | `TrainingCompetency` | Une ligne de `training_competency` |
| Entity | `Competency` | Table `competency` (lecture seule) |
| Repository | `TrainingRepository`, `CompetencyRepository` | Accès aux données |
| DTO | `TrainingRequest` (avec records imbriqués), `CompetencyDto` | Entrée du formulaire, sortie compétences |
| Service | `TrainingService`, `ReferenceDataService` (complété) | Création + historique ; `getCompetencies()`, `getId()` |
| Controller | `TrainingController`, `ReferenceDataController` (complété) | Adresses de l'API |
| Tests | `requests/trainings.http` | Requêtes de test |

---

## 4.3 Les compétences

- La table `competency` (nommée `competence` jusqu'à la V4) était vide → migration **`V3__seed_competences.sql`** (Business Acumen, Leadership, AI Driven, AI Solution Architect, Project Management, Technical Expertise). Toute modification future = nouveau fichier `V4`.
- `Competency` : entité `@Immutable`, `CompetencyRepository` (`findAllByOrderByNameAsc()`, tri par nom), `CompetencyDto.from()`, `ReferenceDataService.getCompetencies()`, `GET /api/competencies`.
- **Pourquoi pas dans la vue `v_reference_data` ?** Structure différente : un `name` au lieu de `code` + `label`, et un id `BIGINT` au lieu de `SMALLINT`. Même raison que pour les pays.

---

## 4.4 Les entités : un arbre

```
Training
 ├── targetRoleIds        (@ElementCollection → training_target_role)
 ├── competencies         (@ElementCollection → training_competency)
 └── modules              (@OneToMany, cascade)
      └── lessons         (@OneToMany, cascade)
           └── attachments (@OneToMany, cascade)
```

### `Training` (hérite de `TimestampedEntity`)
| Élément | Explication |
|---|---|
| Liens en **simples ids** (`Short categoryId`, `deliveryModeId`, `levelId`, `providerTypeId`) — le **statut n'est pas dans l'entité** : il est historisé dans `training_status_history` | Règle du projet ; `Short` car ce sont des `SMALLINT` |
| `BigDecimal numberOfDays` | Colonne `NUMERIC(4,1)` : décimales **exactes** (0.5 jour) |
| `@Column(length = 131072) outline` | Texte riche long (`VARCHAR(131072)`, même limite que Salesforce) |
| `providerTypeId` | Fournisseur interne/externe → table `trainer_type` |

### `@ElementCollection` (public cible et compétences)
```java
@ElementCollection
@CollectionTable(name = "training_target_role", joinColumns = @JoinColumn(name = "training_id"))
@Column(name = "target_role_id")
private Set<Short> targetRoleIds = new LinkedHashSet<>();
```
- Pour une table de liaison qui ne contient **que des valeurs**, pas besoin d'entité ni de repository : JPA lit et écrit la table à partir de la collection Java.
- **`Set`** : un rôle ne peut être choisi qu'une fois.
- **`TrainingCompetency`** est un **`@Embeddable`** : un « morceau de ligne » (`competencyId` + `competencyLevelId`), pas une entité.

### `TrainingModule`, `Lesson`, `LessonAttachment`
| Élément | Explication |
|---|---|
| Nom `TrainingModule` | `Module` existe déjà en Java (`java.lang.Module`) ; la table reste `module` |
| `@ManyToOne` vers le parent | Chaque module connaît sa formation, chaque leçon son module… |
| `@OneToMany(cascade = ALL, orphanRemoval = true)` | Enregistrer la formation enregistre **tout l'arbre** |
| `@OrderBy("position")` | Les enfants sont toujours lus dans l'ordre |
| `position` | Ordre dans le formulaire (1, 2, 3…) |
| `LessonAttachment` sans `TimestampedEntity` | La table a `created_at` mais **pas** `updated_at` → `@CreationTimestamp` sur un champ à part |

**Conséquence :** un seul `TrainingRepository` et **un seul `save()`** suffisent pour toute la formation.

---

## 4.5 Le DTO `TrainingRequest`

Tout le formulaire dans **un seul fichier**, grâce à des **records imbriqués** :
```
TrainingRequest
 ├── competencies : List<CompetencyRequest>   (competencyId, competencyLevelId)
 └── modules      : List<ModuleRequest>        (title, lessons)
      └── lessons : List<LessonRequest>        (title, lessonTypeId, durationMinutes, attachments)
           └── attachments : List<AttachmentRequest> (attachmentTypeId, name, fileExtension, externalLink, fileUrl)
```

| Validation | Règle |
|---|---|
| `@NotBlank` | titres (formation, module, leçon), nom de pièce jointe |
| `@NotNull` | catégorie, jours, mode, niveau, fournisseur, type de leçon, durée |
| `@DecimalMin("0.1")` + `@Digits(integer = 3, fraction = 1)` | jours > 0, une décimale maximum (compatible `NUMERIC(4,1)`) |
| `@Min(1)` | places, durée d'une leçon |
| `@Size(max = …)` | identique aux colonnes SQL (200, 255, 500, 131072…) |
| **`@Valid` sur chaque liste** | la validation **descend dans tous les niveaux** |

Exemple d'erreur imbriquée : `modules[0].lessons[1].title` → « Lesson title is required ».

**Contrôle des références (`checkReferences`)** : catégorie, mode, niveau, fournisseur, rôles cibles, compétences et leurs niveaux, types de leçon et de pièce jointe doivent **exister** ; sinon 400 `Invalid <champ> (id n)` (ex : `Invalid lesson type (id 42)`).

---

## 4.6 Le service `TrainingService`

Dépendances : `TrainingRepository`, `ReferenceDataService`, `AuditService`, `StatusHistoryService`.

### `create(request)` — `@Transactional`
1. **Règle métier** : `checkCompetencies` (pas de compétence en double).
2. **Remplir** : nouvelle formation, `copyFields`, `addModules`.
3. **Enregistrer** : `trainingRepository.save(training)` → la cascade enregistre modules, leçons et pièces jointes.
4. **Statut de départ** : ligne **DRAFT** dans `training_status_history` (`statusHistoryService.changeTrainingStatus`).
5. **Historique du contenu** : `logCreate(TRAINING, id, snapshot)`.
6. Renvoie l'**id** de la formation.

### Méthodes privées
| Méthode | Rôle |
|---|---|
| `copyFields` | Champs généraux + public cible (`clear` puis `addAll`) + compétences |
| `addModules` | Crée chaque module (titre, position, lien vers la formation), puis appelle `addLessons` |
| `addLessons` | Crée chaque leçon (titre, position, type, durée, lien vers le module), puis appelle `addAttachments` |
| `addAttachments` | **Règle : un lien doit avoir une adresse** ; crée chaque pièce jointe (type, nom, extension, lien, position) |
| `checkCompetencies` | Un `HashSet` : `seen.add(id)` renvoie `false` si l'id y est déjà → doublon |
| `snapshot` | Photo pour l'historique : champs principaux, rôles cibles (`"1,4,7"`), compétences (`"compétence:niveau"`), nombre de modules et de leçons |

**Un niveau de structure = une méthode** (`addModules` → `addLessons` → `addAttachments`) : pas de boucles imbriquées difficiles à lire.

### Points importants
- **Transaction** : si une règle échoue (même sur une pièce jointe de la 3ᵉ leçon), l'exception annule **tout** : aucune formation incomplète en base.
- **Ids des listes** (catégorie, mode…) non revérifiés un par un : la **clé étrangère** de la base refuse un id inexistant (409). Le frontend n'envoie que des ids venant de la base.
- **Historique triés** (`Collections.sort`) : les rôles et compétences sont toujours dans le même ordre, ce qui permettra de comparer correctement lors des modifications.
- **Historique détaillé des modules/leçons** : prévu avec l'étape de modification.

---

## 4.7 `ReferenceDataService.getId(refType, code)`

```java
public Short getId(String refType, String code)   // ex : getId("trainingStatuses", "DRAFT")
```
- Renvoie l'id d'une valeur de référence à partir de son **code** (via la vue `v_reference_data`).
- **Méthode unique** utilisée par tous les services : `StatusHistoryService` (statuts), `TrainingService` (LINK), `TrainerService` (EXTERNAL), `AuditService` (CREATE, UPDATE, DELETE). Son inverse, `getCode(refType, id)`, traduit un id en code.
- **Pourquoi ?** Les ids dépendent de l'ordre d'insertion en base ; les **codes**, eux, ne changent jamais. Aucun id n'est écrit en dur dans le code.

---

## 4.8 Le controller `TrainingController`

```java
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
public Long create(@Valid @RequestBody TrainingRequest request)
```
Reçoit tout le formulaire, déclenche la validation en profondeur, renvoie **201** avec l'id.

---

## 4.9 Exemple complet

1. Vue envoie `POST /api/trainings` : formation + 1 module + 1 leçon + 1 fichier + 1 lien.
2. `@Valid` vérifie **tous les niveaux** (sinon 400 + liste des erreurs).
3. `checkCompetencies` → OK.
4. `copyFields`, puis `addModules` → `addLessons` → `addAttachments` (le lien a bien une adresse).
5. **Un seul `save`** : PostgreSQL crée 1 ligne `training`, les lignes de rôles et de compétences, 1 `module`, 1 `lesson`, 2 `lesson_attachment`.
6. `logCreate` : action CREATE avec titre, catégorie, `moduleCount = 1`, `lessonCount = 1`…
7. Réponse **201** avec l'id.

**Tests `requests/trainings.http` :** création complète (201), champs invalides à tous les niveaux (400 + `fieldErrors`), historique (Create).

---

## 4.10 Questions possibles du jury

**Pourquoi enregistrer toute la formation en une seule requête ?** Pour une seule transaction : la formation et toute sa structure sont enregistrées ensemble, ou rien du tout.

**Qu'est-ce que la cascade ?** Une option JPA : une opération sur le parent (enregistrer la formation) s'applique aussi à ses enfants (modules, leçons, pièces jointes). Un seul repository et un seul `save()` suffisent.

**Pourquoi `@ElementCollection` ?** Les tables `training_target_role` et `training_competency` ne contiennent que des valeurs liées à la formation ; pas besoin d'en faire des entités.

**Pourquoi `BigDecimal` pour le nombre de jours ?** Les nombres décimaux classiques (`double`) sont approximatifs ; `BigDecimal` est exact, comme le type `NUMERIC` de PostgreSQL.

**Comment l'ordre des modules et leçons est-il conservé ?** Chaque élément reçoit une `position` selon l'ordre du formulaire, et `@OrderBy("position")` les relit dans cet ordre.

**Pourquoi le statut DRAFT ?** Une formation se construit d'abord en brouillon ; la publication (PUBLISHED) sera une action séparée, avec ses propres règles.

**Où sont stockés les fichiers ?** Dans le module d'import (étape 12) : la formation n'enregistre que l'adresse du PDF (`file_url`), vérifiée par `@Pattern`.
