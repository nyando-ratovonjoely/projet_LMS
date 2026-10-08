# 7. Frontend – Historique des statuts (archivage, republication)

*Suite du backend de l'étape 7. Changements côté interface après la refonte des statuts.*

## 7.1 Ce qui ne change pas

Les vues SQL de liste renvoient **les mêmes colonnes qu'avant** (`active`, `statusCode`). Résultat :

| Page | Changement |
|---|---|
| Entreprises (liste, formulaire, Disable / Enable, History) | **aucun** |
| Formateurs (liste, formulaire, Disable / Enable, History) | **aucun** |
| Adresses Disable / Enable | **identiques** (le backend ajoute maintenant une ligne d'historique au lieu de modifier une colonne) |

**Argument pour le jury :** la refonte de la base n'a presque pas touché l'interface, grâce à la séparation en couches et aux vues qui gardent la même forme.

## 7.2 Fichiers modifiés

| Fichier | Changement |
|---|---|
| `services/trainingService.js` | ajout de `archiveTraining(id)` → `PATCH /trainings/{id}/archive` |
| `services/referenceService.js` | `getCompetences()` → **`getCompetencies()`** (`GET /competencies`) |
| `views/formations/FormationListView.vue` | archivées cachées par défaut, filtre, KPI, badge, boutons Archive / Republish |
| `views/formations/FormationDetailView.vue` | badge, boutons Archive / Republish, règle de l'onglet Trainers |
| `views/formations/FormationFormView.vue` | titre et dates en haut, badge à 3 couleurs, avertissement si archivée, `getCompetencies()` |

---

## 7.3 Le catalogue : `FormationListView.vue`

### Le filtre de statut
```javascript
const matchesStatus = selectedStatus.value === 'ALL'
  ? f.statusCode !== 'ARCHIVED'          // par défaut : tout sauf les archivées
  : f.statusCode === selectedStatus.value
```
| Option | Résultat |
|---|---|
| « All (except archived) » (par défaut) | DRAFT et PUBLISHED |
| « Draft Only », « Published Only » | le statut choisi |
| « Archived Only » | uniquement les archivées |

Les options de statut viennent de la base : **ARCHIVED** y apparaît automatiquement.

### KPI
| Valeur | Calcul |
|---|---|
| `totalCount` | formations **non archivées** |
| `publishedCount`, `draftCount` | par statut |

### Boutons d'une carte
| Bouton | Visible si | Action |
|---|---|---|
| **Publish** | DRAFT | `publishTraining` |
| **Republish** | ARCHIVED | `publishTraining` (même adresse que la publication) |
| **Archive** | non archivée | confirmation, puis `archiveTraining` |
| **📋** | toujours | `duplicateTraining` |

Après chaque action, le catalogue est **rechargé** depuis l'API (état réel de la base). Si le backend refuse (règle de gestion), son message s'affiche en haut.

### Badge
Jaune = DRAFT, vert = PUBLISHED, **rouge = ARCHIVED**.

---

## 7.4 La page détail : `FormationDetailView.vue`

| Élément | Changement |
|---|---|
| Badge | 3 couleurs (DRAFT / PUBLISHED / ARCHIVED) |
| En-tête | **Publish** (DRAFT), **Republish** (ARCHIVED), **Archive** (si non archivée, après confirmation) ; puis `loadFormation()` |
| Onglet Trainers | message si `statusCode !== 'PUBLISHED'` : « … only available while this formation is published » (une formation **archivée** ne peut plus recevoir de formateur, comme côté backend) |

## 7.5 Le formulaire : `FormationFormView.vue`

| Élément | Comportement |
|---|---|
| Titre | « Edit Training » / « Create New Training » selon `isEditMode` |
| Sous-titre | en modification : « Created … · Last updated … » (`trainingInfo` + `formatDate`) |
| Badge | statut réel (DRAFT en création), 3 couleurs |
| Avertissement | si ARCHIVED : « Saving your changes will move it back to DRAFT » |
| Enregistrement | inchangé ; c'est le **backend** qui repasse la formation en DRAFT |

---

## 7.6 Syntaxes utilisées

| Syntaxe | Exemple | Signification |
|---|---|---|
| `condition ? a : b` dans un `filter` | filtre de statut | choisit la règle de filtrage selon l'option |
| `confirm('…')` | avant d'archiver | boîte de dialogue OK / Annuler ; renvoie `true` si OK |
| `if (!confirm(...)) return` | `archive()` | arrête la fonction si l'admin annule |
| `:class="{ 'a': cond1, 'b': cond2, 'c': cond3 }"` | badges | applique la classe dont la condition est vraie (3 statuts → 3 couleurs) |
| `v-if="statusCode !== 'ARCHIVED'"` | bouton Archive | affiche le bouton pour tous les statuts sauf un |

---

## 7.7 Parcours de vérification

| Action | Attendu |
|---|---|
| Archiver une formation (catalogue ou détail) | elle disparaît de la vue par défaut ; KPI Total diminue |
| Filtre « Archived Only » | elle réapparaît, badge rouge, bouton Republish |
| Republish | elle repasse en PUBLISHED, visible par défaut |
| Edit d'une formation archivée | badge ARCHIVED + avertissement ; après enregistrement : DRAFT |
| Onglet Trainers d'une formation archivée | message, pas d'affectation possible |
| Entreprises et formateurs | fonctionnement identique à avant la refonte |

---

## 7.8 Questions possibles du jury

**Pourquoi les archivées sont-elles cachées par défaut ?** Le catalogue présente les formations en cours ; les formations retirées restent consultables avec le filtre, sans encombrer la vue.

**Pourquoi demander une confirmation avant d'archiver ?** C'est une action qui retire la formation du catalogue : la confirmation évite un clic accidentel (même si l'action reste réversible avec Republish).

**Pourquoi le même bouton backend pour publier et republier ?** C'est la même transition (vers PUBLISHED) avec les mêmes règles ; seul le libellé change dans l'interface.

**Comment l'interface reste-t-elle cohérente avec les règles ?** Les boutons n'apparaissent que pour les transitions autorisées, mais la règle est toujours vérifiée par le backend, qui renvoie un message clair en cas de refus.
