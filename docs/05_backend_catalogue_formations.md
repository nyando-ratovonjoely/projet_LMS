# 5. Backend – Catalogue des formations (liste, détail, modification, publication, duplication)

*Suite de l'étape 4 (création d'une formation).*

## 5.1 Objectif

Faire fonctionner tout le **catalogue des formations** avec la base :
- **lister** les formations (cartes, filtres, KPI) ;
- **lire** une formation complète et la **modifier** (même formation, même date de création) ;
- **publier**, **archiver** et **republier** une formation, avec des règles de gestion ;
- **dupliquer** une formation entière (copie en DRAFT, datée du jour) ;
- tracer chaque action dans l'**historique**.

**Endpoints ajoutés :**

| Action | Méthode + adresse | Code |
|---|---|---|
| Catalogue | `GET /api/trainings` | 200 |
| Détail complet | `GET /api/trainings/{id}` | 200 (404 si inexistante) |
| Modification | `PUT /api/trainings/{id}` | 200 |
| Publication / republication | `PATCH /api/trainings/{id}/publish` | 200 (400 si règle non respectée) |
| Archivage | `PATCH /api/trainings/{id}/archive` | 200 (400 si déjà archivée) |
| Duplication | `POST /api/trainings/{id}/duplicate` | 201 (id de la copie) |
| Historique | `GET /api/history/TRAINING/{id}` | 200 |

---

## 5.2 Fichiers ajoutés ou complétés

| Couche | Fichier | Rôle |
|---|---|---|
| Migration | `R__v_training_list.sql` | Vue du catalogue |
| Entity (vue) | `TrainingListView` | Une ligne de la vue |
| Repository | `TrainingListViewRepository` | `findAllByOrderByUpdatedAtDesc()` |
| DTO | `TrainingListDto` | Une carte du catalogue |
| DTO | `TrainingDetailDto` (records imbriqués) | Toute la formation pour le formulaire de modification |
| Service | `TrainingService` (complété) | `getAll`, `getById`, `update`, `publish`, `archive`, `duplicate` |
| Controller | `TrainingController` (complété) | Nouvelles adresses |
| Tests | `requests/trainings.http` (complété) | Catalogue, publication, duplication, détail |

---

## 5.3 La vue `v_training_list`

```sql
CREATE OR REPLACE VIEW v_training_list AS
SELECT t.id, t.title, t.description, t.number_of_days,
       t.category_id, tc.label AS category_label,
       cs.status_id AS training_status_id, cs.status_code, cs.status_label,
       tl.label AS level_label, dm.label AS delivery_mode_label,
       (SELECT string_agg(tr.label, '|' ORDER BY tr.id)
          FROM training_target_role ttr JOIN target_role tr ON tr.id = ttr.target_role_id
         WHERE ttr.training_id = t.id) AS target_roles,
       (SELECT COUNT(*) FROM module m WHERE m.training_id = t.id) AS module_count,
       t.created_at, t.updated_at
FROM training t
JOIN training_category tc ON tc.id = t.category_id
JOIN training_level tl    ON tl.id = t.level_id
JOIN delivery_mode dm     ON dm.id = t.delivery_mode_id
JOIN v_training_current_status cs ON cs.training_id = t.id;
```

| Élément | Explication |
|---|---|
| `JOIN` sur les tables de référence | Récupère les **libellés** (catégorie, statut, niveau, mode) au lieu des ids |
| `status_code` | Le code (`DRAFT`, `PUBLISHED`) sert aux filtres, aux KPI et aux couleurs des badges |
| **`string_agg(tr.label, '\|')`** | Rassemble les rôles cibles d'une formation en **un seul texte** : `F0_Consultant Newbies\|G1_Consultant 2nd yr`. Le frontend le découpe en badges |
| Sous-requête `COUNT(*)` | Nombre de modules de la formation |
| `created_at`, `updated_at` | Date de création affichée sur la carte ; tri du catalogue |

**Pourquoi une vue ?** Une seule requête renvoie tout ce qu'il faut pour afficher les cartes (libellés, rôles, compteurs), au lieu de plusieurs requêtes par formation.

Java : `TrainingListView` (`@Immutable`), `TrainingListViewRepository.findAllByOrderByUpdatedAtDesc()` → **les formations les plus récemment modifiées (ou créées) en premier**.

---

## 5.4 Les DTO

| DTO | Contenu | Utilisé par |
|---|---|---|
| `TrainingListDto` | id, titre, description, jours, catégorie (id + libellé), statut (id + code + libellé), niveau, mode, rôles cibles (texte), nombre de modules, dates | `GET /api/trainings` |
| `TrainingDetailDto` | tous les champs en **ids** + `targetRoleIds` + `competencies` + `modules` → `lessons` → `attachments` + statut + dates | `GET /api/trainings/{id}` |

**`TrainingDetailDto`** a la même forme que `TrainingRequest` (étape 4), avec en plus les ids, le statut et les dates : le frontend peut pré-remplir le formulaire directement. Records imbriqués : `CompetencyDto`, `ModuleDto`, `LessonDto`, `AttachmentDto`. Sa méthode `from()` parcourt l'arbre formation → modules → leçons → pièces jointes.

---

## 5.5 Le service `TrainingService` (nouvelles méthodes)

Dépendances ajoutées : `TrainingListViewRepository`.

### Méthodes publiques

| Méthode | Transaction | Étapes |
|---|---|---|
| `getAll()` | `readOnly` | Lit la vue → `TrainingListDto.from()` pour chaque ligne |
| `getById(id)` | `readOnly` | `findTraining(id)` (404) → `TrainingDetailDto.from(training, statusId)` : le statut actuel vient de `statusHistoryService.getTrainingStatusId` |
| `update(id, request)` | oui | trouver (404) · `checkCompetencies` · **photo avant** · `copyFields` · structure remplacée · `save` · **photo après** · `logUpdate` · **si la formation était ARCHIVED → ligne DRAFT** |
| `publish(id)` | oui | trouver (404) · **règles de publication** · ligne **PUBLISHED** dans `training_status_history` (publication ou republication) |
| `archive(id)` | oui | trouver (404) · refus si déjà archivée · ligne **ARCHIVED** |
| `duplicate(id)` | oui | trouver (404) · nouvelle formation avec tous les champs · copie de la structure · `save` · ligne **DRAFT** · `logCreate` · renvoie l'id |

### Méthodes privées ajoutées

| Méthode | Rôle |
|---|---|
| `findTraining(id)` | `findById(id).orElseThrow(ResourceNotFoundException)` → 404 |
| `countLessons(training)` | Nombre total de leçons (règle de publication + historique) |
| `copyTitle(title)` | `"Titre (Copy)"`, coupé à 200 caractères (limite de la colonne) |
| `copyModule` → `copyLesson` → `copyAttachment` | Copie d'un niveau de structure = une méthode |
| `structureText(training)` | Résumé **complet** de la structure pour l'historique : `Introduction (Overview [THEORY, 30min, Intro.pptx]) \| Advanced (Case study [CASE_STUDY, 60min])` (titres, types, durées, pièces jointes) |

---

## 5.6 La modification (`update`)

```java
copyFields(training, request);
training.getModules().clear();      // orphanRemoval → suppression des anciens modules (et leçons, pièces jointes)
trainingRepository.flush();         // exécute ces suppressions tout de suite en base
addModules(training, request.modules());   // recrée la structure du formulaire
trainingRepository.save(training);
```

| Point | Explication |
|---|---|
| **Même formation** | On charge la formation existante et on modifie ses champs : **même id, même `created_at`**. Seul `updated_at` change (`@UpdateTimestamp`) |
| Structure **remplacée** | Plus simple que de comparer chaque module et leçon : on supprime l'ancienne structure, on recrée celle du formulaire |
| **Pourquoi `flush()`** | Hibernate exécute normalement les ajouts **avant** les suppressions. Sans `flush()`, le nouveau module en position 1 serait ajouté alors que l'ancien existe encore → violation de la contrainte d'unicité `(training_id, position)` |
| Cascade | La suppression d'un module supprime ses leçons et pièces jointes (`cascade` + `orphanRemoval`) |
| Statut | Une formation publiée reste publiée ; une formation **archivée** qui est modifiée **repasse en DRAFT** |
| Historique | Photo avant / après comparées : seuls les champs modifiés sont tracés, y compris **`structure`** (titres, types et durées des leçons, pièces jointes) |

---

## 5.7 Publication, archivage, republication et règles de gestion

**Cycle de vie d'une formation :**
```
            publier               archiver
  DRAFT ─────────────► PUBLISHED ─────────► ARCHIVED
    │                      ▲                    │
    │ archiver             └────── republier ───┘
    └──────────────────────────────────────────► ARCHIVED
  (une formation ARCHIVED modifiée repasse en DRAFT)
```

| Règle | Message d'erreur (400) |
|---|---|
| Publier : la formation ne doit pas être **déjà publiée** (DRAFT ou ARCHIVED → PUBLISHED) | « This training is already published » |
| Publier : la formation doit contenir **au moins une leçon** | « Cannot publish a training without any lesson » |
| Archiver : la formation ne doit pas être **déjà archivée** | « This training is already archived » |
| Archiver : la formation ne doit avoir **aucune session PLANNED ou IN_PROGRESS** | « This training has planned or in-progress sessions: cancel them before archiving it » |
| Archiver : la formation ne doit faire partie d'**aucun learning path PUBLISHED** | « This training is part of the published learning path "…": archive the learning path first » |
| Modifier une formation **publiée** : elle doit garder **au moins une leçon** | « A published training must keep at least one lesson » |
| Modifier une formation archivée | autorisé : elle **repasse en DRAFT** automatiquement |

- Chaque changement de statut **ajoute une ligne** dans `training_status_history` (via `StatusHistoryService`) : rien n'est écrasé, on connaît toute la chronologie.
- Le statut actuel est lu avec `statusHistoryService.getTrainingStatusCode(id)` (dernière ligne de l'historique).
- Un changement de statut **n'apparaît pas** dans l'historique du contenu : chaque historique a son rôle.
- « Archiver » n'est pas supprimer : la formation reste en base avec tout son historique, et peut être republiée.
- Les règles sont dans le **service** : les boutons du frontend ne sont qu'une commodité, la règle est garantie côté serveur.

---

## 5.8 La duplication (`duplicate`)

| Point | Explication |
|---|---|
| Copie complète | Champs généraux, public cible, compétences, **modules → leçons → pièces jointes** (y compris nom, extension, lien, `file_url`, positions) |
| **Nouvel arbre d'objets** | Chaque module, leçon et pièce jointe est un **nouvel objet** relié à son **nouveau parent**. Réutiliser les objets de la source les « déplacerait » au lieu de les copier |
| Statut | Toujours **DRAFT** (première ligne de son historique des statuts) |
| Titre | `"Titre (Copy)"` (200 caractères max) |
| **Date de création = maintenant** | La copie est une nouvelle entité : `@CreationTimestamp` lui donne la date du moment. Elle apparaît **en tête** du catalogue (tri par `updated_at`) |
| Historique | `logCreate` pour la copie |

---

## 5.9 Le controller `TrainingController` (nouvelles méthodes)

| Méthode | Annotations |
|---|---|
| `getAll` | `@GetMapping` |
| `getById` | `@GetMapping("/{id}")` + `@PathVariable` |
| `update` | `@PutMapping("/{id}")` + `@Valid @RequestBody TrainingRequest` |
| `publish` | `@PatchMapping("/{id}/publish")` (publication et republication) |
| `archive` | `@PatchMapping("/{id}/archive")` |
| `duplicate` | `@PostMapping("/{id}/duplicate")` + `@ResponseStatus(CREATED)` |

- `PUT` = remplacer toute la formation (le formulaire complet est envoyé).
- `PATCH` = modifier une partie (ici seulement le statut).
- `POST .../duplicate` = créer une nouvelle ressource à partir d'une existante → **201**.

---

## 5.10 Tests (`requests/trainings.http`)

| Requête | Attendu |
|---|---|
| `GET /api/trainings` | Liste des formations avec libellés et rôles cibles |
| `PATCH /api/trainings/{id}/publish` | 200 ; à nouveau → 400 « already published » |
| `PATCH /api/trainings/{id}/archive` | 200 ; à nouveau → 400 « already archived » ; republication → 200 ; formation avec une session PLANNED → 400 |
| Modification d'une formation archivée | 200, et le statut repasse à DRAFT |
| Publication d'une formation sans leçon | 400 |
| `POST /api/trainings/{id}/duplicate` | 201 + id de la copie (DRAFT, datée du jour) |
| `GET /api/trainings/{id}` | Toute la formation avec sa structure |
| `GET /api/trainings/999` | 404 |
| `GET /api/history/TRAINING/{id}` | Create, Update (champs modifiés, `structure`) — les statuts sont dans `training_status_history` |

---

## 5.11 Questions possibles du jury

**Pourquoi le statut n'est-il pas une colonne de la formation ?** Une colonne ne garde que la valeur actuelle. Avec une table d'historique, chaque changement est une nouvelle ligne : on sait quand la formation a été publiée, retirée, republiée, et par qui. Le statut actuel est la dernière ligne.

**Archiver, est-ce supprimer ?** Non : la formation est retirée du catalogue mais reste en base avec son historique, et peut être republiée à tout moment.

**Comment garantissez-vous que la modification ne crée pas une nouvelle formation ?** Le service charge la formation existante par son id et modifie ses champs ; l'enregistrement est un UPDATE, pas un INSERT. L'id et la date de création ne changent pas.

**Pourquoi remplacer toute la structure lors d'une modification ?** C'est la solution la plus simple et la plus sûre : comparer chaque module et leçon serait long et source d'erreurs. Les modules et leçons n'étant référencés par aucune autre table, les recréer ne pose aucun problème.

**À quoi sert `flush()` ?** À exécuter tout de suite les suppressions en base, avant d'ajouter la nouvelle structure, pour respecter la contrainte d'unicité des positions.

**Quelles règles de gestion pour la publication ?** Seule une formation en brouillon peut être publiée, et elle doit contenir au moins une leçon. Les règles sont vérifiées dans le service, donc impossibles à contourner depuis l'interface.

**Comment la duplication copie-t-elle tout ?** Elle crée un nouvel arbre complet (formation, modules, leçons, pièces jointes) en recopiant chaque valeur ; la cascade enregistre tout en un seul `save`.

**Comment l'historique trace-t-il les changements de structure ?** La photo de la formation contient un résumé texte complet de la structure (`structure` : modules, leçons, types, durées, pièces jointes) ; si un élément change, l'ancien et le nouveau résumé sont enregistrés.

**Pourquoi `string_agg` dans la vue ?** Pour renvoyer les rôles cibles de chaque formation en une seule colonne, sans requête supplémentaire par formation.
