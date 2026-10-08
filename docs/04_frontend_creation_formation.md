# 4. Frontend – Module Formations (Training) : formulaire de création

## 4.1 Objectif

Permettre à l'admin de **créer une formation complète** depuis une seule page : informations générales, public cible (clic ou glisser-déposer), compétences, modules, leçons et pièces jointes (fichiers et liens). Toutes les listes viennent de la base.

```
FormationFormView.vue  →  trainingService / referenceService  →  api.js  →  API Spring Boot
```

**Périmètre actuel :** création uniquement. La modification et la liste des formations viendront ensuite. Les fichiers ne sont pas encore téléversés : seuls leur **nom** et leur **extension** sont envoyés.

---

## 4.2 Fichiers

| Fichier | Action | Rôle |
|---|---|---|
| `services/trainingService.js` | créé | `createTraining(data)` → `POST /trainings` |
| `services/referenceService.js` | complété | `getCompetencies()` → `GET /competencies` |
| `views/formations/FormationFormView.vue` | réécrit | Formulaire complet branché sur l'API |
| `data/targetRoles.js` | n'est plus utilisé par cette page | Rôles cibles venant de la base |
| `stores/formations.js` | n'est plus utilisé par cette page | Encore utilisé par la liste (maquette) |

**Réutilisés :** `api.js` (`getErrorMessage`, `getFieldErrors`), `getReferences()`.

---

## 4.3 Les données de la page

| Donnée | Contenu |
|---|---|
| `refs` | toutes les listes de `/api/references` : `trainingCategories`, `deliveryModes`, `trainingLevels`, `trainerTypes`, `targetRoles`, `competencyLevels`, `lessonTypes`, `attachmentTypes` |
| `competences` | liste des compétences (`/api/competencies`) |
| `form` | le formulaire (voir ci-dessous) |
| `step1Open`, `step2Open`, `step3Open` | sections ouvertes ou fermées |
| `errorMessage`, `fieldErrors`, `successMessage`, `saving` | messages et état d'enregistrement |
| `draggedRoleId` | rôle en cours de glisser-déposer |
| `nextKey` | compteur pour donner une clé unique à chaque module/leçon |

### Structure de `form`
```
form
 ├── title, categoryId, numberOfDays, deliveryModeId, levelId, providerTypeId, maxParticipants
 ├── description, outline, outcomes
 ├── targetRoleIds : [3, 4]                                   (ids des rôles)
 ├── competencies  : [{ competencyId, competencyLevelId }]
 └── modules       : [{ key, title, lessons: [
                         { key, title, lessonTypeId, durationMinutes, expanded, newExternalLink,
                           attachments: [{ attachmentTypeId, name, fileExtension, externalLink }] }
                       ] }]
```
On travaille avec des **ids** partout (comme l'API attend), et on affiche les **libellés** grâce aux listes de `refs`.

---

## 4.4 Chargement (`onMounted`)

1. `refs = await getReferences()` → toutes les listes déroulantes.
2. `competences = await getCompetencies()`.
3. Valeur par défaut : fournisseur **INTERNAL** (`idOf(refs.trainerTypes, 'INTERNAL')`).

### `idOf(liste, code)`
Retrouve l'**id** d'une valeur à partir de son **code** : `idOf(refs.lessonTypes, 'THEORY')`. Utilisée pour les valeurs par défaut (INTERNAL, THEORY) et les types de pièce jointe (FILE, LINK). **Aucun id écrit en dur**, comme côté backend.

---

## 4.5 Les fonctions par section

### Section 1 — Informations de base
Chaque liste déroulante fait un `v-for` sur une liste de `refs` (`value` = id, texte = `label`). Pas de fonction particulière.

### Section 2 — Public cible et compétences
| Fonction / valeur | Rôle |
|---|---|
| `selectedRoles` (computed) | rôles choisis (objets complets, pour afficher le libellé) |
| `availableRoles` (computed) | rôles pas encore choisis |
| `selectTargetRole(id)` | ajoute un rôle (clic) s'il n'y est pas déjà |
| `removeTargetRole(id)` | retire un rôle (croix) |
| `handleDragStart(id)` / `handleDropSelected()` | glisser-déposer : mémorise le rôle glissé, puis l'ajoute au dépôt |
| `addCompetency()` / `removeCompetency(index)` | ajoute une ligne vide / retire une ligne |

### Section 3 — Modules, leçons, pièces jointes
| Fonction / valeur | Rôle |
|---|---|
| `totalLessons` (computed) | nombre total de leçons (affiché dans le titre de la section) |
| `addModule()` / `removeModule(index)` | ajoute un module vide / supprime un module |
| `addLesson(mod)` | ajoute une leçon au module : type THEORY, 30 min, ouverte |
| `removeLesson(mod, index)` | supprime une leçon |
| `handleFileSelect(event, lesson)` | fichier choisi → garde **nom** + **extension** (type FILE). Le fichier n'est pas envoyé |
| `addExternalLink(lesson)` | ajoute un lien (type LINK) si le champ n'est pas vide |
| `removeAttachment(lesson, index)` | retire une pièce jointe |

**On passe l'objet lui-même** (`addLesson(mod)`, `handleFileSelect($event, lesson)`) plutôt que ses positions (`mi`, `li`) : plus simple à lire et à comprendre.

---

## 4.6 L'enregistrement

### `buildRequest()` : formulaire → API
- Reconstruit les modules et leçons **sans les champs d'affichage** (`key`, `expanded`, `newExternalLink`).
- `toNumber(valeur)` : transforme un champ numérique vide (`''`) en `null`, sinon en nombre.
- Champs texte vides → `null`.
- Résultat : exactement le format du **`TrainingRequest`** Java.

### `handleSubmit()`
1. Efface les messages, `saving = true` (bouton « Saving... » désactivé).
2. `createTraining(buildRequest())`.
3. **Succès** : message vert « Training created as DRAFT (id X) », le formulaire est vidé (fournisseur remis à INTERNAL).
4. **Échec** : message rouge + **liste de toutes les erreurs** de validation, y compris celles des modules et leçons (ex : « Le titre de la leçon est obligatoire »).
5. Dans tous les cas : retour en haut de page pour voir le message.

**Pourquoi pas de retour à la liste après la création ?** La liste des formations n'est pas encore branchée sur l'API : la nouvelle formation n'y apparaîtrait pas.

---

## 4.7 Parcours complet

1. L'admin ouvre **Create New Training** : toutes les listes sont remplies depuis la base.
2. Section 1 : titre, catégorie, jours, mode, niveau, fournisseur, places.
3. Section 2 : il clique ou glisse des rôles cibles, ajoute une compétence avec son niveau, écrit description, outline et outcomes.
4. Section 3 : **+ Add Module**, **+ Add Lesson**, choisit un type et une durée, ajoute un fichier (nom seulement) et un lien.
5. **Create Training** → `POST /api/trainings`.
6. Backend : validation à tous les niveaux, règles, enregistrement en une transaction, historique.
7. Message vert avec l'id ; l'historique (`/api/history/TRAINING/{id}`) montre l'action Create.

---

## 4.8 Syntaxes nouvelles dans ce module

| Syntaxe | Exemple | Signification |
|---|---|---|
| `??` | `list.find(...)?.id ?? null` | « si la valeur de gauche est vide (`null`/`undefined`), prends celle de droite » |
| `.split('.').pop()` | `'Intro.pptx'.split('.').pop()` | coupe le nom au point et prend le dernier morceau → `pptx` (l'extension) |
| `.toUpperCase()` | `'pptx'.toUpperCase()` | met en majuscules → `PPTX` |
| `.splice(index, 1)` | `mod.lessons.splice(li, 1)` | retire **1** élément à la position `index` d'une liste |
| `.includes(x)` | `targetRoleIds.includes(role.id)` | `true` si la liste contient `x` |
| `nextKey++` | `key: nextKey++` | utilise la valeur, **puis** l'augmente de 1 (clé unique) |
| `v-show` | sections repliables | cache l'élément sans le supprimer (les valeurs saisies restent) |
| `v-for="(message, field) in fieldErrors"` | liste des erreurs | parcourt un **objet** : `message` = valeur, `field` = clé |
| `@dragover.prevent` / `@drop` / `draggable="true"` / `@dragstart` | public cible | glisser-déposer HTML : autoriser le dépôt, réagir au dépôt, rendre glissable, début du glissé |
| `event.target.files[0]` | `handleFileSelect` | le fichier choisi dans le champ `<input type="file">` |
| `event.target.value = ''` | après un fichier | vide le champ pour pouvoir rechoisir le même fichier |
| `window.scrollTo({ top: 0 })` | après l'enregistrement | remonte en haut de la page |

---

## 4.9 Questions possibles du jury

**D'où viennent les listes du formulaire ?** De la base, via `/api/references` et `/api/competencies`. Ajouter une catégorie ou une compétence ne demande qu'une migration : le formulaire s'adapte tout seul.

**Pourquoi manipuler des ids et pas des libellés ?** L'API et la base travaillent avec des ids (clés étrangères). Les libellés servent seulement à l'affichage.

**Comment le formulaire gère-t-il une structure à plusieurs niveaux ?** `form.modules` contient des leçons, qui contiennent des pièces jointes. Vue met l'écran à jour dès qu'on ajoute ou retire un élément ; `buildRequest` transforme ensuite cet arbre au format de l'API.

**À quoi sert `key` sur les modules et leçons ?** Vue en a besoin pour savoir quel élément afficher quand on ajoute ou supprime dans une liste ; chaque élément a une clé unique grâce à `nextKey`.

**Pourquoi les fichiers ne sont-ils pas envoyés ?** Le téléversement réel (stockage + `file_url`) est une étape à part ; pour l'instant, on enregistre les informations du document (nom, extension) pour construire la structure de la formation.

**Comment les erreurs des leçons sont-elles affichées ?** Le backend renvoie une erreur par champ (ex : `modules[0].lessons[1].title`) ; la page affiche la liste de tous les messages en haut du formulaire.
