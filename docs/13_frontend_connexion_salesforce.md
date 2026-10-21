# 13. Frontend – Connexion et protection des pages

## 13.1 Objectif

- Une **page de connexion** avec le bouton « Sign in with Salesforce ».
- Les **pages protégées** : sans connexion, on est renvoyé vers `/login`.
- Le **nom de l'admin** et le bouton **Logout** dans le menu.

## 13.2 Fichiers

| Fichier | Action |
|---|---|
| `services/api.js` | `withCredentials: true` + intercepteur 401 → `/login` |
| `services/authService.js` | **créé** : `getCurrentAdmin`, `logout`, `loginUrl` ; l'admin connecté gardé en mémoire (simple `ref`, pas de Pinia) |
| `views/LoginView.vue` | **créé** : page plein écran, sans menu |
| `router/index.js` | route `/login` publique + vérification avant chaque page (`beforeEach`) |
| `components/layout/Sidebar.vue` | le bloc « Admin User » affiche le vrai admin + **Logout** |

## 13.3 `api.js`

| Ajout | Rôle |
|---|---|
| `withCredentials: true` | le navigateur envoie le cookie de session `JSESSIONID` à chaque appel |
| intercepteur de réponse | sur **401** : renvoi vers `/login` (sauf si on y est déjà, et sauf pour `/auth/me`, géré par le router) |

## 13.4 La page de connexion

| Élément | Comportement |
|---|---|
| Bouton « Sign in with Salesforce » | navigation **pleine page** vers `http://localhost:8080/oauth2/authorization/salesforce` (`loginUrl()`), pas d'appel axios : la connexion se fait par des redirections |
| `?error=not_admin` | « Your Salesforce account is not an administrator of this LMS. » |
| `?error` | « Sign-in with Salesforce failed. Please try again. » |

## 13.5 Le router

| Règle | Comportement |
|---|---|
| `/login` (`meta.public`) | accessible sans connexion ; si déjà connecté → `/dashboard` |
| Toute autre page | vérification de l'admin **une seule fois** par chargement de l'application (`/api/auth/me`) ; 401 → `/login` |

## 13.6 Le menu

Le bas du menu (`Sidebar.vue`) affiche les **initiales**, le **prénom et le nom** de l'admin connecté, et un bouton **Logout** (`POST /api/auth/logout`, mémoire vidée, retour à `/login`).

L'historique (`HistoryTable`) affichait déjà la colonne « By » : elle contient maintenant le nom de l'admin.

## 13.7 Les deux niveaux de protection

| Niveau | Rôle |
|---|---|
| **Backend** (Spring Security) | **la vraie sécurité** : sans session, aucune donnée |
| **Frontend** (router) | le **confort** : on ne voit pas une page vide ou pleine d'erreurs |

Même en contournant le frontend, on n'obtient aucune donnée : c'est le backend qui décide.

## 13.8 Tests

| Action (fenêtre privée) | Attendu |
|---|---|
| `http://localhost:5173/companies` sans connexion | redirection vers `/login` |
| Sign in with Salesforce | tableau de bord, nom dans le menu |
| Rafraîchir la page | toujours connecté |
| Logout | page de connexion |

## 13.9 Questions possibles du jury

**Pourquoi une navigation pleine page pour se connecter ?** La connexion passe par des redirections entre le LMS et Salesforce : axios ne peut pas les suivre.

**Que se passe-t-il quand la session expire ?** Le prochain appel reçoit 401 et l'intercepteur renvoie vers la page de connexion.
