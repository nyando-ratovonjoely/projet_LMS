# Étape 17 – Gestion des administrateurs (backend)

Fonctionnalités : **liste**, **ajout à partir de l'email**, **désactivation**, **réactivation** des admins,
avec l'historique du contenu et l'historique des statuts. **Pas de suppression, pas de modification.**
La connexion refuse un admin **inactif**, et un admin désactivé pendant sa session est refusé **dès sa requête suivante**.

---

## 17.1 Les adresses

| Action | Adresse | Réponse |
|---|---|---|
| Liste | `GET /api/admins` | 200 : `AdminListDto[]` |
| Ajout | `POST /api/admins` `{ "email": "..." }` | 201 : l'id du nouvel admin |
| Désactivation | `PATCH /api/admins/{id}/deactivate` | 200 |
| Réactivation | `PATCH /api/admins/{id}/activate` | 200 |
| Historique du contenu | `GET /api/history/ADMIN/{id}` | 200 (adresse existante, générique) |
| Historique des statuts | `GET /api/history/ADMIN/{id}/timeline` | 200 (adresse existante) |

---

## 17.2 Base de données : `V11__admin_management.sql`

| Élément | Contenu |
|---|---|
| `admin_role` | table de référence (`id`, `code`, `label`) ; une seule ligne : `ADMIN` / « Administrator » |
| `admin.role_id` | `NOT NULL`, clé étrangère vers `admin_role` ; les admins existants reçoivent ADMIN |
| `admin_status_history` | `admin_id` (l'admin **concerné**), `activation_status_id`, `changed_by_admin_id` (l'**auteur**, null = système), `changed_at`, `comment` |
| Données | une ligne **ACTIVE** pour chaque admin existant, datée de sa création, sans auteur |
| `v_admin_current_status` | statut actuel = dernière ligne (`DISTINCT ON`, même modèle que V4) |

Fichiers répétables :
- `R__v_admin_list.sql` : la vue de la liste (id, prénom, nom, email, statut actuel, date d'ajout) ;
- `R__v_reference_data.sql` : nouveau type `adminRoles` (pour `referenceDataService.getId("adminRoles", "ADMIN")`).

**Pourquoi `changed_by_admin_id` ?** Dans les autres tables de statuts, `admin_id` veut dire « qui a fait le changement ».
Ici il y a deux admins : celui qui est changé (`admin_id`, comme `trainer_id`) et celui qui change (`changed_by_admin_id`).

**Le rôle** n'est utilisé par **aucune règle**, aucun formulaire, aucun affichage : il est rempli avec ADMIN à chaque création
(API et admin initial). Il prépare les évolutions (ex : un rôle « lecture seule »).

**Pas de suppression** : les 7 historiques ont `admin_id ... ON DELETE SET NULL`. Supprimer un admin effacerait l'auteur
de toutes ses actions. On désactive donc à la place.

---

## 17.3 Règles de gestion

| # | Action | Règle | Message (400 sauf mention) |
|---|---|---|---|
| 1 | Ajout | email obligatoire, valide, 150 caractères max (`@Valid`) | `fieldErrors.email` |
| 2 | Ajout | le prénom et le nom sont **déduits de l'email** (voir 17.4) ; sans point avant `@` : refus | champ `email` : « The email must be in the form firstname.lastname@… » |
| 3 | Ajout | email **unique**, quel que soit le statut de l'admin, majuscules ignorées ; enregistré en minuscules | champ `email` : « This email is already used by another administrator » |
| 4 | Ajout | rôle **ADMIN**, ligne **ACTIVE**, `logCreate` (prénom, nom, email ; pas le rôle) | — |
| 5 | Désactivation | l'admin n'est pas déjà inactif | « This administrator is already inactive » |
| 6 | Désactivation | ce n'est **pas l'admin connecté** | « You cannot deactivate your own account » |
| 7 | Désactivation | il reste **au moins un admin actif** (filet de sécurité) | « At least one administrator must remain active » |
| 8 | Réactivation | l'admin n'est pas déjà actif | « This administrator is already active » |
| 9 | Les deux | l'admin existe | 404 « Administrator not found (id n) » |
| 10 | Connexion | l'admin existe **et** est **ACTIVE** ; sinon même refus qu'un non-admin (`/login?error=not_admin`) | — |
| 11 | Chaque requête | l'utilisateur connecté est un admin **actif** ; sinon session fermée + **401** | — |

**Règle 7 :** elle ne peut pas se déclencher en pratique : celui qui désactive est actif (règle 11) et ne peut pas se
désactiver lui-même (règle 6). Elle reste comme filet de sécurité et est vérifiée par un test unitaire.

---

## 17.4 Le découpage du nom (`AdminService.splitName`)

Méthode à part (statique, testée seule) :
1. on prend la partie **avant `@`** ;
2. on la coupe sur les **points** (les morceaux vides sont ignorés : `jean..randria`) ;
3. **prénom** = premier morceau, **nom** = les autres, séparés par des espaces ;
4. chaque mot commence par une **majuscule** (y compris après un **tiret**, qui est gardé).

| Email | Prénom | Nom |
|---|---|---|
| `jean.randria@…` | Jean | Randria |
| `jean-paul.randria@…` | Jean-Paul | Randria |
| `marie.claire.rakoto@…` | Marie | Claire Rakoto |
| `JEAN.RANDRIA@…` | Jean | Randria |
| `jeanrandria@…` | erreur 400 (champ email) | |

---

## 17.5 Les classes

| Fichier | Rôle |
|---|---|
| `controller/AdminController` | les 4 adresses |
| `service/AdminService` | `getAll`, `create`, `saveNewAdmin` (partagée avec l'admin initial), `deactivate`, `activate`, `splitName` + règles privées `checkEmailIsFree`, `checkNotCurrentAdmin`, `checkAnotherActiveAdminRemains` |
| `dto/admin/AdminRequest(email)` | l'ajout (`@NotBlank`, `@Email`, `@Size(max = 150)`) |
| `dto/admin/AdminListDto` | une ligne de la liste (ni rôle ni mot de passe) |
| `entity/status/AdminStatusHistory` + repository | la table des statuts |
| `entity/view/AdminListView` + `AdminListViewRepository` | la vue de la liste (`countByStatusCode` pour la règle 7) |
| `entity/Admin` | nouveau champ `roleId` |
| `repository/AdminRepository` | `isActiveAdmin(email)` : **une seule requête** pour la connexion et chaque requête |
| `StatusHistoryService` | `changeAdminStatus`, `isAdminActive`, `getAdminStatusHistory` |
| `HistoryTimelineService` | accepte `ADMIN` (statuts « Deactivated / Reactivated », auteur = `changed_by_admin_id`) |
| `entity/enums/AuditedEntity` | nouvelle valeur `ADMIN` |

### La connexion
- **`AdminLoginSuccessHandler.isAdmin`** : `findByEmailIgnoreCase(email).isPresent() && isActiveAdmin(email)`.
  Un admin inactif est redirigé vers `/login?error=not_admin`, exactement comme un compte qui n'est pas admin.
- **`SecurityConfig`** : `.anyRequest().authenticated()` devient `.anyRequest().access(activeAdmin(...))`.
  À chaque requête protégée, on vérifie que l'email de la session est celui d'un admin actif.
  - pas connecté → 401 (comme avant) ;
  - connecté mais plus actif → `closeSessionAndReturn401()` : session supprimée + **401**, le frontend affiche `/login`.
  - Les adresses libres (`/oauth2/**`, `/login/**`, `/error`) et la déconnexion ne changent pas.
  - Coût : une petite requête SQL par appel (email indexé).
- **`InitialAdminCreator`** : passe par `AdminService.saveNewAdmin` (rôle ADMIN, `logCreate`, ligne ACTIVE, auteur = système).
  Comme avant, rien n'est fait si l'email existe déjà (un admin initial **désactivé** n'est donc pas réactivé au démarrage).

**Ce qui ne change pas :** `CurrentAdminService`, `GET /api/auth/me`, la déconnexion, la session de 30 minutes,
l'auteur affiché dans les historiques.

---

## 17.6 Limites connues

1. **L'email n'est pas vérifié dans Salesforce.** S'il ne correspond pas exactement au compte Salesforce de la personne,
   l'admin est créé mais ne pourra jamais se connecter. Comme il n'y a ni modification ni suppression : le désactiver
   et ajouter le bon email.
2. **Le nom est déduit de l'email** : un prénom composé écrit avec un point (`jean.paul.randria`) donne
   « Jean » / « Paul Randria ».
3. **Tous les admins ont les mêmes droits** : n'importe quel admin peut en ajouter ou en désactiver un autre.
4. **Pas de synchronisation** : si l'email change dans Salesforce, la personne ne peut plus se connecter (ajouter le nouvel email).

### Secours : réactiver un admin si plus personne ne peut se connecter
À lancer dans psql (backend arrêté ou non), en remplaçant l'email :
```sql
INSERT INTO admin_status_history (admin_id, activation_status_id, comment)
SELECT a.id, (SELECT id FROM activation_status WHERE code = 'ACTIVE'), 'Reactivated with SQL (rescue)'
FROM admin a WHERE LOWER(a.email) = LOWER('prenom.nom@spoonconsulting.com');
```
Ajouter un admin directement en SQL demande **deux** choses : `role_id` (obligatoire) et une ligne ACTIVE :
```sql
INSERT INTO admin (first_name, last_name, email, role_id)
VALUES ('Prenom', 'Nom', 'prenom.nom@spoonconsulting.com', (SELECT id FROM admin_role WHERE code = 'ADMIN'));
INSERT INTO admin_status_history (admin_id, activation_status_id, comment)
SELECT id, (SELECT id FROM activation_status WHERE code = 'ACTIVE'), 'Added with SQL (rescue)'
FROM admin WHERE email = 'prenom.nom@spoonconsulting.com';
```

---

## 17.7 Tests

**Unitaires (Mockito, sans base)** :
- `AdminServiceTest` (17 tests) : découpage du nom (un point, plusieurs points, tirets, majuscules, point vide ;
  sans point, point final, sans `@`), ajout accepté (email en minuscules, nom, rôle ADMIN, `logCreate`, ligne ACTIVE),
  email déjà utilisé, se désactiver soi-même, dernier admin actif, déjà inactif, déjà actif, désactivation et réactivation acceptées.
- `AdminLoginSuccessHandlerTest` : nouveau test « admin inactif refusé comme un non-admin ». Le test existant
  « admin accepté » a reçu **une ligne** (`isActiveAdmin` → `true`) : la règle « existe = admin » est justement celle qui change.

**Manuels** : `requests/admins.http` (ajout, erreurs, désactivation, réactivation, historique, 401).

**Scripts de démo** : `demo_data.sql` est compatible (il n'ajoute pas d'admin et prend le premier admin comme auteur) ;
`demo_reset.sql` garde maintenant l'historique de création des admins (`entity_name = 'ADMIN'`).

---

## 17.8 Questions possibles du jury

**Pourquoi ne pas supprimer un admin ?** Ses actions resteraient dans les historiques mais sans auteur (`ON DELETE SET NULL`) :
on perdrait « qui a fait quoi ». La désactivation garde tout, et elle est réversible.

**Comment un admin désactivé est-il mis dehors tout de suite ?** La règle d'accès de `SecurityConfig` vérifie à chaque requête
que l'admin est actif. S'il ne l'est plus, sa session est supprimée et il reçoit 401 : le frontend le renvoie à la connexion.

**Pourquoi un rôle qui ne sert à rien ?** Il prépare l'avenir (ex : un admin en lecture seule) sans changer la structure plus tard.
Aujourd'hui, tous les admins ont les mêmes droits.

**Pourquoi déduire le nom de l'email ?** L'admin ne saisit qu'un champ, et le format `prenom.nom@` est celui de l'entreprise.
La méthode est isolée et testée ; ses limites sont connues.
