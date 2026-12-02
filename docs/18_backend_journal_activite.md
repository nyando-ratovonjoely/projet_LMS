# Étape 18 – Journal d'activité global (backend)

Une page en **lecture seule** qui répond à la question : « Qu'a fait l'équipe Learning, et quand ? ».
Elle réunit **les deux historiques** (contenu et statuts) de **tous** les éléments, de la plus récente action à la plus ancienne.
Aucune donnée n'est modifiée ; les fenêtres History des listes ne changent pas.

---

## 18.1 L'adresse

`GET /api/activity-log` — tous les paramètres sont facultatifs :

| Paramètre | Valeurs | Par défaut |
|---|---|---|
| `admin` | id d'un admin, ou `SYSTEM` (passages automatiques seulement) | tous |
| `entityType` | `COMPANY`, `TRAINER`, `TRAINING`, `LEARNING_PATH`, `TRAINING_SESSION`, `QUIZ`, `ADMIN` | tous |
| `action` | `CREATED`, `UPDATED`, `STATUS` | toutes |
| `from`, `to` | dates `AAAA-MM-JJ`, **incluses** | les **7 derniers jours** (aujourd'hui compris) |
| `search` | texte cherché dans le nom de l'élément (majuscules ignorées) | aucun |
| `page`, `size` | page à partir de 1 ; taille entre 1 et 100 | 1 et 20 |

Réponse : `ActivityLogPageDto { items, page, size, total, from, to }`. `from` et `to` sont la période **réellement utilisée** :
le frontend les affiche, la règle des 7 jours n'est donc écrite qu'une fois (dans le backend).

Chaque ligne (`ActivityLogEntryDto`) : `occurredAt`, `author`, `system`, `entityType`, `entityId`, `entityName`, `linkId`,
`actionKind`, `action`, `detail`.

---

## 18.2 La vue `v_activity_log` (`R__v_activity_log.sql`)

La réunion des historiques et le nom de l'élément sont calculés par **une vue SQL**, comme les autres listes.
`v_admin_action_history` n'est **pas** réutilisée ni modifiée : elle a une ligne **par champ** (avec les anciennes et nouvelles
valeurs) et sert aux fenêtres History.

| Partie | Contenu |
|---|---|
| `content` | une ligne **par action** de `admin_action_history` : `Created` ou `Updated` ; pour une modification, le **nom** des champs modifiés (`string_agg`, triés), jamais les valeurs |
| `status_rows` | les **7** historiques des statuts (entreprises, formateurs, formations, parcours, sessions, quiz, admins), mis au même format avec `UNION ALL` ; pour les admins, l'auteur est `changed_by_admin_id` |
| `status_changes` | le statut précédent du même élément avec `LAG()` ; **le premier statut est ignoré** (il fait doublon avec `Created`), comme dans les fenêtres History |
| `activity` | `UNION ALL` du contenu et des changements de statut ; l'action d'un statut est « **Ancien → Nouveau** » (ex : « Active → Inactive »), le détail est son commentaire (motif d'annulation, « Automatic update (dates) »…) |
| Résultat | + le nom de l'auteur, le **nom de l'élément** (`LEFT JOIN`) et `link_id` |

**Nom de l'élément :**

| Élément | Nom |
|---|---|
| Entreprise | nom |
| Formateur | prénom + nom |
| Formation | titre |
| Learning path | nom |
| Session | titre de la formation + dates, ex : « Flow Fundamentals (30 Nov 2026 – 01 Dec 2026) » |
| Quiz | titre de la formation |
| Admin | email |

`link_id` = l'id de la formation pour une session ou un quiz (pour le lien du frontend), sinon l'id de l'élément.
Un élément qui n'existe plus a un nom vide (affiché « — »).

---

## 18.3 Le service `ActivityLogService`

| Règle | Où |
|---|---|
| Période par défaut : 7 derniers jours ; une seule date donnée → l'autre est complétée | `search` |
| `from` après `to` → 400 « The start date must be on or before the end date » | `checkPeriod` |
| Valeur de filtre inconnue → 400 (« Invalid element type… », « Invalid action type… », « Invalid administrator filter… ») | `entityTypeOf`, `actionKindOf`, `adminIdOf` |
| Taille de page entre 1 et 100 (20 par défaut) ; page 1 à l'écran = page 0 pour Spring | `pageSizeOf`, `search` |
| Tri : date décroissante, puis `row_key` (ordre stable) | `search` |
| **Auteur** : nom de l'admin ; sinon « **System** » pour un **passage automatique** ; sinon « **—** » | `authorOf`, `isAutomatic` |

**Passage automatique** = pas d'auteur **et** le commentaire `TrainingSessionService.AUTOMATIC_COMMENT` (« Automatic update (dates) »).
La règle est en Java, avec la constante existante (le texte n'est pas recopié en SQL). Une autre ligne sans auteur
(ex : action faite avant la connexion Salesforce, étape 13) s'affiche « — », comme dans les fenêtres History.
Le filtre `admin=SYSTEM` ne renvoie **que** les passages automatiques.

La date du jour est passée en paramètre (`search(query, today)`) : la période par défaut se teste sans attendre.

### Le repository
`ActivityLogViewRepository.search(...)` : **une** requête JPQL ; un filtre `null` (ou `''` pour la recherche) est ignoré
grâce à `(:x IS NULL OR v.x = :x)`. `Pageable` ajoute le tri, `LIMIT` / `OFFSET`, et Spring lance une requête de comptage pour le total.

---

## 18.4 Pourquoi la pagination est faite par le backend ici

Toutes les autres listes sont paginées **dans le navigateur** (le backend renvoie toute la liste). C'est une **exception volontaire** :
- les autres listes ont une taille **bornée** (quelques centaines d'entreprises, de formateurs, de formations…) ;
- le journal **grandit à chaque action**, sans fin : tout charger deviendrait de plus en plus lent et lourd ;
- avec la pagination côté serveur, le navigateur ne reçoit que 20 lignes, quelle que soit la taille du journal.

Conséquence : les filtres sont aussi faits par la base (sinon on ne pagine pas la bonne liste).

---

## 18.5 Limites connues

- La vue est **recalculée à chaque appel** (8 sources réunies + `LAG`), et le filtre de dates s'applique après la réunion.
  Pour quelques milliers de lignes c'est rapide ; pour des centaines de milliers, il faudrait une vraie table de journal.
- L'origine d'un quiz (« Generated by AI » / « Created manually ») est dans son **premier** statut, qui est ignoré : elle n'apparaît pas.
- La recherche utilise `LIKE` : les caractères `%` et `_` tapés par l'utilisateur sont des jokers.
- Fuseau horaire : celui du serveur (comme pour les sessions).

---

## 18.6 Les fichiers

| Fichier | Rôle |
|---|---|
| `db/migration/R__v_activity_log.sql` | la vue (pas de migration `V` : aucune table ne change) |
| `entity/view/ActivityLogView` + `repository/ActivityLogViewRepository` | lecture de la vue, requête filtrée et paginée |
| `dto/activity/ActivityLogQuery` | les filtres reçus |
| `dto/activity/ActivityLogEntryDto`, `ActivityLogPageDto` | une ligne, une page |
| `service/ActivityLogService` | les règles ci-dessus |
| `controller/ActivityLogController` | `GET /api/activity-log` |

---

## 18.7 Tests

- **`ActivityLogServiceTest`** (Mockito, 9 tests) : période par défaut (7 jours), période donnée (fin incluse), début après la fin,
  filtres transmis (admin, type, action, recherche), filtre `SYSTEM`, valeurs inconnues, auteur (nom / « System » / « — »),
  pagination (conversion de la page, taille limitée à 100, total, tri par date décroissante).
- **`ActivityLogViewTest`** (`@SpringBootTest`, sur la base locale, **lecture seule**) : la vue et la requête fonctionnent ;
  lignes complètes, triées par date décroissante, « Ancien → Nouveau » pour les statuts ; chaque filtre ne garde que les bonnes lignes.
  Les vérifications restent vraies quel que soit le contenu de la base.
- **Manuels** : `requests/activity-log.http`.

---

## 18.8 Questions possibles du jury

**Pourquoi une vue plutôt que du Java ?** La réunion de 8 historiques, le nom de l'élément et le tri sont un travail de base de
données ; la vue est aussi l'exigence de l'école pour les listes. Le Java garde seulement les règles (période, auteur, filtres).

**Pourquoi la pagination côté serveur alors que les autres listes ne l'ont pas ?** Voir 18.4 : le journal grandit sans fin.

**Que veut dire « — » comme auteur ?** Une action sans admin qui n'est pas un passage automatique : en pratique, une action
faite avant que la connexion Salesforce n'enregistre l'admin.
