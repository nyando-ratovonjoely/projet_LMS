# 2. Frontend – Module Entreprises (Company)

## 2.1 Objectif

Permettre à l'admin de **lister, filtrer, créer, modifier, activer/désactiver** les entreprises partenaires, et de **consulter leur historique**, avec les vraies données de l'API.

```
Page (.vue)  →  Service (.js)  →  api.js (axios)  →  API Spring Boot
```

---

## 2.2 Fichiers

| Fichier | Action | Rôle |
|---|---|---|
| `.env` | créé | Adresse du backend |
| `services/api.js` | créé | axios configuré + lecture des erreurs |
| `services/companyService.js` | créé | Appels à l'API Entreprises |
| `services/referenceService.js` | créé | Appel des pays (réutilisé par les formateurs) |
| `services/historyService.js` | créé | Appel de l'historique |
| `components/history/HistoryTable.vue` | créé | Tableau d'historique réutilisable |
| `views/companies/CompanyListView.vue` | modifié | Liste, filtres, KPI, activer/désactiver, historique |
| `views/companies/CompanyFormView.vue` | modifié | Création et modification |
| `stores/companies.js` | **supprimé** | Pinia n'est plus utile |
| `data/companies.js` | **supprimé** | Fausses données remplacées par l'API |
| `router/index.js` | inchangé | `/companies`, `/companies/new`, `/companies/:id/edit` |

**Installation :** `npm install axios`.

---

## 2.3 Les services

| Service | Fonction | Adresse |
|---|---|---|
| `companyService` | `getCompanies()` | `GET /companies` |
| | `getCompany(id)` | `GET /companies/{id}` |
| | `createCompany(data)` | `POST /companies` |
| | `updateCompany(id, data)` | `PUT /companies/{id}` |
| | `activateCompany(id)` | `PATCH /companies/{id}/activate` |
| | `getDeactivationImpact(id)` | `GET /companies/{id}/deactivation-impact` |
| | `deactivateCompany(id)` | `PATCH /companies/{id}/deactivate` |
| `referenceService` | `getCountries()` | `GET /countries` |
| `historyService` | `getHistory(entity, id)` | `GET /history/{entity}/{id}` |

Chaque fonction : `await api.xxx(...)` puis `return response.data` (les données JSON).

---

## 2.4 La liste : `CompanyListView.vue`

### Données de la page
| Donnée | Contenu |
|---|---|
| `companies` | entreprises venant de l'API |
| `countries` | pays venant de l'API (nom, code MG/MU, indicatif, identifiants fiscaux) |
| `loading` | `true` pendant le chargement (« Loading... ») |
| `errorMessage` | message d'erreur affiché en haut |
| `searchQuery`, `selectedCountry`, `selectedStatus` | valeurs des filtres |
| `historyCompany` | entreprise dont on affiche l'historique (`null` = fenêtre fermée) |
| `deactivationCompany` | entreprise en cours de désactivation (`null` = fenêtre d'alerte fermée) |
| `deactivationImpact` | conséquences reçues de l'API : `blocked` + formateurs actifs (formations, sessions, `blocking`) |
| `deactivationError` | erreur renvoyée par le backend au clic sur « Deactivate all » |
| `deactivating` | `true` pendant la désactivation (bouton grisé, « Deactivating... ») |

### Au chargement (`onMounted`)
`companies = await getCompanies()` puis `countries = await getCountries()`. En cas d'erreur → `errorMessage`. Dans tous les cas (`finally`) → `loading = false`.

### Valeurs calculées (`computed`)
| Valeur | Rôle |
|---|---|
| `countryOptions` | **Tous** les pays de la base pour le filtre (même sans entreprise) |
| `representedCountries` | Pays ayant au moins une entreprise → KPI « Countries Represented » |
| `topTotalCount` | Nombre d'entreprises selon le statut choisi → KPI total |
| `filteredCompanies` | Entreprises affichées : recherche (nom/email) + pays + statut. Filtrage **dans le navigateur**, sans rappeler le serveur |
| `historyLabels` | Noms lisibles pour l'historique : `countryId` → « Country », `taxId_1` → « NIF » (calculé depuis les pays de la base) |

### Fonctions
| Fonction | Rôle |
|---|---|
| `countryCode(countryId)` | Retrouve le code du pays (MG, MU…) dans `countries` → affiché dans la colonne Country. **Rien en dur** |
| `resetFilters()` | Remet les filtres par défaut |
| `toggleStatus(company)` | **Disable** → `openDeactivation` (fenêtre d'alerte) · **Enable** → `activateCompany` puis **recharge** la liste |
| `openDeactivation(company)` | Appelle `getDeactivationImpact`, puis ouvre la fenêtre d'alerte |
| `confirmDeactivation()` | « Deactivate all » : `deactivateCompany` ; succès → fenêtre fermée, liste rechargée, message vert ; erreur → message du backend dans la fenêtre |
| `closeDeactivation()` | Ferme la fenêtre (✕, Cancel ou clic sur le fond) |
| `formatDay(date)` | `"2027-01-05"` → `"05/01/2027"` |
| `openHistory(company)` / `closeHistory()` | Ouvre / ferme la fenêtre d'historique |
| `formatHistoryValue(field, value)` | Valeurs lisibles : id du pays → nom, `true`/`false` → Active/Inactive |

### Affichage
- Boutons par ligne : **Edit** (lien vers le formulaire) · **History** (fenêtre) · **Disable/Enable**.
- Pas de bouton **Delete** : on désactive, on ne supprime pas.
- Fenêtre d'historique : `v-if="historyCompany"`, fermeture par ✕ ou clic sur le fond (`@click.self`). À chaque ouverture, `HistoryTable` est recréé et **recharge** l'historique.

### La fenêtre d'alerte avant la désactivation
Même cadre que la fenêtre d'historique. Deux variantes, selon `deactivationImpact.blocked` :

| | Bloquée (`blocked = true`) | Possible (`blocked = false`) |
|---|---|---|
| Titre | « This company cannot be deactivated » (coral) | « Deactivate this company? » |
| Texte | il faut d'abord remplacer les formateurs sur les sessions mises en évidence | les formateurs listés seront désactivés, retirés de leurs formations et de leurs sessions planifiées à venir (qui apparaîtront dans « Sessions without a trainer » du dashboard) · « This company has no active trainer. » s'il n'y en a aucun |
| Liste | formateurs et leurs sessions ; les sessions **bloquantes** en **coral** | formateurs, leurs formations et leurs sessions |
| Boutons | « Cancel » | « Deactivate all » (coral) et « Cancel » |

Le backend **revérifie** le blocage au clic sur « Deactivate all » : si une session est devenue bloquante entre-temps,
son message s'affiche dans la fenêtre et rien n'est désactivé.

---

## 2.5 Le composant : `HistoryTable.vue`

Composant **générique**, réutilisable pour les formateurs, formations, sessions…

| Paramètre (`defineProps`) | Exemple | Rôle |
|---|---|---|
| `entity` | `"COMPANY"` | Type d'élément |
| `entityId` | `3` | Quel élément |
| `labels` | `{ countryId: "Country" }` | Noms lisibles des champs |
| `formatValue` | fonction | Mise en forme des valeurs |

| Fonction | Rôle |
|---|---|
| `onMounted` | `rows = await getHistory(entity, entityId)` |
| `fieldLabel(field)` | Libellé lisible, sinon nom technique |
| `displayValue(field, value)` | « — » si vide, sinon valeur mise en forme |
| `formatDate(date)` | `toLocaleString()` : heure locale de l'utilisateur (intérêt de TIMESTAMPTZ) |
| `isFirstRowOfAction(index)` | Une action peut modifier plusieurs champs : date, action et auteur affichés **une seule fois** |
| `badgeClass(code)` | Couleur du badge : Create, Update, Delete |

Colonnes : **Date · Action · By · Field · Old value (barrée) · New value**. « By » affiche le nom de l'admin connecté depuis l'étape 13 (« — » pour les actions plus anciennes).

**Pourquoi les libellés sont dans la page et non dans le composant ?** Ils sont propres aux entreprises ; le composant reste générique.

---

## 2.6 Le formulaire : `CompanyFormView.vue`

### Création ou modification ?
`isEditMode = !!route.params.id` : un id dans l'adresse (`/companies/3/edit`) = modification. **Une seule page** pour les deux cas.

### Données de la page
| Donnée | Contenu |
|---|---|
| `countries` | pays de la base |
| `form` | champs saisis ; `taxValues` = `{ idDuType: valeur }` (ex : `{ 1: "3001234567" }`) |
| `errorMessage` | erreur générale |
| `fieldErrors` | erreurs par champ, affichées sous chaque champ |
| `saving` | `true` pendant l'enregistrement : bouton « Saving... » désactivé (évite le double clic) |

### Le pays pilote le formulaire (`computed`)
| Valeur | Rôle |
|---|---|
| `selectedCountry` | le pays choisi |
| `currentPhoneCode` | son indicatif (+261, +230…) affiché devant le téléphone |
| `currentTaxIdTypes` | ses identifiants fiscaux → **champs générés automatiquement** (Madagascar : NIF + STAT ; Maurice : BRN + TAN ; France/Kenya : aucun) |

### Fonctions
| Fonction | Rôle |
|---|---|
| `onMounted` | Charge les pays ; en modification → `getCompany(id)` + `fillForm` ; en création → Maurice par défaut |
| `fillForm(company)` | **API → formulaire** : retire l'indicatif du téléphone (`+261 34…` → `34…`), transforme la liste `taxIds` en objet `taxValues` |
| `buildRequest()` | **Formulaire → API** : recolle l'indicatif, transforme `taxValues` en liste en gardant **uniquement** les identifiants du pays choisi **et remplis** → format exact du `CompanyRequest` Java |
| `handleSubmit()` | Efface les erreurs → `createCompany` ou `updateCompany` → succès : retour à la liste ; échec : **reste sur la page** et affiche `errorMessage` + `fieldErrors` |

---

## 2.7 Parcours complet : modifier un email

1. Clic sur **Edit** → le routeur affiche `CompanyFormView` avec l'id 3.
2. `onMounted` : pays + entreprise 3 → `fillForm` remplit le formulaire.
3. L'admin change l'email → **Update Company**.
4. `buildRequest` → `updateCompany(3, …)` → `PUT /api/companies/3`.
5. Backend : validation, règles métier, enregistrement, historique (email ancien → nouveau).
6. Retour à la liste, qui recharge les entreprises.
7. Clic sur **History** → la modification apparaît en haut, avec la date et les deux valeurs.

**En cas d'erreur** (ex : email invalide) : le backend renvoie 400 + `fieldErrors` → le message s'affiche **sous le champ Email**, et l'admin reste sur le formulaire.

---

## 2.8 Les fonctions et syntaxes JavaScript à comprendre

### Fonctions sur les listes (tableaux)

| Syntaxe | Exemple dans le projet | Ce que ça fait |
|---|---|---|
| `.find(...)` | `countries.value.find(c => c.id === countryId)` | Renvoie le **premier** élément qui respecte la condition (ou `undefined` si aucun) |
| `.filter(...)` | `companies.value.filter(c => c.active)` | Renvoie une **nouvelle liste** avec seulement les éléments qui respectent la condition |
| `.map(...)` | `countries.value.map(c => c.name)` | Renvoie une **nouvelle liste** en transformant chaque élément (ici : pays → nom du pays) |
| `.length` | `companies.value.length` | Nombre d'éléments dans la liste |
| `.push(...)` | `taxIds.push({ taxIdTypeId, value })` | Ajoute un élément à la fin de la liste |
| `new Set(...)` + `Array.from(...)` | `Array.from(new Set(liste))` | Un `Set` ne garde **qu'un exemplaire** de chaque valeur : sert à enlever les doublons (ex : pays représentés), puis `Array.from` le retransforme en liste |

### Fonctions sur le texte

| Syntaxe | Exemple | Ce que ça fait |
|---|---|---|
| `.trim()` | `value.trim()` | Retire les espaces au début et à la fin |
| `.toLowerCase()` | `c.name.toLowerCase()` | Met en minuscules (recherche sans tenir compte des majuscules) |
| `.includes(...)` | `nom.includes(query)` | `true` si le texte contient le mot cherché |
| `.startsWith(...)` | `phone.startsWith('+261')` | `true` si le texte commence par… |
| `.slice(n)` | `phone.slice(4)` | Garde le texte **à partir** de la position n (sert à retirer l'indicatif) |
| `` `...${x}...` `` | `` `/companies/${id}` `` | **Texte avec variable** : `${id}` est remplacé par sa valeur (ex : `/companies/3`) |

### Syntaxes courtes

| Syntaxe | Exemple | Signification |
|---|---|---|
| `=>` (fonction fléchée) | `c => c.active` | Fonction courte : « pour chaque `c`, renvoie `c.active` » |
| `?.` | `selectedCountry.value?.phoneCode` | « Si `selectedCountry` existe, donne son indicatif ; sinon `undefined` » : évite une erreur quand aucun pays n'est choisi |
| `\|\|` (valeur par défaut) | `company.address \|\| ''` | « Prends `address`, ou une chaîne vide si elle est vide » |
| `!!` | `!!route.params.id` | Transforme une valeur en vrai/faux : `true` s'il y a un id, `false` sinon |
| `? :` (condition courte) | `company.active ? 'Disable' : 'Enable'` | « Si active, affiche Disable, sinon Enable » |
| `obj[cle]` | `form.value.taxValues[type.id]` | Accède à une valeur d'un objet avec une clé variable (ex : `taxValues[1]` = valeur du NIF) |

### Asynchrone et erreurs

| Syntaxe | Signification |
|---|---|
| `async` | La fonction contient des appels au serveur |
| `await` | **Attend** la réponse du serveur avant de passer à la ligne suivante |
| `try { … }` | On essaie d'exécuter le code |
| `catch (error) { … }` | Si une erreur arrive (ex : 400, 404, serveur arrêté), on l'attrape ici pour l'afficher |
| `finally { … }` | Exécuté **dans tous les cas**, réussite ou erreur (ex : `loading = false`) |

### Vue et Vue Router

| Syntaxe | Signification |
|---|---|
| `x.value` | Dans le script, on lit ou modifie une donnée `ref` avec `.value` (pas besoin dans le template) |
| `v-model="form.taxValues[type.id]"` | Relie chaque champ fiscal généré à sa case dans `taxValues` |
| `v-for="type in currentTaxIdTypes" :key="type.id"` | Répète le champ pour chaque type d'identifiant ; `:key` permet à Vue de distinguer chaque élément |
| `@submit.prevent` | À l'envoi du formulaire, appelle `handleSubmit` **sans recharger la page** |
| `@click.self` | Réagit seulement si on clique sur l'élément lui-même (le fond gris), pas sur son contenu (la fenêtre) |
| `:disabled="saving"` | Le bouton est désactivé tant que `saving` vaut `true` |
| `useRoute().params.id` | Lit l'id dans l'adresse (`/companies/3/edit` → `3`) |
| `router.push('/companies')` | Change de page par le code (retour à la liste après enregistrement) |
| `import.meta.env.VITE_API_URL` | Lit la variable du fichier `.env` |


---

## Pagination (dans le navigateur)

La liste affichée est **paginée** : 10 lignes par page, avec le composant commun `components/Pagination.vue` (« Showing 11–20 of 43 », *Previous* / *Next*, numéros de page).

| Élément | Comportement |
|---|---|
| `PAGE_SIZE`, `currentPage` | taille de la page et page courante |
| `pagedCompanies` | `filteredCompanies.slice(...)` : la page courante de la **liste filtrée** ; utilisée par le `v-for` |
| Recherche ou filtre modifié (et *Reset*) | retour à la **page 1** (`watch` sur les filtres) |
| La liste rétrécit (désactivation, archivage…) | dernière page existante (`watch` sur la longueur de la liste filtrée) |
| KPI, compteurs, messages « aucun résultat » | calculés sur **toute la liste filtrée**, pas sur la page |

**Pourquoi dans le frontend ?** Les volumes de l'entreprise restent faibles : la liste complète est chargée une fois, et la recherche, les filtres, les indicateurs et l'export restent instantanés. Avec de très gros volumes, l'évolution serait une pagination côté serveur (Spring Data `Pageable`, filtres en paramètres).

## 2.9 Questions possibles du jury

**Pourquoi les champs fiscaux ne sont-ils pas écrits dans le formulaire ?** Ils viennent de la base (`/api/countries`). Ajouter un type d'identifiant pour un pays ne demande qu'une migration : le formulaire s'adapte tout seul.

**Pourquoi transformer les données dans `fillForm` et `buildRequest` ?** Le format pratique pour un formulaire (objet `taxValues`, téléphone sans indicatif) n'est pas le format attendu par l'API (liste `taxIds`, téléphone complet). Ces deux fonctions font la conversion dans les deux sens.

**Pourquoi le filtrage se fait dans le navigateur ?** Le nombre d'entreprises est faible : filtrer localement est instantané et évite des appels au serveur.

**Comment l'historique est-il rendu lisible ?** Le backend enregistre des noms techniques ; la page fournit au composant des libellés (`taxId_1` → NIF) et une fonction de mise en forme (id → nom du pays).

**Pourquoi un composant `HistoryTable` ?** Pour écrire l'affichage de l'historique une seule fois et le réutiliser dans tous les modules.

**Pourquoi une fenêtre d'alerte avant de désactiver une entreprise ?** La désactivation a des conséquences sur d'autres éléments (formateurs, formations, sessions) : l'admin les voit avant de confirmer.

**D'où viennent les informations de la fenêtre ?** Du backend (`GET /companies/{id}/deactivation-impact`). La page ne calcule rien elle-même : la règle du blocage existe une seule fois, dans `CompanyService`.

**Si le frontend affiche « possible », la désactivation peut-elle quand même échouer ?** Oui : le backend revérifie au moment de la désactivation, et la fenêtre affiche alors son message.
