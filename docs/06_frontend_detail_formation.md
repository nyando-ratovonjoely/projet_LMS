# 6. Frontend – Page détail d'une formation

*Suite de l'étape 5 (catalogue des formations, frontend) et du backend de l'étape 6.*

## 6.1 Objectif

Afficher **toute une formation** avec les vraies données de la base, la **publier**, **affecter et retirer des formateurs**, et consulter l'**historique des affectations** (bouton).

| Onglet | État |
|---|---|
| **Overview** | branché : mode, niveau, fournisseur, places, public cible, outline, outcomes, compétences |
| **Modules** | branché : modules, leçons (type, durée), pièces jointes ; les **PDF** s'ouvrent dans un nouvel onglet (étape 12) |
| **Trainers** | branché : affectation, retrait, historique des affectations |
| **Sessions** | branché (EF-3.6) : les sessions de la formation, résumé, « Plan a Session » (voir 6.6 bis) |
| **Quiz** | branché à l'**étape 11** : état du quiz, génération, relecture, validation |

## 6.2 Fichiers

| Fichier | Action |
|---|---|
| `services/trainingService.js` | ajout de `assignTrainer(trainingId, trainerId)` et `unassignTrainer(trainingId, trainerId)` |
| `views/formations/FormationDetailView.vue` | réécrit : données réelles, plus de Pinia |
| `services/historyService.js` | réutilisé (`getHistory`) pour l'historique des affectations |
| `services/quizService.js`, `services/fileService.js` | ajoutés aux étapes 11 et 12 (onglet Quiz, lien vers les PDF) |

## 6.3 Les données de la page

| Donnée | Contenu |
|---|---|
| `formation` | formation complète (`getTraining`) : tous les champs en **ids** |
| `refs` | listes de référence (pour les libellés) |
| `competences` | noms des compétences |
| `trainers` | tous les formateurs (onglet Trainers) |
| `loading`, `errorMessage` | chargement et erreurs |
| `activeTab` | onglet affiché |
| `openLessonIds` | leçons dépliées (onglet Modules) |
| `trainerHistory`, `showTrainerHistory` | historique des affectations et son affichage |

### Chargement (`onMounted`)
`getReferences()` → `getCompetencies()` → `getTrainers()` → `loadFormation()`.
Les listes sont chargées **avant** la formation : quand la page s'affiche, tous les libellés sont disponibles.

### `loadFormation()`
Recharge la formation depuis l'API. Appelée au chargement et **après chaque action** (Publish, affecter, retirer) → la page montre toujours l'**état réel** de la base.

### États de la page
- `loading` → « Loading... »
- formation introuvable → message d'erreur ou « Formation not found. »
- sinon → la page complète.

## 6.4 Des ids aux libellés

| Fonction / valeur | Rôle |
|---|---|
| `labelOf(liste, id)` | libellé d'un élément de référence (ou « — ») |
| `codeOf(liste, id)` | code d'un élément de référence (ex : `PUBLISHED`) |
| `statusCode` | code du statut → badge, bouton Publish, règle de l'onglet Trainers |
| `categoryLabel`, `modeLabel`, `levelLabel`, `providerLabel` | libellés de l'Overview |
| `targetRoleLabels` | libellés des rôles cibles |
| `competencyRows` | tableau `{ name, level }` des compétences |
| `lessonTypeLabel(id)` | type de leçon (Theory, Practice…) |
| `formatDate`, `formatDateTime` | dates lisibles (création, historique) |

**Même principe que le formulaire :** l'API renvoie des ids, la page les traduit avec les listes de la base. Rien n'est écrit en dur.

## 6.5 Les onglets

`tabs` (computed) : Overview, Modules (nombre de modules), Sessions, Trainers (nombre de formateurs affectés), Quiz.

### En-tête
Statut (badge), catégorie, durée, **date de création**, titre, description, **Edit Course**, **Export PDF** (fiche de la formation, étape 15), **Publish** (si DRAFT), **Republish** (si ARCHIVED) → `publishTraining` puis `loadFormation` ; **Archive** (si non archivée, après confirmation) → `archiveTraining` puis `loadFormation`. Badge DRAFT / PUBLISHED / ARCHIVED.

### Overview
Mode, niveau, fournisseur, places, public cible (badges), outline, outcomes, tableau des compétences avec leur niveau.

### Modules
- Modules et leçons dans l'ordre (`position`), avec leur numéro (1.1, 1.2…).
- Une leçon se **déplie** au clic (`toggleLesson(lesson.id)`) : ses pièces jointes s'affichent.
- **Lien** → cliquable (`target="_blank"`, nouvel onglet). **PDF importé** → s'ouvre dans un **nouvel onglet** (étape 12). **Ancien fichier** (sans `fileUrl`) → nom + extension, non cliquable.

### Sessions
Voir **6.6 bis**.

### Quiz
Voir l'**étape 11** : NOT_GENERATED (valeurs prévues + génération), GENERATED (relecture), VALIDATED (consultation).

## 6.6 L'onglet Trainers

| Élément | Rôle |
|---|---|
| Message (formation non publiée : DRAFT ou ARCHIVED) | « … only available while this formation is published » (même règle que le backend) |
| `assignedTrainers` | formateurs dont l'id est dans `formation.trainerIds` |
| `availableTrainers` | formateurs **actifs** pas encore affectés |
| `suggestedTrainers` | les 3 premiers formateurs disponibles |
| « Others » + recherche (`filteredOtherTrainers`) | les autres, filtrés par nom ou spécialité |
| `addTrainer(id)` | `assignTrainer` → `loadFormation` (+ historique s'il est affiché) |
| `removeTrainer(id)` | `unassignTrainer` → `loadFormation` (+ historique s'il est affiché) |

En cas de refus (règle métier), le message du backend s'affiche en haut de la page.

## 6.6 bis L'onglet Sessions (EF-3.6)

**Aucune modification du backend :** l'onglet réutilise `GET /api/sessions` (`getSessions()`) et garde les sessions dont `trainingId` est celui de la formation, triées par **date de début décroissante**.

| Élément | Comportement |
|---|---|
| Chargement | à la **première ouverture** de l'onglet (`watch` sur `activeTab`) ; « Loading sessions... » |
| Compteur | « Sessions (N) » une fois les sessions chargées |
| Résumé | Upcoming (PLANNED ou IN_PROGRESS), Completed, Cancelled |
| **Plan a Session** | seulement si la formation est **PUBLISHED** ; ouvre `/sessions/new?trainingId=<id>` : le formulaire **présélectionne la formation** (3 lignes ajoutées à `SessionCreateView.vue`, qui réutilisent `selectFormation`) ; sinon : « Sessions can only be planned for a published training. » |
| Une carte | dates et durée, badge de statut (mêmes couleurs que la liste des sessions), mode, lieu (salle et pays, ou « Online »), places, formateurs (ou « No trainer assigned »), lien de réunion, motif d'annulation, *Edit* seulement si PLANNED |
| Aucune session | « No session planned for this training yet. » |

**Choix de simplicité :** filtrer dans le navigateur la liste de toutes les sessions évite une nouvelle adresse d'API ; sans effet visible avec quelques centaines de sessions.

---

## 6.7 L'historique des affectations (bouton)

**Principe :** pas de nouvelle table. L'historique est **déduit** des lignes `trainerIds` de l'historique de la formation.

| Ancienne valeur | Nouvelle valeur | Déduction |
|---|---|---|
| *(vide)* | `3` | formateur 3 **affecté** |
| `3` | `3,5` | formateur 5 **affecté** |
| `3,5` | `5` | formateur 3 **retiré** |

| Fonction | Rôle |
|---|---|
| `toIdList("3,5")` | → `[3, 5]` (`.split(',').map(Number)`), texte vide → `[]` |
| `loadTrainerHistory()` | `getHistory('TRAINING', id)`, ne garde que `trainerIds`, compare ancienne et nouvelle liste → événements `{ date, action: ASSIGNED / REMOVED, trainerId, adminName }` |
| `trainerName(id)` | nom du formateur (ou `Trainer #id`) |
| `toggleTrainerHistory()` | affiche / cache l'historique ; le **charge seulement à l'ouverture** |

- Caché par défaut (`showTrainerHistory = false`) : lien « Show assignment history ».
- Rechargé après une affectation ou un retrait **seulement s'il est affiché** (pas d'appel inutile).
- Ordre : le plus récent en haut (ordre de l'API).
- « by … » : nom de l'admin, affiché après l'étape d'authentification.

## 6.8 Syntaxes nouvelles

| Syntaxe | Exemple | Signification |
|---|---|---|
| `.map(Number)` | `'3,5'.split(',').map(Number)` | transforme chaque texte en nombre → `[3, 5]` |
| `continue` | dans `loadTrainerHistory` | passe à l'élément suivant de la boucle |
| `.slice(0, 3)` / `.slice(3)` | formateurs suggérés / autres | les 3 premiers / tout à partir du 4ᵉ |
| `target="_blank" rel="noopener"` | liens des pièces jointes | ouvre dans un nouvel onglet, de façon sécurisée |
| `v-if` / `v-else-if` / `v-else` | états et onglets | un seul bloc affiché selon la condition |
| `<template v-else>` | contenu de l'onglet Trainers | regroupe plusieurs éléments sans ajouter de balise à l'écran |

## 6.9 Parcours complet

1. Clic sur une carte du catalogue → `/formations/5`.
2. Chargement des listes, des formateurs, puis de la formation 5 → en-tête et Overview affichés avec les libellés.
3. **Modules** : un clic sur une leçon affiche ses pièces jointes.
4. **Publish** → la formation passe en PUBLISHED.
5. **Trainers** → affectation d'Hery Andria → enregistré en base (`training_trainer`) et dans l'historique (`trainerIds`).
6. **Show assignment history** → « Assigned — Hery Andria ».
7. **Remove** → « Removed — Hery Andria » apparaît en haut.

## 6.10 Questions possibles du jury

**D'où viennent les sessions de l'onglet Sessions ?** De la liste des sessions existante (`GET /api/sessions`), filtrée sur la formation : aucune adresse supplémentaire n'a été nécessaire.

**Pourquoi charger les listes de référence avant la formation ?** Pour que tous les libellés soient disponibles dès l'affichage : la formation ne contient que des ids.

**Comment obtenez-vous l'historique des affectations sans nouvelle table ?** Chaque affectation est déjà tracée dans l'historique (champ `trainerIds`). En comparant l'ancienne et la nouvelle liste, on déduit qui a été affecté ou retiré, et quand.

**Pourquoi l'historique est-il derrière un bouton ?** Pour garder l'onglet lisible, et ne charger l'historique que si l'admin le demande.

**Pourquoi recharger la formation après chaque action ?** Pour afficher l'état réel de la base, y compris si le backend a refusé l'action.

**Comment les PDF s'affichent-ils ?** Dans un nouvel onglet, avec le lecteur intégré du navigateur (étape 12) : la sécurité interdit de les afficher dans un cadre de la page (`X-Frame-Options: DENY`). Les anciens fichiers, créés avant l'import, n'ont que leur nom.

**Comment l'onglet Trainers applique-t-il la règle « formation publiée » ?** Il affiche un message si la formation n'est pas publiée (`statusCode !== 'PUBLISHED'`) ; la règle est de toute façon garantie par le backend.
