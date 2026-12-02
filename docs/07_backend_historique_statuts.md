# 7. Backend – Historique des statuts (refonte de conception, migration V4)

*Refonte appliquée aux entreprises, formateurs et formations ; tables déjà prêtes pour les sessions, quiz et learning paths, utilisées ensuite aux étapes 8 (learning paths), 9 (sessions) et 11 (quiz : GENERATED → VALIDATED).*

## 7.1 Le problème de départ

Le statut était une **colonne** de l'élément :

| Table | Ancienne colonne |
|---|---|
| `company`, `trainer` | `is_active` (vrai / faux) |
| `training` | `training_status_id` |
| `training_session` | `session_status_id` |
| `quiz` | `quiz_status_id` |
| `learning_path` | *(aucun statut)* |

**Défaut :** une colonne ne garde que la **valeur actuelle**. Chaque changement écrase l'ancienne valeur : impossible de savoir **quand** une formation a été publiée, ni combien de fois elle a été retirée puis republiée.

## 7.2 Le principe retenu : l'historisation des états

- On **retire** la colonne de statut de l'élément.
- Chaque élément a une **table d'historique des statuts**.
- **Changer un statut = ajouter une ligne.** On n'écrase jamais rien.
- **Statut actuel = la dernière ligne** de l'historique.

**Exemple (formation 5) :**

| training_id | statut | changed_at |
|---|---|---|
| 5 | DRAFT | 01/10 09:00 |
| 5 | PUBLISHED | 02/10 14:00 |
| 5 | ARCHIVED | 10/10 11:00 |
| 5 | PUBLISHED | 15/10 08:30 ← statut actuel |

---

## 7.3 Les tables

### Tables de statuts (listes de valeurs)

| Table | Valeurs | Utilisée par |
|---|---|---|
| `activation_status` (**nouvelle**) | ACTIVE, INACTIVE | entreprise **et** formateur |
| `training_status` | DRAFT, PUBLISHED, **ARCHIVED** (ajouté) | formation |
| `learning_path_status` (**nouvelle**) | DRAFT, PUBLISHED, ARCHIVED | learning path |
| `session_status` | PLANNED, IN_PROGRESS, COMPLETED, CANCELLED | session |
| `quiz_status` | NOT_GENERATED, GENERATED, **VALIDATED** (ajouté) | quiz |

**Pourquoi une seule table pour entreprise et formateur ?** Leurs valeurs sont identiques ; deux tables identiques seraient une redondance.

### Tables d'historique (une par élément, même structure)

| Table | Élément | Statut |
|---|---|---|
| `company_status_history` | `company_id` | `activation_status_id` |
| `trainer_status_history` | `trainer_id` | `activation_status_id` |
| `training_status_history` | `training_id` | `training_status_id` |
| `learning_path_status_history` | `learning_path_id` | `learning_path_status_id` |
| `training_session_status_history` | `training_session_id` | `session_status_id` |
| `quiz_status_history` | `quiz_id` | `quiz_status_id` |

| Colonne commune | Rôle |
|---|---|
| `id` | identifiant de la ligne |
| `<élément>_id` | élément concerné (clé étrangère, `ON DELETE CASCADE`) |
| `<statut>_id` | nouveau statut (clé étrangère, `ON DELETE RESTRICT`) |
| `admin_id` | admin à l'origine du changement (`ON DELETE SET NULL`, rempli depuis l'étape 13) |
| `changed_at` | date et heure du changement (`TIMESTAMPTZ`) |
| `comment` | facultatif (ex : motif d'annulation d'une session) |

Index `(élément, changed_at)` sur chaque table : retrouver vite la dernière ligne.

### Relations
```
activation_status ──┬──< company_status_history >── company
                    └──< trainer_status_history >── trainer
training_status ─────< training_status_history >──── training
learning_path_status < learning_path_status_history > learning_path
session_status ──────< training_session_status_history > training_session
quiz_status ─────────< quiz_status_history >──────── quiz
admin ──< admin_id (dans chaque table d'historique)
```

---

## 7.4 Les cycles de vie (diagrammes d'états) et règles

**Formation (et learning path)**
```
            publier               archiver
  DRAFT ─────────────► PUBLISHED ─────────► ARCHIVED
    │                      ▲                    │
    │ archiver             └────── republier ───┘
    └──────────────────────────────────────────► ARCHIVED
  (une formation ARCHIVED modifiée repasse en DRAFT)
```

**Entreprise et formateur** : `ACTIVE ◄────► INACTIVE` (à tout moment).

**Session** : `PLANNED → IN_PROGRESS → COMPLETED`, et `PLANNED / IN_PROGRESS → CANCELLED`.

**Quiz** : `NOT_GENERATED → GENERATED → VALIDATED`.

| Règle | Où |
|---|---|
| Création d'une entreprise / d'un formateur → première ligne **ACTIVE** | `CompanyService`, `TrainerService` |
| Création ou duplication d'une formation → première ligne **DRAFT** | `TrainingService` |
| Publier : pas déjà publiée + au moins une leçon (DRAFT ou ARCHIVED → PUBLISHED) | `TrainingService.publish` |
| Archiver : pas déjà archivée | `TrainingService.archive` |
| Modifier une formation archivée → ligne **DRAFT** | `TrainingService.update` |
| Changer vers le statut actuel → refusé (400), pas de ligne inutile | tous |
| Rattacher un formateur à une entreprise → entreprise **ACTIVE** | `TrainerService.checkCompany` |
| Affecter un formateur à une formation → formation **PUBLISHED** et formateur **ACTIVE** | `TrainingService.assignTrainer` |

« Archiver » n'est **pas** supprimer : l'élément reste en base avec son historique et peut être republié.

---

## 7.5 Les vues

### Vues de statut actuel (6)
```sql
CREATE VIEW v_training_current_status AS
SELECT DISTINCT ON (h.training_id)
       h.training_id, s.id AS status_id, s.code AS status_code, s.label AS status_label, h.changed_at
FROM training_status_history h
JOIN training_status s ON s.id = h.training_status_id
ORDER BY h.training_id, h.changed_at DESC, h.id DESC;
```
| Élément | Explication |
|---|---|
| `JOIN training_status` | récupère le code et le libellé du statut |
| `ORDER BY ... changed_at DESC` | pour chaque formation, de la ligne la plus récente à la plus ancienne |
| `DISTINCT ON (h.training_id)` | garde **une seule ligne par formation** : la première, donc la plus récente |
| `h.id DESC` | à heure égale, la ligne ajoutée en dernier l'emporte |

Même principe pour `v_company_current_status`, `v_trainer_current_status`, `v_learning_path_current_status`, `v_session_current_status`, `v_quiz_current_status`.

### Vues de liste (mises à jour)
```sql
FROM company c
JOIN country co                  ON co.id = c.country_id
JOIN v_company_current_status cs ON cs.company_id = c.id
-- colonne : (cs.status_code = 'ACTIVE') AS is_active
```
Les vues `v_company_list`, `v_trainer_list` et `v_training_list` renvoient **les mêmes colonnes qu'avant** (`is_active`, `status_code`…) : entités de vue, DTO de liste et frontend n'ont pas changé.

`v_reference_data` contient deux listes de plus : `activationStatuses`, `learningPathStatuses` (14 tables de référence).

**À ce stade : 12 vues**, dont 6 indispensables au calcul du statut actuel (17 à la fin du projet, avec les learning paths, les sessions et le dashboard).

---

## 7.6 Deux historiques, deux rôles

| | Historique du **contenu** | Historique des **statuts** |
|---|---|---|
| Tables | `admin_action_history` + `admin_action_field_change` | une table `*_status_history` par élément |
| Trace | quel champ a changé (ancienne / nouvelle valeur) | par quels statuts l'élément est passé |
| Exemple | « l'email de l'entreprise 3 a changé le 02/10 » | « la formation 5 a été publiée le 02/10 » |

**Règle :** un changement de statut va **uniquement** dans l'historique des statuts. Les photos du contenu ne contiennent plus `active` ni `statusId` : aucune information enregistrée deux fois.

---

## 7.7 La migration `V4__status_history.sql`

| Partie | Contenu |
|---|---|
| 1. Tables de statuts | `activation_status`, `learning_path_status`, ARCHIVED (formation), VALIDATED (quiz) |
| 2. Tables d'historique | les 6 tables + leurs index |
| 3. **Reprise des données** | chaque élément existant reçoit son historique de départ à partir de l'ancienne colonne (ex : ACTIVE à la création, puis INACTIVE à la dernière modification si désactivée ; DRAFT à la création, puis PUBLISHED si publiée) : **rien n'est perdu** |
| 4. Suppression de 3 vues | `v_company_list`, `v_trainer_list`, `v_training_list` utilisent les colonnes supprimées ; elles sont recréées juste après par leurs fichiers `R__` |
| 5. Suppression des colonnes | `is_active`, `training_status_id`, `session_status_id`, `quiz_status_id` |
| 6. Vues de statut actuel | les 6 vues `v_*_current_status` |
| 7. Corrections | suppression de `PUBLISH` dans `action_type` (seulement s'il n'a jamais servi) ; renommage `competence` → `competency` (table, séquence, contraintes) |

**Pourquoi les vues de statut sont-elles dans `V4` et pas dans des `R__` ?** Les vues de liste en dépendent, et Flyway exécute les `R__` par **ordre alphabétique** : `v_company_list` passerait avant `v_company_current_status`.

**Sécurité :** PostgreSQL applique toute la migration dans une transaction (tout ou rien).

### Procédure suivie
1. Branche Git dédiée (`refactor/status-history`) et commit de l'état stable.
2. Sauvegarde : `pg_dump -U postgres -f backup_avant_v4.sql lms_db`.
3. **Test de la V4 et des vues sur une copie** (`lms_db_test`, restaurée depuis la sauvegarde) avec `psql -v ON_ERROR_STOP=1 -1 -f ...`.
4. Modifications Java **avant** le premier lancement (sinon Hibernate refuse de démarrer : les entités ne correspondraient plus aux tables).
5. Premier lancement : Flyway applique V4 + vues ; Hibernate valide les entités.
6. Vérifications SQL, tests `.http`, parcours de non-régression, fusion de la branche.

---

## 7.8 Le code Java

### Nouveaux fichiers
| Fichier | Rôle |
|---|---|
| `entity/status/CompanyStatusHistory`, `TrainerStatusHistory`, `TrainingStatusHistory` | une ligne d'historique ; **pas de setter** (une ligne ne se modifie jamais) ; `@CreationTimestamp` sur `changedAt` |
| `repository/status/...StatusHistoryRepository` (×3) | `findFirstBy<Élément>IdOrderByChangedAtDescIdDesc` = la dernière ligne |
| `service/StatusHistoryService` | **un seul endroit** pour lire et changer un statut |

### `StatusHistoryService`
| Méthode | Rôle |
|---|---|
| `changeCompanyStatus(id, code)` / `isCompanyActive(id)` | entreprise |
| `changeTrainerStatus(id, code)` / `isTrainerActive(id)` | formateur |
| `changeTrainingStatus(id, code)` / `getTrainingStatusId(id)` / `getTrainingStatusCode(id)` | formation |
| `currentAdminId()` (privée) | admin connecté, via `CurrentAdminService` (étape 13) |

**Historique complet (étape 16) :** `getCompanyStatusHistory`, `getTrainerStatusHistory`, `getTrainingStatusHistory`, `getLearningPathStatusHistory`, `getSessionStatusHistory` renvoient toutes les lignes d'un élément, dans l'ordre chronologique. Elles sont utilisées par `HistoryTimelineService` (`GET /api/history/{entity}/{id}/timeline`) : **les tables de statuts ne sont lues que par `StatusHistoryService`**.

- `change...` **ajoute** une ligne ; `is...` / `get...` lisent la **dernière** ligne.
- Les ids des statuts sont lus à partir de leur code (`getId`), et inversement (`getCode`) : rien en dur.
- `IllegalStateException` si un élément n'a aucune ligne : c'est une erreur de programmation (la V4 et la création garantissent toujours une première ligne).

### Changements dans l'existant
| Fichier | Changement |
|---|---|
| `Company`, `Trainer`, `Training` | champs `active` / `trainingStatusId` **supprimés** |
| `CompanyDetailDto`, `TrainerDetailDto`, `TrainingDetailDto` | `from(entité, statut)` : le statut est passé en paramètre |
| `CompanyService`, `TrainerService` | création → ACTIVE ; `setActive` → nouvelle ligne (refus si statut identique) ; `active` retiré des photos |
| `TrainingService` | création / duplication → DRAFT ; `publish` (publication et republication) ; **`archive`** ; `update` : ARCHIVED → DRAFT ; `assignTrainer` lit les statuts dans l'historique ; `statusId` retiré des photos ; **`structureText` complet** (types de leçons et pièces jointes) |
| `TrainingController` | nouvelle adresse `PATCH /api/trainings/{id}/archive` |
| `ReferenceDataService` | nouvelle méthode `getCode(refType, id)` (+ `findByRefTypeAndRefId` dans le repository de la vue) |
| `Competence` → `Competency` | entité, repository, DTO, `getCompetencies()`, adresse `GET /api/competencies` |

---

## 7.9 Problèmes rencontrés pendant la refonte

| Problème | Cause | Solution |
|---|---|---|
| `syntax error at or near "ÿ_"` à la restauration | `pg_dump ... > fichier` dans PowerShell écrit en UTF-16 | `pg_dump -f fichier.sql` |
| `checksum mismatch` sur la V4 (« Applied to database : 0 ») | backend allumé au moment de la création du fichier V4 **vide** : Flyway l'a enregistré comme appliqué | suppression de la fausse ligne dans `flyway_schema_history` (et **pas** `flyway repair`, qui aurait sauté la migration) ; backend arrêté pendant l'écriture des migrations |

---

## 7.10 Tests

| Test | Attendu |
|---|---|
| Désactiver / réactiver une entreprise ou un formateur | une ligne par changement ; deux fois le même → 400 |
| Créer une entreprise / un formateur | première ligne ACTIVE |
| Archiver, archiver à nouveau, republier, publier à nouveau | 200, 400, 200, 400 |
| Affecter un formateur à une formation archivée | 400 |
| Modifier une formation archivée | 200 + ligne DRAFT |
| Vérification SQL : éléments sans statut (`LEFT JOIN ... WHERE ... IS NULL`) | 0 ligne |
| Historique du contenu | plus de `active` / `statusId` ; `structure` complète |

---

## 7.11 Questions possibles du jury

**Pourquoi ne pas garder une colonne de statut ?** Elle ne garde que la valeur actuelle. L'historisation conserve toute la chronologie (quand, par qui) et répond à l'exigence de traçabilité.

**Comment obtenez-vous le statut actuel ?** C'est la dernière ligne de l'historique : en SQL, par une vue (`DISTINCT ON` + tri par date décroissante) ; en Java, par `findFirst...OrderByChangedAtDesc`.

**N'est-ce pas plus lent ?** Chaque table d'historique a un index (élément, date) ; retrouver la dernière ligne d'un élément est immédiat.

**Pourquoi deux historiques ?** Ils répondent à deux questions différentes : « qu'est-ce qui a changé dans le contenu ? » et « par quels états l'élément est-il passé ? ». Les séparer évite les doublons et simplifie les requêtes.

**Comment n'avez-vous perdu aucune donnée ?** La V4 reprend les anciennes valeurs dans les tables d'historique **avant** de supprimer les colonnes, le tout dans une seule transaction ; la migration a d'abord été testée sur une copie de la base.

**Pourquoi archiver plutôt que supprimer ?** Une formation peut être retirée puis republiée ; la supprimer ferait perdre son contenu, ses affectations et son historique.
