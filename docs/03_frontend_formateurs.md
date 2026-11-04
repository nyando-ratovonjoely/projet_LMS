# 3. Frontend – Module Formateurs (Trainer)

## 3.1 Objectif

Permettre à l'admin de **lister et filtrer** les formateurs, de **créer et modifier** un formateur externe, de les **activer/désactiver**, et de **consulter leur historique**, avec les vraies données de l'API.

```
Page (.vue)  →  Service (.js)  →  api.js (axios)  →  API Spring Boot
```

---

## 3.2 Fichiers

| Fichier | Action | Rôle |
|---|---|---|
| `services/trainerService.js` | créé | Appels à l'API Formateurs |
| `services/referenceService.js` | complété | `getReferences()` ajouté (types de formateur) |
| `views/trainers/TrainerListView.vue` | réécrit | Liste, filtres, KPI, Edit, Disable/Enable, historique |
| `views/trainers/TrainerFormView.vue` | créé | Création (interne/externe) et modification (externe) |
| `views/trainers/TrainerCreateView.vue` | **supprimé** | Remplacé par `TrainerFormView` |
| `stores/trainers.js` | **supprimé** | Pinia n'est plus utilisé |
| `data/internalEmployees.js` | conservé, puis **supprimé à l'étape 14** | maquette de l'annuaire Salesforce, remplacée par les vrais employés |
| `router/index.js` | modifié | `/trainers/new` et `/trainers/:id/edit` → `TrainerFormView` |

**Réutilisés du module Entreprises :** `api.js`, `companyService.getCompanies()`, `referenceService.getCountries()`, le composant `HistoryTable.vue`.

---

## 3.3 Les services

| Service | Fonction | Adresse |
|---|---|---|
| `trainerService` | `getTrainers()` | `GET /trainers` |
| | `getTrainer(id)` | `GET /trainers/{id}` |
| | `createExternalTrainer(data)` | `POST /trainers/external` |
| | `updateExternalTrainer(id, data)` | `PUT /trainers/external/{id}` |
| | `activateTrainer(id)` | `PATCH /trainers/{id}/activate` |
| | `deactivateTrainer(id)` | `PATCH /trainers/{id}/deactivate` |
| `referenceService` | `getReferences()` | `GET /references` → on utilise `references.trainerTypes` |

---

## 3.4 La liste : `TrainerListView.vue`

### Données de la page
| Donnée | Contenu |
|---|---|
| `trainers` | formateurs (vue `v_trainer_list` : type, pays, entreprise déjà inclus) |
| `countries` | pays de la base (filtre + historique) |
| `trainerTypes` | types de formateur de la base (filtre) |
| `companies` | entreprises (pour afficher leur **nom** dans l'historique) |
| `loading`, `errorMessage` | chargement et erreurs |
| `searchQuery`, `selectedTypeCode`, `selectedCountryCode`, `selectedStatus` | filtres |
| `historyTrainer` | formateur dont on affiche l'historique (`null` = fenêtre fermée) |

### Au chargement (`onMounted`)
Charge dans l'ordre : `getTrainers()`, `getCountries()`, `getReferences()` (on garde `references.trainerTypes`), `getCompanies()`.

### Filtres (`filteredTrainers`, dans le navigateur)
| Filtre | Comparaison | Options venant de |
|---|---|---|
| Recherche | nom complet, email, entreprise, spécialité | — |
| Type | `t.trainerTypeCode` | `trainerTypes` (base) |
| Pays | `t.countryCode` (MG, MU…) | `countries` (base) |
| Statut | `t.active` | Active / Inactive / All |

**Aucune valeur en dur** : types et pays viennent de la base.

### KPI (`computed`)
`internalCount` et `externalCount` comptent les formateurs filtrés par `trainerTypeCode`. Calculés dans le script plutôt que dans le template : plus lisible.

### Affichage d'une ligne
| Colonne | Contenu |
|---|---|
| Trainer | initiales (`charAt(0)`), nom, email, téléphone complet (avec indicatif) |
| Type | badge avec `trainerTypeLabel` (couleur selon INTERNAL / EXTERNAL) |
| Jurisdiction | `countryCode` (MG, MU) |
| Affiliated Company | « Spoon Consulting » pour un interne, sinon nom + email de l'entreprise |
| Status | Active / Inactive |
| Actions | Historique (icône) · **Edit** (externes seulement) · **Disable/Enable** |

### Fonctions
| Fonction | Rôle |
|---|---|
| `resetFilters()` | Remet les filtres par défaut |
| Export to Excel | télécharge exactement les formateurs affichés, filtres appliqués (étape 15) |
| `toggleStatus(trainer)` | `deactivateTrainer` ou `activateTrainer`, puis **recharge** la liste |
| `openHistory` / `closeHistory` | Ouvre / ferme la fenêtre d'historique (`HistoryTable` avec `entity="TRAINER"`) |
| `historyLabels` | Noms lisibles : `firstName` → « First Name », `companyId` → « Company »… |
| `formatHistoryValue(field, value)` | Valeurs lisibles : id du pays → nom, **id de l'entreprise → nom**, `true`/`false` → Active/Inactive |

**Pourquoi Edit seulement pour les externes (à cette étape) ?** Les données d'un interne viennent de Salesforce. Depuis l'étape 14, *Edit* est disponible pour tous : pour un interne, seule la spécialité est modifiable.

---

## 3.5 Le formulaire : `TrainerFormView.vue`

### Deux modes, une seule page
- `isEditMode = !!route.params.id` : `/trainers/5/edit` = modification, `/trainers/new` = création.
- **Création** : étape 1 (choix Internal / External) puis étape 2 (profil).
- **Modification** : directement le profil externe (on sait déjà que c'est un externe).

### Données de la page
| Donnée | Contenu |
|---|---|
| `trainerType` | type choisi à l'étape 1 (`'EXTERNAL'` par défaut) |
| `countries`, `companies` | données de la base |
| `currentCompanyId` | entreprise actuelle du formateur (modification) |
| `form` | firstName, lastName, email, phoneNumber, countryId, companyId, specialty |
| `errorMessage`, `fieldErrors`, `saving` | erreurs et état d'enregistrement |
| `selectedEmployeeId` | employé choisi (partie interne, maquette) |

### Valeurs calculées
| Valeur | Rôle |
|---|---|
| `selectedCountry` / `currentPhoneCode` | L'indicatif s'adapte au pays choisi |
| **`companyOptions`** | Entreprises **actives** + l'entreprise **actuelle** du formateur (même désactivée, affichée « - inactive »). **Même règle que le backend** (`checkCompany`) |

### Fonctions
| Fonction | Rôle |
|---|---|
| `onMounted` | Charge pays et entreprises ; en modification → `getTrainer(id)` + `fillForm` ; en création → Maurice par défaut |
| `fillForm(trainer)` | **API → formulaire** : retire l'indicatif du téléphone, remplit les champs, mémorise `currentCompanyId` |
| `buildRequest()` | **Formulaire → API** : recolle l'indicatif → format exact de `ExternalTrainerRequest` |
| `handleSubmit()` | `createExternalTrainer` ou `updateExternalTrainer` → succès : retour à la liste ; échec : **reste sur la page** et affiche les erreurs (ex : « Cet email est déjà utilisé ») |
| `handleEmployeeSelect()` | Partie interne : remplit prénom, nom, email et pays (Maurice) à partir de l'employé choisi |

### La partie « Internal Staff » (maquette à cette étape ; branchée sur Salesforce à l'étape 14)
- Liste des employés venant de `data/internalEmployees.js`, qui **simule l'annuaire Salesforce**.
- Prénom et nom remplis automatiquement, en lecture seule (`disabled readonly`).
- **Bouton d'enregistrement désactivé** : l'enregistrement d'un interne sera branché avec l'intégration Salesforce.

### Choix de simplification
- **Popup « Register New Company » remplacé par un lien** vers `/companies/new` : évite de dupliquer tout le formulaire entreprise (pays, identifiants fiscaux) dans cette page.
- **Pays** : tous ceux de la base, avec leur indicatif, au lieu d'une liste MU/MG écrite en dur.
- **Erreurs** affichées sous chaque champ (`fieldErrors.firstName`, `fieldErrors.companyId`…).

---

## 3.6 Parcours complet : créer un formateur externe

1. **Add New Trainer** → `/trainers/new` → `TrainerFormView` en mode création.
2. `onMounted` charge les pays et les entreprises ; Maurice est choisi par défaut.
3. L'admin choisit **External Vendor**, remplit le profil, choisit une entreprise active.
4. `buildRequest` → `createExternalTrainer` → `POST /api/trainers/external`.
5. Backend : validation, règles (email libre, pays, entreprise active), enregistrement, historique CREATE.
6. Retour à la liste : le formateur apparaît (External, code pays, entreprise).
7. Icône historique → action Create avec tous les champs, entreprise affichée par son **nom**.

---

## 3.7 Syntaxes nouvelles dans ce module

| Syntaxe | Exemple | Signification |
|---|---|---|
| `.charAt(0)` | `trainer.firstName.charAt(0)` | Première lettre (initiales dans le cercle) |
| `` `${a} ${b}` `` | `` `${t.firstName} ${t.lastName}` `` | Nom complet pour la recherche |
| `` :to="`/trainers/${trainer.id}/edit`" `` | lien Edit | Adresse construite avec l'id du formateur |
| `references.trainerTypes` | après `getReferences()` | L'API renvoie un objet avec une liste par nom ; on prend celle des types de formateur |
| `c.active \|\| c.id === currentCompanyId.value` | `companyOptions` | « active **ou** entreprise actuelle » |
| `v-if` / `v-else` | partie interne / partie externe | Affiche l'un **ou** l'autre bloc selon `trainerType` |
| `:disabled="saving \|\| (...)"` | bouton | Désactivé pendant l'enregistrement **ou** si Internal est choisi |
| `disabled readonly` | champs nom/prénom interne | Champ visible mais non modifiable |

---


## 3.7 bis La fiche détaillée : `TrainerDetailView.vue` (EF-2.5)

**Route :** `/trainers/:id` (`trainer-detail`). `/trainers/new` reste prioritaire (vue-router classe un chemin exact avant un paramètre) ; le menu *Trainers* reste ouvert (toute adresse qui commence par `/trainers`).

**Dans la liste (`TrainerListView.vue`) :** le nom est un lien et toute la ligne ouvre la fiche ; les boutons *History*, *Edit* et *Disable / Enable* utilisent **`@click.stop`** pour faire leur action **sans** ouvrir la fiche.

| Zone | Contenu |
|---|---|
| En-tête | retour, initiales, nom, spécialité, badges type / statut / Salesforce, bouton *Edit* |
| KPI | nombre de formations, de sessions, de sessions à venir (PLANNED ou IN_PROGRESS) |
| *Information* | email, téléphone, pays, entreprise (« Spoon Consulting » pour un interne ; sinon nom et email de l'entreprise), spécialité, Salesforce ID (interne), date d'enregistrement |
| *Trainings* | titre (lien vers la formation), statut, catégorie, durée ; ou « not assigned to any training yet » |
| *Sessions* | formation, dates, mode, lieu (ou « Online »), statut ; ou « not assigned to any session yet » |
| États | « Loading... » ; 404 → « Trainer not found. » avec le lien de retour |

**Service :** `getTrainerProfile(id)` dans `trainerService.js`.

**`@click.stop` :** arrête la propagation du clic : le clic sur un bouton ne « remonte » pas jusqu'à la ligne.

---


---

## Pagination (dans le navigateur)

La liste affichée est **paginée** : 10 lignes par page, avec le composant commun `components/Pagination.vue` (« Showing 11–20 of 43 », *Previous* / *Next*, numéros de page).

| Élément | Comportement |
|---|---|
| `PAGE_SIZE`, `currentPage` | taille de la page et page courante |
| `pagedTrainers` | `filteredTrainers.slice(...)` : la page courante de la **liste filtrée** ; utilisée par le `v-for` |
| Recherche ou filtre modifié (et *Reset*) | retour à la **page 1** (`watch` sur les filtres) |
| La liste rétrécit (désactivation, archivage…) | dernière page existante (`watch` sur la longueur de la liste filtrée) |
| KPI, compteurs, messages « aucun résultat », **export Excel** | calculés sur **toute la liste filtrée**, pas sur la page |

**Pourquoi dans le frontend ?** Les volumes de l'entreprise restent faibles : la liste complète est chargée une fois, et la recherche, les filtres, les indicateurs et l'export restent instantanés. Avec de très gros volumes, l'évolution serait une pagination côté serveur (Spring Data `Pageable`, filtres en paramètres).

## 3.8 Questions possibles du jury

**Comment éviter qu'un clic sur un bouton ouvre la fiche ?** Avec `@click.stop` sur les boutons de la ligne.

**Pourquoi une seule page pour créer et modifier ?** Les champs sont les mêmes ; `isEditMode` adapte le titre, cache l'étape 1 et choisit la bonne fonction d'enregistrement.

**Pourquoi la liste des entreprises n'affiche-t-elle que les actives ?** C'est une règle métier : on ne rattache pas un nouveau formateur à un partenaire désactivé. Le frontend l'applique pour guider l'admin, le backend la garantit.

**D'où viennent les employés internes ?** De Salesforce, depuis l'étape 14 (la maquette `data/internalEmployees.js` a été supprimée).

**Comment l'historique affiche-t-il le nom de l'entreprise ?** Le backend enregistre `companyId` ; la page charge les entreprises et `formatHistoryValue` remplace l'id par le nom.

**Pourquoi remplacer le popup de création d'entreprise par un lien ?** Pour ne pas dupliquer le formulaire entreprise : il existe déjà, complet et validé, dans le module Entreprises.
