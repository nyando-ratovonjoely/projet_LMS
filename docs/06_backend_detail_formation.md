# 6. Backend – Page détail d'une formation

*Suite de l'étape 5 (catalogue des formations, backend).*

## 6.1 Objectif

Fournir au frontend tout ce qu'il faut pour afficher une formation complète, et ajouter l'**affectation des formateurs** à une formation (avec règles de gestion et historique).

| Onglet de la page | Côté backend |
|---|---|
| Overview, Modules | `GET /api/trainings/{id}` (existant) |
| Publish | `PATCH /api/trainings/{id}/publish` (existant) |
| Trainers | **nouveau** : affectation et retrait des formateurs |
| Sessions | pas encore développé |
| Quiz (génération IA) | branché à l'**étape 11** (`/api/trainings/{id}/quiz`) |
| PDF des leçons | `fileUrl` renvoyé dans le détail ; ouverture par `/api/files/…` (**étape 12**) |

## 6.2 Ce qui est réutilisé

| Besoin de la page | Adresse existante |
|---|---|
| Toute la formation | `GET /api/trainings/{id}` (`TrainingDetailDto`, étape 5) |
| Publier | `PATCH /api/trainings/{id}/publish` (étape 5) |
| Libellés (mode, niveau, rôles…) | `GET /api/references` |
| Noms des compétences | `GET /api/competencies` |
| Liste des formateurs | `GET /api/trainers` |
| Historique | `GET /api/history/TRAINING/{id}` |

**Seul ajout backend : l'affectation des formateurs à une formation.**

## 6.3 Les formateurs affectés : `@ElementCollection`

Dans `Training` :
```java
@ElementCollection
@CollectionTable(name = "training_trainer", joinColumns = @JoinColumn(name = "training_id"))
@Column(name = "trainer_id")
private Set<Long> trainerIds = new LinkedHashSet<>();
```
- La table `training_trainer` ne contient que des paires (formation, formateur) → **pas d'entité ni de repository** : JPA lit et écrit la table à partir de l'ensemble Java.
- **`Set`** : un formateur ne peut apparaître qu'une fois.
- `TrainingDetailDto` renvoie maintenant aussi **`trainerIds`**.

## 6.4 Le service : `assignTrainer` et `unassignTrainer`

| Méthode | Étapes |
|---|---|
| `assignTrainer(id, trainerId)` | trouver la formation (404) · **règles** · photo avant · `trainerIds.add` · `save` · photo après · `logUpdate` |
| `unassignTrainer(id, trainerId)` | trouver la formation (404) · vérifier que le formateur est affecté · photo avant · `trainerIds.remove` · `save` · photo après · `logUpdate` |

**Une liste de référence, pas une obligation** : les formateurs affectés à une formation sont ceux qu'on lui associe
habituellement (le formulaire de session les **propose** en premier, mais permet d'en choisir d'autres). Retirer un formateur
d'une formation **ne touche pas à ses sessions** : il garde celles qu'il anime déjà. Seule la **désactivation** d'un formateur
le retire aussi de ses sessions planifiées (étape 3).

### Règles de gestion

| Règle | Message (400) |
|---|---|
| Affectation seulement sur une formation **publiée** | « Trainers can only be assigned to a published training » |
| Le formateur doit **exister** | 404 « Trainer not found (id n) » |
| Le formateur doit être **actif** | « This trainer is inactive and cannot be assigned » |
| Pas deux fois le **même** formateur | « This trainer is already assigned to this training » |
| Retrait d'un formateur **non affecté** | « This trainer is not assigned to this training » |

Précisions :
- Un formateur **désactivé après coup reste affecté** aux formations où il l'était déjà ; il ne peut simplement plus être affecté à de **nouvelles** formations (même logique que les entreprises désactivées).
- La **duplication** ne copie pas les formateurs : la copie est en DRAFT et l'affectation n'est possible qu'une fois publiée.
- Le statut actuel de la formation est lu avec `statusHistoryService.getTrainingStatusCode(id)` (dernière ligne de `training_status_history`) : l'affectation n'est possible que s'il vaut **PUBLISHED** (ni DRAFT, ni ARCHIVED).
- Le statut actif du formateur est lu avec `statusHistoryService.isTrainerActive(trainerId)`.

### Historique
La photo de la formation (`snapshot`) contient maintenant **`trainerIds`** (ids triés, ex : `"3,5"`). Chaque affectation ou retrait produit une action **Update** : `trainerIds` `"3"` → `"3,5"`.

## 6.5 Le controller

| Adresse | Méthode | Action |
|---|---|---|
| `POST /api/trainings/{id}/trainers/{trainerId}` | `assignTrainer` | affecter |
| `DELETE /api/trainings/{id}/trainers/{trainerId}` | `unassignTrainer` | retirer |

**Pourquoi ces adresses ?** `/trainings/5/trainers/3` se lit « le formateur 3 **de** la formation 5 » : `POST` crée le lien, `DELETE` le supprime. Annotations : `@PostMapping`, `@DeleteMapping`, deux `@PathVariable`.

**Tests (`trainings.http`) :** affectation (200), même formateur à nouveau (400), vérification de `trainerIds` dans le détail, retrait (200), affectation sur une formation DRAFT (400).

---

## 6.6 Questions possibles du jury

**Comment l'affectation est-elle enregistrée ?** Dans la table `training_trainer`, via un `@ElementCollection` de l'entité `Training` : ajouter un id à l'ensemble Java ajoute une ligne en base, le retirer la supprime.

**Pourquoi n'affecter des formateurs qu'aux formations publiées ?** C'est une règle de gestion : on ne mobilise des formateurs que sur une formation finalisée. Elle est vérifiée dans le service, donc impossible à contourner depuis l'interface.

**Que se passe-t-il si un formateur affecté est désactivé ?** Il reste affecté aux formations existantes, mais ne peut plus être affecté à de nouvelles.

**Comment l'affectation est-elle tracée ?** La photo de la formation contient `trainerIds` ; chaque affectation ou retrait produit une action Update avec l'ancienne et la nouvelle liste.

**Pourquoi des adresses `/trainings/{id}/trainers/{trainerId}` ?** Elles expriment le lien entre les deux ressources : `POST` crée le lien, `DELETE` le supprime.
