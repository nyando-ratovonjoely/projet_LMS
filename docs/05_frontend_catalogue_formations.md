# 5. Frontend – Catalogue des formations (liste et modification)

*Suite de l'étape 4 (formulaire de création).*

## 5.1 Objectif

Faire fonctionner toute la page **Course Catalog** avec la base, sans changer le design :
- cartes, **KPI**, **recherche** et **filtres** ;
- **Publish**, **Archive**, **Republish** et **📋 Duplicate** ;
- **Edit Course** : le formulaire est pré-rempli et **modifie** la formation existante ;
- **dates** : date de création sur chaque carte, dates de création et de modification en haut du formulaire.

```
FormationListView.vue / FormationFormView.vue  →  trainingService / referenceService  →  api.js  →  API
```

---

## 5.2 Fichiers

| Fichier | Action | Rôle |
|---|---|---|
| `services/trainingService.js` | complété | `getTrainings`, `getTraining`, `updateTraining`, `publishTraining`, `duplicateTraining` |
| `views/formations/FormationListView.vue` | réécrit | Catalogue branché sur l'API |
| `views/formations/FormationFormView.vue` | complété | Mode modification, statut et dates en haut, retour au catalogue |
| `stores/formations.js` | n'est plus utilisé par ces pages | supprimé à l'étape 11, quand la page du quiz IA a été branchée |

---

## 5.3 Le service `trainingService.js`

| Fonction | Adresse | Renvoie |
|---|---|---|
| `getTrainings()` | `GET /trainings` | la liste du catalogue |
| `getTraining(id)` | `GET /trainings/{id}` | la formation complète (structure incluse) |
| `createTraining(data)` | `POST /trainings` | l'id créé |
| `updateTraining(id, data)` | `PUT /trainings/{id}` | rien |
| `publishTraining(id)` | `PATCH /trainings/{id}/publish` | rien |
| `duplicateTraining(id)` | `POST /trainings/{id}/duplicate` | l'id de la copie |

---

## 5.4 Le catalogue : `FormationListView.vue`

### Données de la page
| Donnée | Contenu |
|---|---|
| `formations` | formations venant de l'API (vue `v_training_list`) |
| `categories`, `statuses` | catégories et statuts venant de la base (filtres) |
| `loading`, `errorMessage` | chargement et erreurs |
| `searchQuery`, `selectedCategory` (id), `selectedStatus` (code) | filtres |

### Au chargement (`onMounted`)
`getTrainings()`, puis `getReferences()` → on garde `trainingCategories` et `trainingStatuses`.

### Valeurs calculées et fonctions
| Élément | Rôle |
|---|---|
| `filteredFormations` | Recherche (titre, description) + catégorie (`categoryId`) + statut (`statusCode`), dans le navigateur |
| `totalCount`, `publishedCount`, `draftCount` | KPI « Total » (sans les archivées), « Published Catalog » et « Drafts in Progress » |
| `targetRoleList(formation)` | Découpe le texte `"A\|B\|C"` de la vue en liste `["A", "B", "C"]` → un badge par rôle |
| `formatDate(date)` | Date lisible (`toLocaleDateString()`) : « Created 01/10/2026 » sur la carte |
| `publish(formation)` | `publishTraining`, puis **recharge** le catalogue ; en cas de refus (règle métier), affiche le message du backend |
| `duplicate(formation)` | `duplicateTraining`, puis **recharge** le catalogue : la copie apparaît en tête |
| `archive(formation)` | demande confirmation (`confirm`), `archiveTraining`, puis recharge le catalogue |

**Filtre de statut :** « All (except archived) » par défaut → les archivées sont **cachées** ; « Archived Only » les affiche. `publish` sert aussi à **republier** (même adresse backend).

### Ce qui a changé par rapport à la maquette
| Maquette | Maintenant |
|---|---|
| `formationsStore.formations` | `formations` (API) |
| `f.category` (texte) | `categoryId` pour filtrer, `categoryLabel` pour afficher |
| `f.status` | `statusCode` |
| `formation.targetPopulation` | `targetRoleList(formation)` |
| Catégories et statuts écrits en dur | générés depuis la base (DRAFT, PUBLISHED, ARCHIVED) |
| KPI calculés dans le template | `publishedCount`, `draftCount` dans le script |

### Les éléments de la carte
| Élément | Origine |
|---|---|
| Badge DRAFT / PUBLISHED / ARCHIVED | `statusCode` (jaune / vert / rouge) |
| « ⏱️ 2 day(s) » | **durée de la formation** (`numberOfDays`, champ « Days » du formulaire) |
| Titre, catégorie | `title`, `categoryLabel` |
| « Created … » | `createdAt` |
| Badges du public cible | `targetRoleList(formation)` |
| **Edit Course** | `/formations/{id}/edit` |
| **Publish** | visible seulement si `statusCode === 'DRAFT'` |
| **Republish** | visible seulement si `statusCode === 'ARCHIVED'` |
| **Archive** | visible si la formation n'est pas archivée |
| **📋** | duplication |

`@click.stop` sur les boutons : empêche le clic d'ouvrir aussi la page détail de la carte.

---

## 5.5 Le formulaire en mode modification : `FormationFormView.vue`

### Création ou modification
`isEditMode = !!route.params.id` : `/formations/5/edit` = modification, `/formations/new` = création. **Une seule page** pour les deux.

### Au chargement
- Toujours : `getReferences()` et `getCompetencies()`.
- **Modification** : `getTraining(id)` → `fillForm(training)`.
- **Création** : fournisseur INTERNAL par défaut.

### `fillForm(training)` : API → formulaire
| Étape | Explication |
|---|---|
| Compétences | recopiées `{ competencyId, competencyLevelId }` |
| Modules → leçons → pièces jointes | reconstruits avec des boucles `for`, en ajoutant les champs d'affichage : `key` (clé unique), `expanded: false` (leçons repliées), `newExternalLink: ''` |
| Rôles cibles | `[...training.targetRoleIds]` : **copie** de la liste |
| Champs vides | `maxParticipants ?? ''`, `description \|\| ''`… pour que les champs du formulaire restent des textes vides et non `null` |
| `trainingInfo` | garde `statusId`, `createdAt`, `updatedAt` pour l'affichage en haut |

### Affichage en haut de page
| Élément | Source |
|---|---|
| Titre « Edit Training » / « Create New Training » | `isEditMode` |
| « Created … · Last updated … » | `trainingInfo` + `formatDate` (`toLocaleString()`, heure locale) |
| Badge de statut (DRAFT / PUBLISHED / ARCHIVED) | `statusCode` (computed) : retrouve le code du statut à partir de `trainingInfo.statusId` ; DRAFT en création |
| Avertissement (formation archivée) | « Saving your changes will move it back to DRAFT » |

### `handleSubmit()`
- **Modification** : `updateTraining(id, buildRequest())` → **même formation** modifiée.
- **Création** : `createTraining(buildRequest())`.
- Succès : **retour au catalogue** (`router.push('/formations')`).
- Échec : message + liste des erreurs, retour en haut de page.
- Bouton : « Update Training » ou « Create Training » selon le mode.

`buildRequest()` est **le même** pour la création et la modification (étape 4) : le backend reçoit toujours un `TrainingRequest`.

---

## 5.6 Parcours complets

**Modifier une formation**
1. **Edit Course** → `/formations/5/edit`.
2. `getTraining(5)` → `fillForm` : tous les champs, rôles, compétences, modules, leçons et pièces jointes sont pré-remplis ; en haut, le statut et les dates.
3. L'admin modifie le titre et une durée de leçon → **Update Training**.
4. `PUT /api/trainings/5` → le backend modifie la formation 5 (même id, même date de création) et trace les changements (`title`, `structure`).
5. Retour au catalogue : la carte affiche le nouveau titre ; aucune nouvelle carte.

**Dupliquer puis publier**
1. **📋** → `POST /api/trainings/5/duplicate` → le catalogue est rechargé : « … (Copy) » apparaît en tête, en DRAFT, « Created » = aujourd'hui.
2. **Publish** sur la copie → `PATCH .../publish` → badge PUBLISHED, KPI mis à jour.
3. **Publish** sur une formation sans leçon → message rouge renvoyé par le backend.

---

## 5.7 Syntaxes nouvelles dans ce module

| Syntaxe | Exemple | Signification |
|---|---|---|
| `.split('\|')` | `targetRoles.split('\|')` | découpe un texte à chaque `\|` → liste |
| `[...liste]` | `[...training.targetRoleIds]` | crée une **copie** de la liste (les `...` « étalent » les éléments) |
| `valeur ?? ''` | `maxParticipants ?? ''` | si la valeur est `null`/`undefined`, prends `''` |
| `toLocaleDateString()` | sur la carte | date seule, au format local (01/10/2026) |
| `toLocaleString()` | en haut du formulaire | date et heure, au format local |
| `router.push(...)` | après l'enregistrement | change de page par le code |
| `:class="{ 'classe': condition }"` | badge de statut | ajoute la classe seulement si la condition est vraie |
| `@click.stop` | boutons de la carte | arrête le clic au bouton (ne déclenche pas le clic de la carte) |

---


---

## Pagination (dans le navigateur)

La liste affichée est **paginée** : 9 cartes (grille 3 × 3) par page, avec le composant commun `components/Pagination.vue` (« Showing 11–20 of 43 », *Previous* / *Next*, numéros de page).

| Élément | Comportement |
|---|---|
| `PAGE_SIZE`, `currentPage` | taille de la page et page courante |
| `pagedFormations` | `filteredFormations.slice(...)` : la page courante de la **liste filtrée** ; utilisée par le `v-for` |
| Recherche ou filtre modifié (et *Reset*) | retour à la **page 1** (`watch` sur les filtres) |
| La liste rétrécit (désactivation, archivage…) | dernière page existante (`watch` sur la longueur de la liste filtrée) |
| KPI, compteurs, messages « aucun résultat » | calculés sur **toute la liste filtrée**, pas sur la page |

**Pourquoi dans le frontend ?** Les volumes de l'entreprise restent faibles : la liste complète est chargée une fois, et la recherche, les filtres, les indicateurs et l'export restent instantanés. Avec de très gros volumes, l'évolution serait une pagination côté serveur (Spring Data `Pageable`, filtres en paramètres).

## 5.8 Questions possibles du jury

**D'où viennent les filtres et les KPI ?** Les options des filtres viennent de la base (`/api/references`) ; les KPI sont calculés à partir des formations renvoyées par l'API.

**Comment le formulaire sait-il qu'il est en modification ?** Par l'id dans l'adresse (`route.params.id`) : il charge alors la formation et appelle `updateTraining` au lieu de `createTraining`.

**Pourquoi recharger le catalogue après Publish ou Duplicate ?** Pour afficher l'état réel de la base (nouveau statut, nouvelle copie, KPI à jour) plutôt qu'une modification faite seulement dans le navigateur.

**Comment les règles de publication sont-elles affichées ?** Le backend refuse la publication avec un message (400) ; la page l'affiche tel quel grâce à `getErrorMessage`.

**Que signifie « 2 day(s) » sur une carte ?** La durée de la formation, saisie dans le champ « Days » ; la date de création est affichée séparément.

**Pourquoi les leçons sont-elles repliées en modification ?** Pour garder la page lisible quand une formation contient beaucoup de leçons ; un clic les déplie.
