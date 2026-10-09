# 8. Backend – Module Learning Paths (parcours de formation)

## 8.1 Objectif

Un **learning path** (parcours) regroupe des **formations publiées** dans des **sections ordonnées**, chacune contenant ses formations dans un ordre précis.

```
Parcours « Onboarding Consultant »
 ├── Section 1 « Fondamentaux »      → Formation A, puis Formation B
 └── Section 2 « Approfondissement » → Formation C
```

Fonctionnalités réalisées : **création**, **liste**, **détail**, **modification**, **publication / republication**, **archivage**, avec historique du contenu et **historique des statuts**.

**Tables utilisées :**

| Table | Contenu |
|---|---|
| `learning_path` | nom, description |
| `learning_path_section` | titre, position, lien vers le parcours |
| `learning_path_section_training` | formation + position dans la section |
| `learning_path_status` | DRAFT, PUBLISHED, ARCHIVED (créée par la V4) |
| `learning_path_status_history` | historique des statuts (créée par la V4) |

**Endpoints :**

| Action | Adresse | Code |
|---|---|---|
| Liste | `GET /api/learning-paths` | 200 |
| Détail (sections et formations) | `GET /api/learning-paths/{id}` | 200 (404 si inexistant) |
| Création | `POST /api/learning-paths` | 201 (renvoie l'id) |
| Modification | `PUT /api/learning-paths/{id}` | 200 (404 si inexistant) |
| Publication / republication | `PATCH /api/learning-paths/{id}/publish` | 200 (400 si règle non respectée) |
| Archivage | `PATCH /api/learning-paths/{id}/archive` | 200 (400 si déjà archivé) |
| Historique du contenu | `GET /api/history/LEARNING_PATH/{id}` | 200 |

---

## 8.2 Fichiers créés

| Couche | Fichier | Rôle |
|---|---|---|
| Vue SQL | `R__v_learning_path_list.sql` | Liste des parcours avec statut et compteurs |
| Entity | `LearningPath`, `LearningPathSection` | Tables `learning_path` et `learning_path_section` |
| Embeddable | `LearningPathSectionTraining` | Une ligne de `learning_path_section_training` |
| Entity (statut) | `status/LearningPathStatusHistory` | Une ligne d'historique des statuts |
| Entity (vue) | `view/LearningPathListView` | Une ligne de la vue |
| Repository | `LearningPathRepository`, `LearningPathListViewRepository`, `status/LearningPathStatusHistoryRepository` | Accès aux données |
| DTO | `LearningPathRequest` (records imbriqués), `LearningPathListDto`, `LearningPathDetailDto` | Entrée du formulaire, liste, détail |
| Service | `LearningPathService`, `StatusHistoryService` (complété) | Règles métier, statuts, historique |
| Controller | `LearningPathController` | Adresses de l'API |
| Tests | `requests/learning-paths.http` | Requêtes de test |

---

## 8.3 Les entités : un arbre

```
LearningPath
 └── sections              (@OneToMany, cascade, @OrderBy("position"))
      └── trainings        (@ElementCollection → learning_path_section_training, @OrderBy("position"))
```

| Élément | Explication |
|---|---|
| `LearningPath` (hérite de `TimestampedEntity`) | nom, description ; **pas de champ de statut** (statut historisé) |
| `LearningPathSection` | titre, `position`, `@ManyToOne` vers le parcours, liste des formations |
| `LearningPathSectionTraining` (`@Embeddable`) | `trainingId` + `position` ; pas une entité : la table ne contient que des valeurs |
| `cascade = ALL` + `orphanRemoval` | un seul `save()` enregistre le parcours, ses sections et leurs formations |
| `position` | rempli par le service selon l'ordre du formulaire ; `@OrderBy` relit toujours dans le bon ordre |

**Même modèle que les formations** (formation → modules → leçons) : le jury retrouve la même logique partout.

---

## 8.4 Le DTO de requête `LearningPathRequest`

```
LearningPathRequest
 ├── name         @NotBlank, @Size(max = 200)
 ├── description
 └── sections     @NotEmpty, @Valid
      └── SectionRequest
           ├── title        @NotBlank, @Size(max = 200)
           └── trainingIds  @NotEmpty (au moins une formation)
```
- **`@NotEmpty`** : la liste doit exister **et** contenir au moins un élément.
- **`@Valid`** : la validation descend dans chaque section (erreur du type `sections[0].trainingIds`).

---

## 8.5 Le service `LearningPathService`

Dépendances : `LearningPathRepository`, `LearningPathListViewRepository`, `TrainingRepository`, `StatusHistoryService`, `AuditService`.

### Méthodes publiques

| Méthode | Transaction | Étapes |
|---|---|---|
| `getAll()` | `readOnly` | lit la vue `v_learning_path_list` → `LearningPathListDto.from()` |
| `getById(id)` | `readOnly` | `findLearningPath` (404) → `LearningPathDetailDto.from(path, statusId)` |
| `create(request)` | oui | 1. `checkTrainings` · 2. parcours + `addSections` · 3. `save` · 4. statut **DRAFT** · 5. `logCreate` · renvoie l'id |
| `publish(id)` | oui | trouver (404) · règles de publication · ligne **PUBLISHED** dans l'historique des statuts |
| `update(id, request)` | oui | trouver (404) + statut avant · `checkTrainings` · **photo avant** · nom, description · `sections.clear()` + **`flush()`** + `addSections` · `save` · **photo après** + `logUpdate` · si le parcours était **ARCHIVED** → ligne **DRAFT** |
| `archive(id)` | oui | trouver (404) · refus si déjà archivé · ligne **ARCHIVED** |

### Méthodes privées

| Méthode | Rôle |
|---|---|
| `checkTrainings(sections)` | pour chaque formation : **une seule fois** dans tout le parcours (`HashSet`), elle doit **exister**, et être **publiée** |
| `addSections(path, sections)` | crée les sections (position 1, 2, 3…) et leurs formations (position 1, 2, 3…) |
| `snapshot(path)` | photo pour l'historique du contenu : `name`, `description`, `structure` |
| `structureText(path)` | résumé de la structure avec les **titres** : `Fondamentaux (Salesforce Basics, Data Model) \| Approfondissement (Apex)` |
| `findLearningPath(id)` | trouve le parcours ou lance `ResourceNotFoundException` (404) |
| `trainingTitle(trainingId)` | titre d'une formation, ou `#id` si elle n'existe plus |

### La modification (`update`)

```java
path.getSections().clear();      // orphanRemoval → suppression des anciennes sections (et de leurs formations)
learningPathRepository.flush();  // suppression exécutée tout de suite en base
addSections(path, request.sections());   // recréation dans l'ordre du formulaire
```

| Point | Explication |
|---|---|
| Même parcours | même id, même date de création ; seul `updated_at` change |
| Structure **remplacée** | même principe que les modules d'une formation (étape 5) : plus simple que de comparer section par section |
| **Pourquoi `flush()`** | sans lui, la nouvelle « section 1 » serait insérée avant la suppression de l'ancienne → violation de la contrainte `(learning_path_id, position)` |
| Photo avant **avant** le `clear()` | sinon l'ancienne structure serait déjà perdue pour l'historique |
| Aucune règle réécrite | `checkTrainings`, `addSections` et `snapshot` sont ceux de la création |

---

## 8.6 Les règles de gestion

| Moment | Règle | Message (400) |
|---|---|---|
| Création | nom obligatoire, au moins une section, chaque section a un titre et au moins une formation | messages de validation par champ |
| Création | une formation n'apparaît **qu'une seule fois** dans tout le parcours | « A training can appear only once in the learning path » |
| Création | la formation doit **exister** | « The training X does not exist » |
| Création | la formation doit être **publiée** | « The training "…" is not published » |
| Création | statut de départ **DRAFT** | — |
| Publication | pas déjà publié | « This learning path is already published » |
| Publication | **toutes ses formations doivent encore être publiées** (une formation a pu être archivée depuis la création du parcours) | « Cannot publish: the training "…" is no longer published » |
| Archivage | pas déjà archivé | « This learning path is already archived » |
| Modification | **mêmes règles qu'à la création** (formations publiées, pas de doublon, sections complètes) | mêmes messages |
| Modification | un parcours **archivé** qui est modifié **repasse en DRAFT** ; un parcours publié reste publié | — |

**Cycle de vie** (identique aux formations) :
```
  DRAFT ──publier──► PUBLISHED ──archiver──► ARCHIVED
    │                    ▲                       │
    └──archiver──► ARCHIVED     └──── republier ─┘
  (un parcours ARCHIVED modifié repasse en DRAFT)
```
Les statuts sont lus et changés uniquement par `StatusHistoryService` (`changeLearningPathStatus`, `getLearningPathStatusId`, `getLearningPathStatusCode`) : **chaque changement ajoute une ligne** dans `learning_path_status_history`.

---

## 8.7 La vue `v_learning_path_list`

| Colonne | Calcul |
|---|---|
| `status_id`, `status_code`, `status_label` | `JOIN v_learning_path_current_status` (dernière ligne de l'historique des statuts) |
| `section_count` | `COUNT(*)` des sections du parcours |
| `training_count` | `COUNT(*)` des formations de toutes ses sections |
| `total_days` | `COALESCE(SUM(t.number_of_days), 0)` : somme des jours des formations (0 si aucune) |
| `training_ids` | `string_agg(st.training_id::text, ',')` : ids des formations en un texte (`"1,4,7"`), pour le KPI « Formations Covered » |
| `created_at`, `updated_at` | dates (tri du plus récent au plus ancien) |

- Les sous-requêtes suivent la chaîne **parcours → sections → formations**.
- `training_ids` est ajoutée **à la fin** : avec `CREATE OR REPLACE VIEW`, une nouvelle colonne va toujours en dernier.
- **Pourquoi une vue ?** Une seule requête renvoie tout ce qu'il faut pour la liste, sans calcul côté Java.

---

## 8.8 Les DTO de lecture

| DTO | Contenu |
|---|---|
| `LearningPathListDto` | id, nom, description, statut (id, code, libellé), nombre de sections et de formations, durée totale, dates, `trainingIds` |
| `LearningPathDetailDto` | id, nom, description, `statusId`, `sections` → `SectionDto(id, title, trainingIds)` dans l'ordre, dates |

Le détail renvoie des **ids** de formations : le frontend affiche titres, catégories et durées grâce au catalogue (`GET /api/trainings`). C'est le même principe que le détail d'une formation.

---

## 8.9 Le controller `LearningPathController`

| Méthode | Annotations |
|---|---|
| `getAll` | `@GetMapping` |
| `getById` | `@GetMapping("/{id}")` + `@PathVariable` |
| `create` | `@PostMapping` + `@ResponseStatus(CREATED)` + `@Valid @RequestBody` |
| `update` | `@PutMapping("/{id}")` + `@Valid @RequestBody` |
| `publish` | `@PatchMapping("/{id}/publish")` (publication et republication) |
| `archive` | `@PatchMapping("/{id}/archive")` |

---

## 8.10 Tests (`requests/learning-paths.http`)

| Test | Attendu |
|---|---|
| Création complète | 201 + id |
| Nom vide, section vide | 400 + `fieldErrors` (`name`, `sections[0].title`, `sections[0].trainingIds`) |
| Même formation dans deux sections | 400 |
| Formation non publiée | 400 |
| Liste | parcours avec statut, compteurs, durée totale, `trainingIds` |
| Détail | sections et formations dans l'ordre |
| Publier, publier à nouveau | 200, 400 |
| Archiver, archiver à nouveau, republier | 200, 400, 200 |
| Publier un parcours dont une formation a été archivée | 400 « … is no longer published » |
| Parcours 999 | 404 |
| Modification (nom, sections réorganisées) | 200 ; le détail montre le nouvel ordre |
| Modification avec une formation en double | 400 |
| Modification d'un parcours inexistant | 404 |
| Archiver puis modifier | le statut repasse à DRAFT |
| Historique | Create, puis Update avec seulement les champs modifiés (`name`, `description`, `structure`) |

Vérification en base : `learning_path_section_training` (formations et positions), `v_learning_path_current_status` (statut actuel), `learning_path_status_history` (chronologie).

---

## 8.11 Questions possibles du jury

**Quelle différence entre une formation et un learning path ?** Une formation est un contenu (modules, leçons) ; un parcours est un enchaînement ordonné de formations existantes, organisé en sections.

**Pourquoi seules les formations publiées peuvent-elles être ajoutées ?** Un parcours est destiné aux apprenants : il ne doit contenir que des formations finalisées. La règle est vérifiée à la création et à chaque publication.

**Que se passe-t-il si une formation du parcours est archivée ?** Le parcours la garde, mais ne peut plus être publié (ou republié) tant qu'elle n'est pas republiée : le message indique quelle formation pose problème.

**Pourquoi `@ElementCollection` pour les formations d'une section ?** La table de liaison ne contient que l'id de la formation et sa position : pas besoin d'une entité ni d'un repository.

**Comment le KPI « Formations Covered » évite-t-il les doublons ?** La vue renvoie les ids des formations de chaque parcours ; le frontend les place dans un ensemble (`Set`), qui ne garde chaque id qu'une fois.

**Pourquoi archiver plutôt que supprimer ?** Un parcours retiré peut être republié ; le supprimer ferait perdre sa structure et son historique.

**Comment modifiez-vous un parcours sans tout casser ?** Le parcours garde son id ; ses sections sont supprimées puis recréées dans le nouvel ordre, dans une seule transaction. L'historique enregistre l'ancienne et la nouvelle structure.
