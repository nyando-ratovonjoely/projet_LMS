# 13. Backend – Connexion de l'admin avec Salesforce

## 13.1 Objectif

- L'admin se connecte **avec son compte Salesforce** (« Sign in with Salesforce ») : le LMS ne stocke **aucun mot de passe**.
- Seuls les **admins enregistrés** dans la table `admin` peuvent entrer.
- **Toute l'API est protégée** : sans session, elle répond **401**.
- `admin_id` est enfin **rempli** dans les deux historiques : on sait **qui** a fait chaque action.

## 13.2 Le principe : OAuth 2.0 + OpenID Connect, avec PKCE

```
1. Le frontend envoie l'admin sur /oauth2/authorization/salesforce
2. Spring Security le redirige vers la page de connexion de l'organisation Salesforce
3. L'admin s'identifie chez Salesforce (Username + mot de passe), puis autorise « Spoon LMS »
4. Salesforce renvoie vers /login/oauth2/code/salesforce avec un code temporaire
5. Le backend échange le code contre les jetons (dont le jeton d'identité, signé)
6. Le backend lit l'email dans le jeton d'identité et vérifie qu'il est dans la table admin
   → oui : session ouverte, retour sur le frontend
   → non : session supprimée, retour sur /login?error=not_admin
```

| Notion | Explication |
|---|---|
| **OAuth 2.0 – Authorization Code** | l'utilisateur s'identifie chez le fournisseur ; l'application reçoit un **code**, qu'elle échange côté serveur contre des jetons |
| **OpenID Connect** | ajoute un **jeton d'identité** (*ID token*) : qui est la personne (nom, email) |
| **Signature du jeton** | le jeton est signé par Salesforce ; Spring vérifie la signature avec les clés publiques (`jwk-set-uri`) : un jeton modifié est refusé |
| **PKCE** | un code secret à usage unique, envoyé au début et redonné à la fin : empêche l'utilisation d'un code intercepté. **Exigé** par l'application Salesforce, activé côté Spring |
| **Username / Email** | on se connecte à Salesforce avec le *Username* ; le LMS compare l'**Email** du jeton avec la table `admin` |
| **Organisation utilisée** | celle de l'adresse *My Domain* configurée (le Playground), jamais celle de l'entreprise, même avec le même email |

**Ce que le LMS ne voit jamais :** le mot de passe Salesforce.

## 13.3 La configuration de Salesforce

Une seule application déclarée, **External Client App « Spoon LMS »**, sert à la connexion (Authorization Code) **et** à la lecture des employés (Client Credentials, étape 14).

| Réglage | Valeur |
|---|---|
| Callback URL | `http://localhost:8080/login/oauth2/code/salesforce` |
| OAuth Scopes | `api`, `openid`, *id, profile, email, address, phone* |
| Client Credentials Flow | activé, **Run As** = l'utilisateur administrateur |
| Require secret | oui (client confidentiel) |
| PKCE | **obligatoire** (non modifiable) |
| Permitted Users | *All users may self-authorize* |

## 13.4 La configuration du LMS

### Les secrets : `config/secrets.yaml` (hors Git)

```yaml
lms:
  salesforce:
    domain: https://VOTRE-ORG.my.salesforce.com
    client-id: ...
    client-secret: ...
  security:
    initial-admin:
      email: ...
      first-name: ...
      last-name: ...
```

| Élément | Rôle |
|---|---|
| `spring.config.import: optional:file:./config/secrets.yaml` | Spring lit aussi ce fichier ; ses valeurs remplacent les valeurs vides d'`application.yaml` |
| `.gitignore` | `config/secrets.yaml` n'est **jamais** envoyé sur Git |
| `config/secrets.example.yaml` | modèle versionné, **sans** vraies valeurs |

### Le client OAuth2 : `application.yaml`

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          salesforce:
            client-id: ${lms.salesforce.client-id}
            client-secret: ${lms.salesforce.client-secret}
            client-authentication-method: client_secret_post
            authorization-grant-type: authorization_code
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
            scope: openid, profile, email
        provider:
          salesforce:
            authorization-uri: ${lms.salesforce.domain}/services/oauth2/authorize
            token-uri: ${lms.salesforce.domain}/services/oauth2/token
            user-info-uri: ${lms.salesforce.domain}/services/oauth2/userinfo
            jwk-set-uri: ${lms.salesforce.domain}/id/keys
            user-name-attribute: email
lms:
  frontend-url: http://localhost:5173
```

| Choix | Pourquoi |
|---|---|
| `${lms.salesforce.…}` | l'identifiant et le secret ne sont écrits qu'**une fois** (dans `secrets.yaml`) |
| adresses **explicites** (pas d'`issuer-uri`) | évite les problèmes de correspondance d'émetteur avec l'adresse *My Domain* |
| `client_secret_post` | le secret est envoyé dans le corps de la requête, comme Salesforce l'attend |

**Dépendance :** `spring-boot-starter-security-oauth2-client` (nom du starter en Spring Boot 4 ; il inclut Spring Security).

## 13.5 Les classes

| Classe | Rôle |
|---|---|
| `config/SecurityConfig` | une seule chaîne de sécurité : CORS, CSRF désactivé (justifié), adresses de connexion ouvertes, **tout le reste authentifié**, 401 sans session, `oauth2Login` **avec PKCE**, déconnexion `POST /api/auth/logout` (200) |
| `security/AdminLoginSuccessHandler` | après la connexion : email dans la table `admin` → frontend ; sinon session invalidée → `/login?error=not_admin` |
| `security/CurrentAdminService` | « qui est connecté ? » : lit l'email dans le contexte de sécurité, renvoie l'admin (ou rien) ; ne dépend que d'`AdminRepository` (pas de dépendance circulaire) |
| `security/InitialAdminCreator` | au démarrage, crée l'admin défini dans `secrets.yaml` s'il n'existe pas (une base neuve a toujours un premier admin, sans email dans Git) |
| `controller/AuthController` | `GET /api/auth/me` → `{ id, firstName, lastName, email }` |
| `entity/Admin`, `repository/AdminRepository` | la table `admin` (`findByEmailIgnoreCase`, et depuis V11 `isActiveAdmin` : voir l'étape 17) |
| `config/CorsConfig` | + `allowCredentials(true)` : le navigateur envoie le cookie de session |
| `AuditService`, `StatusHistoryService` | `admin_id` = `currentAdminService.getCurrentAdminId()` au lieu de `null` |

**Migration V7 :** `ALTER TABLE admin ALTER COLUMN password DROP NOT NULL;` — le LMS ne stocke plus de mot de passe (colonne gardée, aucune donnée supprimée).

## 13.6 La session et la protection

| Élément | Comportement |
|---|---|
| Après la connexion | Spring garde l'admin en mémoire et envoie un cookie **`JSESSIONID`** |
| À chaque appel | le navigateur renvoie le cookie (`withCredentials` côté frontend) |
| Sans session | **401** (jamais de redirection HTML) |
| Expiration | 30 minutes sans activité (valeur par défaut) |
| Ouvert sans connexion | `/oauth2/**`, `/login/**`, `/error` |
| PDF (`/api/files/**`) | protégés ; le nouvel onglet fonctionne car le navigateur envoie le cookie (frontend et backend sur le même site `localhost`). L'en-tête par défaut `X-Frame-Options: DENY` interdit de les afficher dans un cadre : l'aperçu dans la page a donc été retiré (étape 12) |

**CSRF désactivé :** l'API n'est appelée que par notre frontend, et le cookie de session n'est envoyé que depuis le même site (*SameSite*). En production, on activerait un jeton CSRF.

## 13.7 Les limites de Salesforce

| Limite | Pour le projet |
|---|---|
| Connexions | pas de limite gênante ; verrouillage temporaire après plusieurs mots de passe faux |
| Appels à l'API | environ 15 000 par 24 h pour une organisation de développement : largement suffisant |
| Organisation inactive | peut être désactivée après une longue période sans connexion |

## 13.8 Tests

**Tests unitaires :** `AdminLoginSuccessHandlerTest` (un admin → frontend ; un inconnu → `not_admin` et session invalidée). Les tests des services ne sont pas concernés (ils remplacent `AuditService` et `StatusHistoryService` par des mocks).

**Tests manuels (fenêtre privée) :** page de connexion → Salesforce → tableau de bord ; nom de l'admin dans le menu ; « By » dans l'historique ; ouverture d'un PDF (nouvel onglet) ; Logout → `/api/companies` répond 401 ; email absent de la table `admin` → *not an administrator*.

**Fichiers `.http` :** chaque requête envoie `Cookie: JSESSIONID={{session}}` ; la valeur se copie dans le navigateur (F12 → Application → Cookies) et change à chaque redémarrage du backend.

## 13.9 Problèmes rencontrés

| Problème | Cause | Solution |
|---|---|---|
| « not an administrator » dès la première connexion | table `admin` vide : l'admin initial n'avait pas été créé | ajout de l'admin (email **exact** du User Salesforce), vérification de `secrets.yaml` |
| Confusion Username / Email | Salesforce se connecte avec le *Username*, le LMS compare l'*Email* | documenté ; l'email de la table `admin` = champ *Email* du User |
| Session de l'entreprise dans le navigateur | même navigateur que le Salesforce de l'entreprise | tests en **fenêtre privée** ; adresse *My Domain* (jamais `login.salesforce.com`) |

## 13.10 Questions possibles du jury

**Pourquoi Salesforce pour la connexion ?** Les employés de Spoon Consulting ont tous un compte Salesforce : pas de nouveau mot de passe, et l'entreprise contrôle les accès à un seul endroit.

**Comment le LMS sait-il qui est connecté ?** Par le jeton d'identité, signé par Salesforce, dont il vérifie la signature. Il lit l'email et le compare à la table `admin`.

**Tout employé Salesforce peut-il entrer ?** Non : seuls les emails de la table `admin`.

**Pourquoi PKCE ?** Il empêche qu'un code de connexion intercepté soit réutilisé ; c'est la pratique recommandée.

**Où sont les secrets ?** Dans un fichier exclu de Git, avec un modèle versionné ; en production, dans les variables du serveur ou un coffre-fort de secrets.
