# 9. Frontend – Module Sessions de formation

*Suite du backend de l'étape 9.*

## 9.1 Objectif

- **Créer** et **modifier** une session avec le même formulaire (formation publiée, dates, mode, places, lieu ou lien, formateurs).
- **Lister** les sessions en accordéon, avec statut, filtres et KPI.
- **Annuler** une session avec un motif, et la **replanifier** autant de fois que nécessaire.

```
Page (.vue)  →  sessionService / trainingService / trainerService / referenceService  →  api.js  →  API
```

---

## 9.2 Fichiers

| Fichier | Action | Rôle |
|---|---|---|
| `services/sessionService.js` | créé | `getSessions`, `getSession`, `createSession`, `updateSession`, `cancelSession`, `replanSession` |
| `services/referenceService.js` | complété | `getRooms()` |
| `router/index.js` | complété | route `/sessions/:id/edit` (même composant que `/sessions/new`) |
| `views/sessions/SessionCreateView.vue` | réécrit | formulaire de création **et** de modification |
| `views/sessions/SessionListView.vue` | réécrit | liste en accordéon, annulation, replanification |
| `data/venues.js` | supprimé | les salles viennent de la table `room` |

---

## 9.3 Le service `sessionService.js`

| Fonction | Adresse | Renvoie |
|---|---|---|
| `getSessions()` | `GET /sessions` | la liste |
| `getSession(id)` | `GET /sessions/{id}` | le détail (pour la modification) |
| `createSession(data)` | `POST /sessions` | l'id créé |
| `updateSession(id, data)` | `PUT /sessions/{id}` | rien |
| `cancelSession(id, reason)` | `PATCH /sessions/{id}/cancel` avec `{ reason }` | rien |
| `replanSession(id)` | `PATCH /sessions/{id}/replan` | rien |

---

## 9.4 Le formulaire : `SessionCreateView.vue`

### Création ou modification
`isEditMode = !!route.params.id` : `/sessions/5/edit` = modification, `/sessions/new` = création. **Une seule page** pour les deux.

### Chargement (`onMounted`)
Formations (`getTrainings`), formateurs (`getTrainers`), modes (`getReferences`), pays (`getCountries`), salles (`getRooms`).
En modification : `getSession(id)` → `fillForm(session)`, puis `getTraining(trainingId)` pour les suggestions de formateurs.

### Données et valeurs calculées
| Élément | Rôle |
|---|---|
| `form` | `trainingId`, `startDate`, `endDate`, `deliveryModeId`, `maxParticipants`, `meetingLink`, `countryId`, `roomId`, `trainerIds` |
| `selectedFormation` | détail de la formation choisie (mode, places, formateurs affectés) |
| `modeCode` | code du mode choisi (`FACE_TO_FACE`, `VIRTUAL`…) |
| `needsVenue` | présentiel ou hybride → bloc pays / salle |
| `needsLink` | virtuel ou hybride → champ lien (la maquette ne l'affichait qu'en hybride ; une session virtuelle a aussi besoin d'un lien) |
| `venueCountries` | seulement les pays qui ont au moins une salle (`rooms.some(...)`) |
| `roomOptions` | salles du pays choisi, avec leur capacité |
| `publishedFormations`, `formationSearchResults` | recherche parmi les formations **publiées** (pas de liste déroulante : il peut y en avoir des centaines) |
| `batchLabel` | « Batch AAAA-MM-JJ », calculé |
| `canSubmit` | champs obligatoires remplis selon le mode |
| `suggestedTrainers` | formateurs actifs, **ceux de la formation d'abord** ; les autres avec « Others » et une recherche |

### Fonctions
| Fonction | Rôle |
|---|---|
| `selectFormation(id)` | charge le détail de la formation et **pré-remplit** mode, places et formateurs affectés (tout reste modifiable) |
| `clearFormation()` | « Change » (création seulement : en modification, la formation est verrouillée) |
| `fillForm(session)` | session de l'API → formulaire |
| `buildRequest()` | formulaire → `SessionRequest` ; n'envoie le lieu et le lien que si le mode les utilise |
| `handleSubmit()` | création : message vert « created as PLANNED » et formulaire vidé ; modification : `updateSession` puis retour à la liste |

### Le `watch` du pays
```javascript
watch(() => form.value.countryId, () => {
  if (!roomOptions.value.some(r => r.id === form.value.roomId)) {
    form.value.roomId = null
  }
})
```
Changer de pays vide la salle **seulement si elle n'est pas dans ce pays**. Un `watch` qui la viderait toujours effacerait la salle au pré-remplissage d'une session en modification.

### Aides à la saisie
- `:min="form.startDate"` sur la date de fin : le calendrier empêche une date antérieure au début.
- Le bouton reste désactivé tant que `canSubmit` est faux.
- Le backend vérifie de toute façon toutes les règles et renvoie un message clair.

---

## 9.5 La liste : `SessionListView.vue`

### Données
| Donnée | Contenu |
|---|---|
| `sessions` | vue `v_session_list` (tout ce que la carte affiche, y compris le contenu déplié) |
| `deliveryModes`, `sessionStatuses` | filtres (depuis la base) |
| `openIds` | sessions dépliées |
| `cancellingId`, `cancelReason` | session dont le champ « motif » est ouvert |

### KPI (les sessions annulées ne comptent pas)
| KPI | Calcul |
|---|---|
| Total Sessions | `activeSessions.length` |
| Formations Covered | ids des formations dans un `Set` (sans doublons) |
| Without Trainer | sessions actives avec `trainerCount === 0` |

### Filtres
Recherche (batch ou titre de formation), mode, statut, dates « From / To », bouton **Reset**.
Les dates `"AAAA-MM-JJ"` se comparent directement comme du texte : dans ce format, l'ordre alphabétique est l'ordre chronologique.

### Une carte
| Élément | Origine |
|---|---|
| Badge de statut (4 couleurs) | `statusClass(code)` → `{ classe: condition }` |
| Batch, formation (lien), dates, mode, places | vue |
| « N trainer(s) » (doré si 0) | `trainerCount` |
| Pays, salle | `countryName`, `roomName` (absents en virtuel) |
| Lien de réunion | `meetingLink` (cliquable) |
| Formateurs | `trainerNames.split('|')` |
| Motif d'annulation | `statusComment` (si CANCELLED) |

### Les actions (selon le statut)
| Bouton | Visible si | Action |
|---|---|---|
| **Edit** | PLANNED | ouvre `/sessions/{id}/edit` |
| **Cancel session** | PLANNED ou IN_PROGRESS | ouvre le champ motif dans la carte |
| **Confirm Cancellation** | motif rempli | `cancelSession`, puis recharge la liste |
| **Replan** | CANCELLED | `replanSession`, puis recharge la liste |

Après une replanification, le dernier statut n'a plus de commentaire : le motif disparaît de la carte, mais reste dans l'historique des statuts.

**Export to Excel** (en-tête de la page) : télécharge **exactement les sessions affichées** (filtres appliqués), voir l'**étape 15**.

---

## 9.6 Syntaxes utilisées

| Syntaxe | Exemple | Signification |
|---|---|---|
| `watch(source, fonction)` | changement de pays | exécute du code quand une donnée change |
| `liste.some(condition)` | `venueCountries` | `true` si **au moins un** élément respecte la condition |
| `?.` et `??` | `deliveryModes.find(...)?.code ?? ''` | lit `code` seulement si l'élément existe, sinon `''` |
| `:min="..."` | date de fin | limite du calendrier liée à une donnée |
| `[...a, ...b]` | `suggestedTrainers` | assemble deux listes en une |
| `` `Batch ${date}` `` | `batchLabel` | texte avec une valeur insérée |
| `this(...)` (Java) | constructeur de l'historique | un constructeur qui appelle l'autre |

---

## 9.7 Parcours complets

**Créer une session**
1. Chercher et choisir une formation publiée → mode, places et formateurs pré-remplis.
2. Choisir les dates ; en présentiel, le pays puis la salle ; en virtuel, le lien.
3. **Create Session** → message vert « created as PLANNED — Batch … ».

**Modifier, annuler, replanifier**
1. Liste → déplier → **Edit** → changer les dates → **Update Session** → retour à la liste.
2. **Cancel session** → motif → **Confirm Cancellation** → badge Cancelled + motif.
3. **Replan** → badge Planned, de nouveau modifiable ; le cycle peut se répéter. Si la date de début est déjà passée, le message du backend s'affiche en rouge au-dessus de la liste (« Cannot replan: the start date… »).

---

**Statuts automatiques :** les sessions passent seules en *In Progress* puis *Completed* selon leurs dates (voir le document backend). Rien à développer dans le frontend : les badges, le filtre (lu dans la base) et les boutons (Edit pour PLANNED, Cancel pour PLANNED / IN_PROGRESS, Replan pour CANCELLED) s'appliquent déjà.

---


---

## Pagination (dans le navigateur)

La liste affichée est **paginée** : 10 sessions par page, avec le composant commun `components/Pagination.vue` (« Showing 11–20 of 43 », *Previous* / *Next*, numéros de page).

| Élément | Comportement |
|---|---|
| `PAGE_SIZE`, `currentPage` | taille de la page et page courante |
| `pagedSessions` | `filteredSessions.slice(...)` : la page courante de la **liste filtrée** ; utilisée par le `v-for` |
| Recherche ou filtre modifié (et *Reset*) | retour à la **page 1** (`watch` sur les filtres) |
| La liste rétrécit (désactivation, archivage…) | dernière page existante (`watch` sur la longueur de la liste filtrée) |
| KPI, compteurs, messages « aucun résultat », **export Excel** | calculés sur **toute la liste filtrée**, pas sur la page |

**Pourquoi dans le frontend ?** Les volumes de l'entreprise restent faibles : la liste complète est chargée une fois, et la recherche, les filtres, les indicateurs et l'export restent instantanés. Avec de très gros volumes, l'évolution serait une pagination côté serveur (Spring Data `Pageable`, filtres en paramètres).

## 9.8 Questions possibles du jury

**Pourquoi le même formulaire pour créer et modifier ?** Les champs et les règles sont identiques ; une seule page évite de dupliquer le code. L'id dans l'adresse indique le mode.

**Pourquoi le formulaire charge-t-il le détail de la formation choisie ?** Le catalogue ne contient pas son mode, ses places ni ses formateurs ; ces informations servent à pré-remplir la session.

**Pourquoi le motif d'annulation est-il saisi dans la carte, et non dans une fenêtre ?** C'est une action courte, liée à une seule session : la saisir sur place reste simple et lisible.

**Que voit l'admin après une annulation ?** Le badge « Cancelled », le motif et le bouton « Replan » ; la session n'est plus comptée dans les KPI.

**Comment l'interface évite-t-elle les actions interdites ?** Les boutons n'apparaissent que pour les transitions autorisées par le statut ; le backend vérifie de toute façon chaque règle.
