# 8. Frontend – Module Learning Paths (parcours de formation)

*Suite du backend de l'étape 8.*

## 8.1 Objectif

- **Créer** un parcours : nom, description, sections ordonnées, formations publiées glissées dans les sections.
- **Lister** les parcours en accordéon : statut, compteurs, durée totale ; le contenu (sections → formations) s'affiche en dépliant une carte.
- **Modifier** un parcours avec le même formulaire (pré-rempli).
- **Publier / republier** et **archiver** un parcours.

```
Page (.vue)  →  learningPathService / trainingService / referenceService  →  api.js  →  API
```

---

## 8.2 Fichiers

| Fichier | Action | Rôle |
|---|---|---|
| `services/learningPathService.js` | créé | `createLearningPath`, `updateLearningPath`, `getLearningPaths`, `getLearningPath`, `publishLearningPath`, `archiveLearningPath` |
| `router/index.js` | complété | route `/learning-paths/:id/edit` (même composant que `/learning-paths/new`) |
| `views/learning-paths/LearningPathCreateView.vue` | réécrit | formulaire de **création et de modification** branché sur l'API |
| `views/learning-paths/LearningPathListView.vue` | réécrit | liste en accordéon branchée sur l'API |
| `stores/learningPaths.js` | supprimé | Pinia n'est plus utilisé par ces pages |

**Réutilisés :** `getTrainings()` (catalogue, pour les formations publiées et leurs titres), `getReferences()` (statuts des parcours), `getErrorMessage`, `getFieldErrors`.

---

## 8.3 Le service `learningPathService.js`

| Fonction | Adresse | Renvoie |
|---|---|---|
| `getLearningPaths()` | `GET /learning-paths` | la liste |
| `getLearningPath(id)` | `GET /learning-paths/{id}` | le détail (sections et ids des formations) |
| `createLearningPath(data)` | `POST /learning-paths` | l'id créé |
| `updateLearningPath(id, data)` | `PUT /learning-paths/{id}` | rien |
| `publishLearningPath(id)` | `PATCH /learning-paths/{id}/publish` | rien |
| `archiveLearningPath(id)` | `PATCH /learning-paths/{id}/archive` | rien |

---

## 8.4 Le formulaire : `LearningPathCreateView.vue`

### Données de la page
| Donnée | Contenu |
|---|---|
| `formations` | catalogue (`getTrainings()`) |
| `form` | `{ name, description, sections: [{ key, title, trainingIds }] }` |
| `searchQuery` | recherche dans le catalogue de droite |
| `draggedItem` | élément en cours de glisser-déposer : `{ fromSectionIndex, trainingId }` |
| `reorderSectionFromIndex` | section en cours de déplacement |
| `errorMessage`, `fieldErrors`, `successMessage`, `saving` | messages et état |
| `nextKey` | clé unique de chaque section (remplace `Date.now()`) |

### Valeurs calculées
| Valeur | Rôle |
|---|---|
| `publishedFormations` | formations du catalogue avec `statusCode === 'PUBLISHED'` |
| `usedTrainingIds` | toutes les formations déjà placées, toutes sections confondues |
| `availableFormations` | publiées, **pas encore utilisées**, filtrées par la recherche (catalogue de droite) |
| `totalFormationsInPath` | nombre de formations du parcours |
| `canSubmit` | nom rempli, au moins une section, chaque section avec un titre et une formation → sinon bouton désactivé |

### Fonctions
| Fonction | Rôle |
|---|---|
| `addSection()` / `removeSection(si)` | ajoute « Section N » / supprime une section |
| `handleSectionDragStart(si)` / `handleSectionDrop(toIdx)` | réordonne les sections (glisser les en-têtes) |
| `handleCatalogDragStart(id)` | début du glissé depuis le catalogue |
| `handleItemDragStart(si, id)` | début du glissé d'une formation déjà placée |
| `handleDropIntoSection(si, position)` | retire la formation de sa section d'origine (si besoin) et l'insère à la bonne position |
| `addFormationByClick(id)` | clic dans le catalogue → ajout à la **dernière** section |
| `removeFormationFromSection(si, id)` | retire une formation d'une section |
| `buildRequest()` | `{ name, description, sections: [{ title, trainingIds }] }` = format de `LearningPathRequest` |
| `fillForm(path)` | modification : détail de l'API → formulaire (chaque section reçoit une `key` et une **copie** de ses `trainingIds`) ; garde le statut et les dates dans `pathInfo` |
| `handleSubmit()` | création : `createLearningPath` → message vert « created as DRAFT (id X) » et formulaire vidé ; modification : `updateLearningPath` → retour à la liste ; sinon liste des erreurs |

### Le mode modification
| Élément | Comportement |
|---|---|
| `isEditMode` | `!!route.params.id` : `/learning-paths/5/edit` = modification |
| Titre | « Edit Learning Path » / « Create Learning Path » |
| Sous-titre | statut · « Created … · Last updated … » (`pathInfo`, `formatDate`) |
| Avertissement | si ARCHIVED : « Saving your changes will move it back to DRAFT » |
| Formation plus publiée | affichée dans sa section avec son statut en rouge : « ARCHIVED (remove it to save) » (le backend refuserait l'enregistrement) |
| Bouton | « Update Learning Path » / « Create Learning Path » |

**Piège rencontré :** la route `/learning-paths/:id/edit` avait été écrite avec `component: LearningPathCreateView`, un nom jamais importé → `ReferenceError` et page blanche. Toutes les routes du projet utilisent `() => import('...')`, qui charge la page seulement à l'ouverture et n'a pas besoin de nom.

**Le frontend applique les mêmes règles que le backend** (formations publiées, pas de doublon, sections complètes) pour guider l'admin ; le backend les garantit.

---

## 8.5 La liste : `LearningPathListView.vue`

### Données de la page
| Donnée | Contenu |
|---|---|
| `paths` | parcours (vue `v_learning_path_list`) |
| `trainings` | catalogue, pour afficher titre, catégorie, durée et statut des formations |
| `statuses` | statuts des parcours (`references.learningPathStatuses`), pour le filtre |
| `details` | détails déjà chargés : `{ idDuParcours: détail }` |
| `openIds` | parcours dépliés |
| `searchQuery`, `selectedStatus` | filtres |
| `loading`, `errorMessage` | état et erreurs |

### Filtres et KPI
| Élément | Calcul |
|---|---|
| `filteredPaths` | recherche par nom + statut ; « All (except archived) » par défaut → archivés **cachés** |
| `activePaths` | parcours non archivés → KPI « Total Learning Paths » |
| `coveredFormationsCount` | ids de `trainingIds` (`"1,4"` → `split(',')`) placés dans un **`Set`** → nombre de formations **différentes** |

### L'accordéon (chargement à la demande)
| Fonction | Rôle |
|---|---|
| `toggleOpen(id)` | ouvre / ferme ; à la **première** ouverture, charge le détail (`getLearningPath`) et le garde dans `details` |
| `trainingById(id)` | retrouve une formation dans le catalogue ; si elle n'est plus publiée, son statut s'affiche en rouge |

**Pourquoi à la demande ?** On ne charge le détail que des parcours réellement ouverts : moins d'appels au serveur.

### Les actions
| Bouton | Visible si | Action |
|---|---|---|
| **Edit** | toujours | ouvre `/learning-paths/{id}/edit` |
| **Publish** | DRAFT | `publishLearningPath` |
| **Republish** | ARCHIVED | `publishLearningPath` (même adresse) |
| **Archive this path** | non archivé | confirmation, puis `archiveLearningPath` |

`reload(id)` : recharge la liste, **oublie** le détail du parcours modifié (`delete details.value[id]`) et le recharge s'il est ouvert. En cas de refus (ex : une formation n'est plus publiée), le message du backend s'affiche en haut.

« Delete this path » de la maquette est remplacé par **Archive** : un parcours n'est jamais supprimé, il est retiré et peut être republié.

### Une carte
| Élément | Origine |
|---|---|
| Badge DRAFT / PUBLISHED / ARCHIVED | `statusCode` (jaune / vert / rouge) |
| Nom, description | `name`, `description` |
| « 2 section(s) · 3 formation(s) · 4.5 day(s) » | `sectionCount`, `trainingCount`, `totalDays` (calculés par la vue) |
| Contenu déplié | sections du détail ; formations avec titre (lien vers la page détail), catégorie, durée |

---

## 8.6 Syntaxes utilisées

| Syntaxe | Exemple | Signification |
|---|---|---|
| `ids.push(...liste)` | `usedTrainingIds` | ajoute **tous** les éléments d'une liste dans une autre |
| `liste.every(condition)` | `canSubmit` | `true` si **tous** les éléments respectent la condition |
| `const [moved] = liste.splice(i, 1)` | réordonner les sections | retire l'élément à la position `i` et le récupère dans `moved` |
| `liste.splice(i, 0, x)` | insertion | insère `x` à la position `i` sans rien retirer |
| `Math.min(a, b)` | position de dépôt | le plus petit des deux (ne pas dépasser la fin de la liste) |
| `new Set()` + `.add()` + `.size` | KPI | ensemble sans doublons, et son nombre d'éléments |
| `details.value[id] = …` | accordéon | range une valeur dans un objet, avec l'id comme clé |
| `delete details.value[id]` | `reload` | supprime une clé d'un objet |
| `@drop.stop` | dépôt sur une formation | arrête l'événement pour ne pas déclencher aussi le dépôt de la section |

---

## 8.7 Parcours complets

**Créer un parcours**
1. **Create Learning Path** : seules les formations publiées apparaissent à droite.
2. L'admin nomme le parcours, glisse des formations dans la section 1, ajoute une section 2, réordonne.
3. **Create Learning Path** → `POST /api/learning-paths` → message vert « created as DRAFT ».

**Gérer un parcours**
1. La liste affiche le parcours en DRAFT avec ses compteurs.
2. Un clic le déplie : ses sections et formations sont chargées.
3. **Publish** → PUBLISHED. **Archive this path** → disparaît de la vue par défaut. Filtre « Archived Only » → **Republish**.

**Modifier un parcours**
1. Déplier → **Edit** → « Edit Learning Path », statut et dates en haut, formulaire pré-rempli.
2. Renommer, réordonner les sections, déplacer une formation → **Update Learning Path** → retour à la liste.
3. Parcours archivé : avertissement jaune ; après l'enregistrement, il repasse en DRAFT.

---


---

## Pagination (dans le navigateur)

La liste affichée est **paginée** : 10 parcours par page, avec le composant commun `components/Pagination.vue` (« Showing 11–20 of 43 », *Previous* / *Next*, numéros de page).

| Élément | Comportement |
|---|---|
| `PAGE_SIZE`, `currentPage` | taille de la page et page courante |
| `pagedPaths` | `filteredPaths.slice(...)` : la page courante de la **liste filtrée** ; utilisée par le `v-for` |
| Recherche ou filtre modifié (et *Reset*) | retour à la **page 1** (`watch` sur les filtres) |
| La liste rétrécit (désactivation, archivage…) | dernière page existante (`watch` sur la longueur de la liste filtrée) |
| KPI, compteurs, messages « aucun résultat » | calculés sur **toute la liste filtrée**, pas sur la page |

**Pourquoi dans le frontend ?** Les volumes de l'entreprise restent faibles : la liste complète est chargée une fois, et la recherche, les filtres, les indicateurs et l'export restent instantanés. Avec de très gros volumes, l'évolution serait une pagination côté serveur (Spring Data `Pageable`, filtres en paramètres).

## 8.8 Questions possibles du jury

**Comment empêchez-vous d'ajouter deux fois la même formation ?** Dans l'interface, une formation déjà placée disparaît du catalogue de droite ; côté backend, un ensemble (`HashSet`) détecte tout doublon.

**Pourquoi le détail n'est-il chargé qu'au dépliage ?** Pour éviter de charger la structure de tous les parcours alors que l'admin n'en consulte que quelques-uns.

**Comment l'ordre est-il conservé ?** L'ordre des sections et des formations dans le formulaire est envoyé tel quel ; le backend enregistre une position pour chaque élément et relit toujours dans cet ordre.

**Que voit l'admin si une formation du parcours a été archivée ?** Son statut s'affiche en rouge dans l'accordéon, et la publication est refusée avec un message qui la nomme.

**Pourquoi le même formulaire pour créer et modifier ?** Les champs et les règles sont identiques ; l'id dans l'adresse indique le mode. Une seule page évite de dupliquer le glisser-déposer.
