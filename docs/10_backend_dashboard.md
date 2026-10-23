# 10. Backend – Dashboard (statistiques)

## 10.1 Objectif

Fournir au tableau de bord **tous ses chiffres en un seul appel** : `GET /api/dashboard`.

**Choix :** les comptages sont faits **par la base, avec des vues SQL**, et non dans le navigateur ni en Java.

| Option | Principe | Pourquoi elle n'est pas retenue / retenue |
|---|---|---|
| Calcul dans la page | la page charge toutes les listes et compte | 5 appels, toutes les données téléchargées ; le top formateurs demanderait le détail de chaque formation |
| Calcul en Java | le service charge les listes et compte en boucle | tout est chargé en mémoire |
| **Vues SQL** (retenue) | la base compte, le service lit les résultats | un appel, seulement les chiffres, rapide ; section « États et statistiques » du mémoire ; exigence des vues |

---

## 10.2 Les blocs et leur source

| Bloc | Source |
|---|---|
| 5 cartes KPI + formations par statut | vue **`v_dashboard_kpi`** (une seule ligne) |
| Formations par catégorie | vue **`v_dashboard_training_by_category`** |
| Top 5 des formateurs par charge | vue **`v_dashboard_trainer_workload`** |
| Sessions sans formateur | `v_session_list` (étape 9) |
| Prochaines sessions | `v_session_list` |
| Formations récentes | `v_training_list` (étape 5) |

**Règles de calcul :** les éléments archivés ou annulés ne comptent pas dans les totaux « actifs » ; charge d'un formateur = formations affectées + sessions non annulées ; seuls les formateurs **actifs** sont classés ; « prochaines sessions » = sessions **PLANNED** à partir d'aujourd'hui.

---

## 10.3 Les vues

**Règle importante :** ces vues ne dépendent que des **tables** et des **vues de statut de la V4**, jamais d'autres vues `R__`. Flyway exécute les `R__` par ordre alphabétique : sur une base neuve, `v_dashboard_…` passerait avant `v_session_list`.

### `v_dashboard_kpi` (une ligne)
| Colonne | Calcul |
|---|---|
| `published_trainings`, `draft_trainings`, `archived_trainings` | `COUNT(*)` dans `v_training_current_status` par statut |
| `active_internal_trainers`, `active_external_trainers` | formateurs ACTIVE, par type |
| `total_companies`, `active_companies` | entreprises, et entreprises ACTIVE |
| `active_sessions` | sessions non annulées |
| `sessions_without_trainer` | sessions PLANNED / IN_PROGRESS avec `NOT EXISTS` dans `session_trainer` |
| `active_learning_paths` | parcours non archivés |
| `covered_trainings` | `COUNT(DISTINCT training_id)` dans les parcours non archivés |

`1 AS id` donne un identifiant à l'unique ligne (JPA en a besoin).

### `v_dashboard_training_by_category`
`LEFT JOIN` des catégories vers les formations, `GROUP BY` catégorie, et
`COUNT(...) FILTER (WHERE status_code <> 'ARCHIVED')` : chaque catégorie apparaît, seules les formations non archivées sont comptées.

### `v_dashboard_trainer_workload`
Une sous-requête `w` calcule `training_count` et `session_count` pour chaque formateur actif ; la requête extérieure ajoute `total_count = training_count + session_count` (sans réécrire les sous-requêtes).

---

## 10.4 Les fichiers Java

| Couche | Fichier | Rôle |
|---|---|---|
| Entity (vue) | `DashboardKpiView`, `DashboardCategoryView`, `DashboardTrainerWorkloadView` | une ligne de chaque vue (`@Immutable`) |
| Repository | `repository/dashboard/…` (×3) | lecture des vues |
| Repository (complétés) | `SessionListViewRepository`, `TrainingListViewRepository` | 5 prochaines sessions, 4 sessions sans formateur, 5 formations récentes |
| DTO | `DashboardDto` (records imbriqués `Kpi`, `CategoryCount`, `TrainerWorkload`) | tout le dashboard |
| Service | `DashboardService` | lit les vues et remplit le DTO |
| Controller | `DashboardController` | `GET /api/dashboard` |

### Les méthodes de repository
| Méthode | Lecture du nom |
|---|---|
| `findByTrainingCountGreaterThanOrderByTrainingCountDesc(0L)` | catégories non vides, de la plus fournie à la moins fournie |
| `findTop5ByTotalCountGreaterThanOrderByTotalCountDesc(0L)` | les 5 formateurs les plus chargés |
| `findTop5ByStartDateGreaterThanEqualAndStatusCodeOrderByStartDateAsc(today, "PLANNED")` | les 5 prochaines sessions planifiées |
| `findTop4ByTrainerCountAndStatusCodeInOrderByStartDateAsc(0L, ["PLANNED","IN_PROGRESS"])` | 4 sessions sans formateur |
| `findTop5ByOrderByCreatedAtDesc()` (dans `TrainingListViewRepository`) | les 5 formations les plus récentes |

**Piège rencontré :** cette dernière méthode avait été ajoutée par erreur dans `TrainerListViewRepository` (formateurs) au lieu de `TrainingListViewRepository` (formations). Un repository ne renvoie que **son propre type**.

### `DashboardService`
- `get()` assemble le DTO à partir de **six petites méthodes** (une par bloc).
- Le service **ne calcule rien** : il lit les vues et range les résultats.
- `kpiRepository.findAll().get(0)` : l'unique ligne de la vue des KPI.
- `LocalDate.now()` : la date du jour pour les prochaines sessions.

---

## 10.5 Tests

| Vérification | Attendu |
|---|---|
| `GET /api/dashboard` | `kpi`, `trainingsByCategory`, `topTrainers`, `sessionsWithoutTrainer`, `upcomingSessions`, `recentTrainings` |
| Cohérence | les chiffres correspondent aux pages (catalogue, formateurs, entreprises, sessions, parcours) |
| Archiver une formation, annuler une session | les compteurs changent immédiatement |

---

## 10.6 Questions possibles du jury

**Pourquoi calculer les statistiques en SQL ?** La base est optimisée pour compter et regrouper ; seules les valeurs finales transitent sur le réseau, et le dashboard reste rapide quel que soit le volume.

**Pourquoi une vue d'une seule ligne pour les KPI ?** Tous les compteurs sont obtenus en une requête ; le service n'a qu'une ligne à lire.

**Comment évitez-vous de compter deux fois une formation présente dans plusieurs parcours ?** Avec `COUNT(DISTINCT training_id)`.

**Pourquoi ces vues ne dépendent-elles pas des autres vues de liste ?** Les fichiers `R__` sont exécutés par ordre alphabétique ; une dépendance vers une vue créée plus tard ferait échouer l'installation sur une base neuve.
