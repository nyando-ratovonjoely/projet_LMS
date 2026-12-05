# 14. Backend – Formateurs internes avec Salesforce

## 14.1 Objectif

Les **formateurs internes** sont des **employés de Spoon Consulting**, lus dans **Salesforce** (objet `User`). L'admin **choisit un employé** et indique sa **spécialité** ; le LMS crée le formateur **INTERNAL** avec les informations de Salesforce. La simulation `data/internalEmployees.js` a été supprimée.

| Adresse | Rôle | Réponse |
|---|---|---|
| `GET /api/trainers/internal/candidates` | employés actifs de Salesforce **pas encore formateurs** | 200 |
| `POST /api/trainers/internal` | créer un formateur interne `{ salesforceEmployeeId, specialty }` | 201 |
| `PUT /api/trainers/{id}/internal` | modifier sa **spécialité** `{ specialty }` | 200 |
| ~~`GET /api/salesforce/employees`~~ | adresse de test, **supprimée** | — |

## 14.2 Les données dans Salesforce

| Choix | Pourquoi |
|---|---|
| Les employés sont des **Users** (pas des Contacts) | dans une vraie organisation, chaque employé a son compte Salesforce |
| Un employé = un User **actif** avec un **numéro d'employé** | le numéro (`EmployeeNumber`) écarte les utilisateurs techniques créés par Salesforce, quel que soit le type de licence |
| Aucun champ personnalisé | les champs standard suffisent |
| 5 employés actifs (4 pays, licences Salesforce, Salesforce Platform, Chatter Free) + 1 désactivé | données réalistes ; le désactivé vérifie qu'un employé parti n'est pas proposé |

| Colonne de `trainer` | Champ du User Salesforce |
|---|---|
| `salesforce_employee_id` | `Id` (18 caractères, ne change jamais) |
| `first_name`, `last_name` | `FirstName`, `LastName` |
| `email` | `Email` (en minuscules) |
| `phone` | `Phone`, ou `MobilePhone` si vide |
| `country_id` | `Country` → recherche du pays **par son nom** dans la table `country` |
| `specialty` | choisie dans le LMS (pré-remplie avec `Title`) |
| `company_id` | vide |

## 14.3 Le module `salesforce/`

```
salesforce/
 ├── SalesforceEmployee     (un employé, tel que le LMS le voit)
 ├── SalesforceClient       (interface : findActiveEmployees, findActiveEmployee)
 └── SalesforceApiClient    (implémentation : jeton + requête SOQL)
```

**1. Le jeton (OAuth 2.0, flux Client Credentials) :** le **serveur** du LMS s'identifie lui-même, sans utilisateur connecté :
```
POST {domain}/services/oauth2/token
grant_type=client_credentials & client_id=… & client_secret=…
→ { access_token, instance_url }
```
Salesforce agit avec les droits de l'utilisateur **Run As** choisi dans l'application (en production : un utilisateur d'intégration dédié, avec le seul droit de lire les Users).

**2. La requête SOQL :**
```sql
SELECT Id, EmployeeNumber, FirstName, LastName, Email, Phone, MobilePhone, Title, Department, Country
FROM User WHERE IsActive = true AND EmployeeNumber != null
```
envoyée à `{instance_url}/services/data/v62.0/query?q=…`, avec l'en-tête `Authorization: Bearer <jeton>`.

| Point | Explication |
|---|---|
| `@JsonProperty("FirstName")` | Salesforce écrit ses champs avec une majuscule |
| Protection contre l'**injection SOQL** | l'Id inséré dans la requête doit avoir le format d'un Id Salesforce (lettres et chiffres, 15 à 18) |
| Un jeton par appel | simple et suffisant pour un back-office (amélioration : le garder en mémoire tant qu'il est valide) |
| Erreurs | message simple pour l'utilisateur, détail de Salesforce dans le journal |
| Interface | même principe que l'IA : le reste du LMS ne connaît que `SalesforceClient` ; testable avec Mockito |

**Un test à la main d'abord :** le jeton et la requête ont été testés dans PowerShell avant d'écrire le code Java.

## 14.4 Les règles de gestion

| Règle | Message |
|---|---|
| L'employé est **relu dans Salesforce** avant la création (on ne fait jamais confiance aux données du navigateur) ; il doit exister et être actif | « This employee was not found in Salesforce or is no longer active » |
| Un employé ne devient formateur **qu'une fois** | « This employee is already registered as a trainer » |
| L'employé a un **email** | « This employee has no email in Salesforce » |
| L'email n'est pas déjà utilisé par un autre formateur | « This email is already used by another trainer » |
| Le **pays** existe dans le LMS (par son nom) | « The country "X" of this employee does not exist in the LMS » |
| Seule la **spécialité** d'un interne se modifie dans le LMS | « Only an internal trainer can be updated here » |
| Un interne ne passe pas par la modification des externes | « Internal trainers are managed in Salesforce: only their specialty can be changed » |

La liste des candidats exclut les employés déjà formateurs, **actifs ou non** (une seule requête : tous les `salesforce_employee_id` déjà utilisés).

**Garantie en base (migration V8) :** un index **unique** sur `salesforce_employee_id` rend impossible un doublon, même avec deux clics simultanés ; PostgreSQL accepte plusieurs valeurs vides (les externes).

## 14.5 Le service

| Méthode | Rôle |
|---|---|
| `getInternalCandidates()` | employés Salesforce − employés déjà formateurs |
| `createInternal(request)` | relecture Salesforce → règles → formateur INTERNAL → statut **ACTIVE** → historique **Create** |
| `updateInternal(id, request)` | vérifie que c'est un interne → spécialité → historique **Update** |

Réutilisation de l'existant : `checkEmailIsFree`, `snapshot` (qui contient maintenant `salesforceEmployeeId`), `changeTrainerStatus`. La désactivation, la réactivation et l'affectation aux formations et aux sessions fonctionnent **sans changement** (elles ne dépendent pas du type).

**Données copiées :** les informations sont copiées au moment de l'import ; un changement fait ensuite dans Salesforce n'est pas repris automatiquement (évolution possible : bouton « Refresh from Salesforce »).

**Anciens internes de test** (créés en SQL avant l'intégration, sans Id Salesforce) : conservés et désactivés.

## 14.6 Tests

**`TrainerServiceTest`** (Mockito ; Salesforce simulé) : employé déjà formateur refusé ; pays inconnu refusé ; email déjà utilisé refusé ; création réussie (INTERNAL, email en minuscules, sans entreprise, Id Salesforce, statut ACTIVE, `ArgumentCaptor`) ; un externe refusé par l'adresse des internes.

**`requests/trainers.http`** (I1 à I7) : candidats, création (201), deuxième import (400), spécialité vide (400), modification de la spécialité, externe via l'adresse des internes (400), historique.

## 14.7 Questions possibles du jury

**Pourquoi relire l'employé dans Salesforce au lieu d'utiliser ce qu'envoie le formulaire ?** Le navigateur peut être modifié : seule la source officielle (Salesforce) fait foi.

**Pourquoi deux façons d'obtenir un jeton ?** La connexion de l'admin utilise *Authorization Code* (une personne s'identifie) ; la lecture des employés utilise *Client Credentials* (le serveur s'identifie lui-même).

**Et si Salesforce est indisponible ?** Un message clair s'affiche, avec un bouton Retry ; rien n'est enregistré.

**Pourquoi ne pas réactiver automatiquement un formateur dont le compte Salesforce revient ?** Désactiver protège le LMS (la personne
a quitté Spoon) ; réactiver est une décision de l'admin (est-il toujours formateur ? sur quelles formations ?). Voir 14.8.

---

## 14.8 Synchronisation avec Salesforce

Les informations d'un formateur interne étaient copiées une seule fois, à l'import. La synchronisation les tient à jour, et
désactive ceux qui ont quitté Spoon. L'import ne change pas.

| Élément | Contenu |
|---|---|
| Bouton | `POST /api/trainers/sync-salesforce` → `SyncResultDto` (auteur des changements : l'admin connecté) |
| Tâche de nuit | `TrainerSyncScheduler` : `@Scheduled(cron = "${lms.salesforce.sync.cron}")` (00:15), ne fait rien si `lms.salesforce.sync.enabled` est `false` ; résumé dans le journal (`log.info` + un `log.warn` par formateur à traiter) ; une erreur est journalisée sans planter l'application |
| Service | `TrainerSyncService.synchronize(automatic)` : le bouton et la tâche appellent la même méthode |

**Déroulement de `synchronize`** :
1. `salesforceClient.findActiveEmployees()` est lu **une seule fois**. Salesforce indisponible : la `BusinessException` remonte, rien n'est
   modifié (le bouton affiche le message habituel). **Sécurité** : une liste **vide** (requête mal configurée…) désactiverait tous les
   formateurs internes ; elle est donc refusée (« Salesforce returned no active employee: nothing was changed »).
2. Pour chaque formateur interne (`findBySalesforceEmployeeIdIsNotNull`) :
   - **déjà inactif** → compté dans « skipped (inactive) », **jamais réactivé** ni modifié ;
   - **présent** dans Salesforce → `TrainerService.updateFromSalesforce` : prénom, nom, email (minuscules), téléphone (30 caractères),
     pays ; photo avant / après, `logUpdate` seulement si quelque chose a changé. **La spécialité n'est jamais touchée.**
     Email vide dans Salesforce, ou déjà utilisé par un autre formateur → rien n'est modifié, formateur « à traiter ».
     Pays absent ou inconnu du LMS → le pays actuel est gardé (les autres champs sont mis à jour) ;
   - **absent** (compte inactif, supprimé, ou sans numéro d'employé) → `TrainerService.deactivateFromSalesforce` : **même règle que la
     désactivation manuelle** (`leadsSessionSoon`, puis `deactivateAndUnassign`). Bloqué par une session dans les 2 jours → il **reste actif**,
     « à traiter » avec la raison.
3. Le résumé : `checked`, `updated`, `deactivated`, `unchanged`, `skippedInactive` et `toHandle` (`{ trainerId, name, reason }`).

**Une transaction par formateur** : `synchronize` n'est pas `@Transactional` ; `updateFromSalesforce` et `deactivateFromSalesforce` sont
`@Transactional(propagation = REQUIRES_NEW)` et appartiennent à un **autre** service (`TrainerService`) : Spring ouvre donc une transaction
par appel. Une erreur sur un formateur est notée (une erreur inattendue est écrite dans le journal) et n'annule pas les autres.

**Le commentaire de la désactivation** : la ligne de statut INACTIVE reçoit « **Automatic sync (Salesforce)** » la nuit, et
« **Salesforce sync** » avec le bouton (`StatusHistoryService.changeTrainerStatus(id, code, comment)`, nouvelle variante ; l'ancienne ne change pas).
Le commentaire n'est écrit **que là**.

**Limite connue** : la synchronisation de nuit n'a pas d'admin connecté. Ses changements (mises à jour, désactivations, retraits des formations
et des sessions) sont enregistrés **sans auteur**, et s'affichent « **—** » dans les historiques et le journal d'activité, comme les autres lignes
sans auteur. Avec le bouton, l'auteur est l'admin.

**Tests** : `TrainerSyncTest` (12 tests, `SalesforceClient` simulé, vrai `TrainerService`) : un champ mis à jour, aucun changement, spécialité jamais
modifiée, pays inconnu gardé, email en conflit, absent désactivé (commentaire de nuit), commentaire du bouton, bloqué par une session proche,
inactif jamais réactivé, Salesforce indisponible, liste vide, erreur sur un formateur sans effet sur les autres. Aucun test existant n'a changé.
Requêtes : S1 et S2 de `trainers.http`.
