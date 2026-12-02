# 1. Frontend – Création et initialisation

## 1.1 Rôle du frontend

Le frontend est l'interface du back-office admin. Il **affiche** les données et **envoie** les actions de l'admin au backend. Il ne parle **jamais** directement à la base : il passe toujours par l'API Spring Boot.

```
Navigateur (Vue.js, port 5173)  →  API Spring Boot (port 8080)  →  PostgreSQL (port 5432)
```

---

## 1.2 Technologies utilisées

| Outil | À quoi il sert | Pourquoi ce choix |
|---|---|---|
| **Vue 3** | Framework pour construire l'interface par composants | Simple à apprendre, réactif (l'écran se met à jour tout seul) |
| **Vite** | Lance le serveur de développement et construit l'application | Très rapide, standard avec Vue 3 |
| **Tailwind CSS** | Mise en forme avec des classes (`p-4`, `text-xs`…) | Pas de fichier CSS à écrire pour chaque page |
| **Vue Router** | Associe une adresse (`/companies`) à une page | Navigation sans recharger la page |
| **axios** | Fait les appels HTTP vers l'API | Transforme le JSON automatiquement, gère les erreurs simplement |
| ~~Pinia~~ | « Boîte » de données partagée entre pages | Utilisée pour les maquettes ; **retirée du projet** (étape 11) |

**Lancement :**
```powershell
cd lms-frontend
npm install      # installe les bibliothèques (une seule fois)
npm run dev      # lance l'application sur http://localhost:5173
```

---

## 1.3 Structure des dossiers

```
lms-frontend/
├── .env                      # adresse du backend (VITE_API_URL)
├── package.json              # liste des bibliothèques
└── src/
    ├── main.js               # point d'entrée : crée l'application Vue
    ├── App.vue               # composant racine
    ├── router/index.js       # adresses → pages (« / » et les adresses inconnues → /dashboard)
    ├── layouts/MainLayout.vue    # cadre commun (menu + contenu)
    ├── components/           # morceaux d'écran réutilisables (ex : HistoryTable.vue)
    ├── services/             # appels à l'API (une fonction par adresse)
    ├── views/                # les pages, rangées par module
    (plus de dossier data/ : toutes les données viennent de l'API)
```

---

## 1.4 Les notions Vue à connaître

| Notion | Exemple | Explication |
|---|---|---|
| Fichier `.vue` | `<script setup>` + `<template>` | Le script contient la logique, le template contient l'affichage |
| `ref` | `const companies = ref([])` | Donnée **réactive** : quand elle change, l'écran se met à jour. On lit/écrit sa valeur avec `.value` dans le script |
| `computed` | `const filtered = computed(() => ...)` | Valeur **calculée automatiquement** à partir d'autres données |
| `onMounted` | `onMounted(async () => {...})` | Code exécuté **au chargement** de la page (ex : charger les données) |
| `v-model` | `<input v-model="form.name">` | Relie un champ de saisie à une donnée, dans les deux sens |
| `v-if` / `v-for` | `v-for="c in companies"` | Afficher sous condition / répéter pour chaque élément |
| `@click` | `@click="openHistory(company)"` | Appeler une fonction au clic |
| `:attribut` | `:entity-id="company.id"` | Donner une valeur JavaScript à un attribut |
| `defineProps` | `defineProps({ entity: String })` | Les **paramètres** d'un composant réutilisable |
| `async` / `await` | `await getCompanies()` | Attendre la réponse du serveur avant de continuer |
| `try / catch / finally` | voir les pages | `try` = on essaie, `catch` = en cas d'erreur, `finally` = dans tous les cas |

---

## 1.5 Des maquettes à l'API

**Avant (maquettes) :** les pages lisaient des **fausses données** dans `data/*.js`, rangées dans une « boîte » **Pinia** partagée entre les pages. Aucun backend n'existait.

**Après (API) :** chaque page demande **directement** ses données à l'API, via un service.

| Élément | Rôle avant | Situation maintenant |
|---|---|---|
| `data/` | Fausses données pour dessiner les maquettes | Inutile : la vraie source est la base. Supprimé module par module |
| Pinia (`stores/`) | Partager les fausses données entre la liste et le formulaire | Inutile : chaque page recharge ses données depuis l'API |
| `services/` | n'existait pas | Contient tous les appels à l'API |

**État final :** tous les modules (entreprises, formateurs, formations, learning paths, sessions, dashboard) sont branchés sur l'API. Le quiz IA a été branché à l'étape 11 : `stores/formations.js` et `data/formations.js` ont été supprimés et **Pinia retiré** (`main.js`, `npm uninstall pinia`). La simulation de Salesforce (`data/internalEmployees.js`) a été supprimée à l'étape 14 : **plus aucune donnée en dur**. Depuis l'étape 13, `api.js` envoie le cookie de session (`withCredentials`) et renvoie vers `/login` sur une erreur 401.

**Règle :** une donnée métier (pays, codes MG/MU, identifiants fiscaux…) n'existe **qu'à un seul endroit : la base**. Le frontend ne l'écrit jamais en dur.

---

## 1.6 La connexion au backend

### `.env`
```
VITE_API_URL=http://localhost:8080/api
```
- L'adresse du backend est écrite **une seule fois**.
- Le préfixe `VITE_` est obligatoire : Vite ne donne accès qu'aux variables qui commencent ainsi.
- Le fichier n'est lu qu'au démarrage : après une modification, relancer `npm run dev`.

### `services/api.js`
```javascript
const api = axios.create({ baseURL: import.meta.env.VITE_API_URL, ... })
export function getErrorMessage(error) { ... }   // message d'erreur lisible
export function getFieldErrors(error) { ... }    // erreurs par champ
```
- **`api`** : axios préconfiguré. On écrit `api.get('/companies')` au lieu de l'adresse complète.
- **`getErrorMessage`** : lit le `message` renvoyé par le backend (ex : « Company not found (id 99) »). Si le serveur ne répond pas : « Unable to reach the server ». Tous les messages sont en anglais, comme l'interface.
- **`getFieldErrors`** : lit `fieldErrors` (ex : `{ email: "L'email n'est pas valide" }`).

Ces deux fonctions suffisent pour tout le projet, parce que le backend renvoie **toujours le même format d'erreur** (`ErrorResponse`).

### CORS
Le navigateur bloque par défaut les appels de `localhost:5173` vers `localhost:8080` (deux « origines » différentes). Le backend autorise explicitement le frontend grâce à `CorsConfig`.

---

## 1.7 Règles du projet frontend

1. **Page → service → API.** Une page n'appelle jamais axios directement.
2. **Un service = un domaine** (`companyService`, `referenceService`, `historyService`), **une fonction = une adresse de l'API**.
3. **Aucune donnée métier en dur** : tout vient de l'API.
4. **Les erreurs viennent du backend** et sont affichées telles quelles (message général + message sous chaque champ).
5. **Composants réutilisables** dans `components/` (ex : `HistoryTable.vue`, réutilisé pour chaque module).
6. **Code simple** : boucles `for` et fonctions courtes, commentaires en français.

---

## 1.8 Questions possibles du jury

**Pourquoi Vue 3 ?** Framework léger et réactif : on décrit l'affichage à partir des données, et l'écran se met à jour tout seul quand elles changent.

**Pourquoi un dossier `services/` ?** Pour séparer l'affichage (pages) des échanges avec le serveur (services), comme les couches du backend. Si une adresse de l'API change, on ne modifie qu'une fonction.

**Pourquoi avoir abandonné Pinia et `data/` ?** Ils servaient aux maquettes, sans backend. Maintenant la base est la seule source de vérité : chaque page charge ses données depuis l'API, il n'y a plus rien à partager en mémoire.

**Comment le frontend affiche-t-il les erreurs ?** Le backend renvoie toujours le même format JSON d'erreur ; `getErrorMessage` et `getFieldErrors` le lisent, et la page affiche le message au bon endroit.

**Pourquoi un fichier `.env` ?** Pour ne pas écrire l'adresse du backend dans le code : elle change entre le développement et la production.

---

**Composant commun ajouté ensuite :** `components/Pagination.vue` (propriétés `page`, `pageSize`, `total`, événement `update:page`, utilisé avec `v-model:page`). Il pagine les 5 listes dans le navigateur (10 lignes, 9 cartes pour le catalogue) et fait remonter en haut le conteneur qui défile dans `MainLayout`. Voir les documents frontend des entreprises, formateurs, catalogue, learning paths et sessions.
