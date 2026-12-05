# 9. Backend – Module Sessions de formation

## 9.1 Objectif

Une **session** (batch) est une **date de réalisation** d'une formation publiée : dates, mode (présentiel, virtuel, hybride, e-learning), nombre de places, lieu ou lien de réunion, formateurs.

Fonctionnalités réalisées : **création**, **liste**, **détail**, **modification**, **annulation avec motif**, **replanification**, avec historique du contenu et **historique des statuts**.

**Endpoints :**

| Action | Adresse | Code |
|---|---|---|
| Liste | `GET /api/sessions` | 200 |
| Détail | `GET /api/sessions/{id}` | 200 (404 si inexistante) |
| Création | `POST /api/sessions` | 201 (renvoie l'id) |
| Modification | `PUT /api/sessions/{id}` | 200 (400 si non PLANNED) |
| Annulation (motif obligatoire) | `PATCH /api/sessions/{id}/cancel` | 200 |
| Replanification | `PATCH /api/sessions/{id}/replan` | 200 |
| Salles | `GET /api/rooms` | 200 |
| Historique du contenu | `GET /api/history/TRAINING_SESSION/{id}` | 200 |

---

## 9.2 Évolution de la base : migrations V5 et V6

La table `training_session` ne contenait que la formation et les dates. La maquette demandait aussi le mode, les places, le lien, le pays et la salle. Les salles étaient écrites en dur dans `data/venues.js` : selon la règle « une donnée métier n'existe qu'en base », elles vont dans une **table**.

Comme pour V1 / V2, **structure et données sont séparées** :

| Migration | Contenu |
|---|---|
| `V5__session_details.sql` | table **`room`** (pays, nom, capacité) ; colonnes `delivery_mode_id`, `max_participants`, `meeting_link`, `country_id`, `room_id` dans `training_session` ; contraintes et index |
| `V6__seed_rooms.sql` | les salles de Spoon Consulting, par pays |

**Points techniques de la V5 :**

| Élément | Explication |
|---|---|
| `ALTER TABLE ... ADD COLUMN` | ajoute des colonnes sans perdre les données |
| Mode d'abord facultatif, puis `UPDATE`, puis `SET NOT NULL` | on ne peut pas ajouter directement une colonne obligatoire à une table qui contient peut-être des lignes : on la remplit (mode de la formation), puis on la rend obligatoire |
| `UNIQUE (country_id, name)` | deux salles d'un même pays n'ont pas le même nom |
| `CHECK (capacity > 0)`, `CHECK (max_participants > 0)` | valeurs positives garanties par la base |

**Le nom « Batch 2026-11-10 »** n'est **pas enregistré** : il est calculé à partir de la date de début (pas de donnée en double).

---

## 9.3 Les fichiers

| Couche | Fichier | Rôle |
|---|---|---|
| Migrations | `V5__session_details.sql`, `V6__seed_rooms.sql`, `R__v_session_list.sql` | structure, salles, vue de liste |
| Entity | `TrainingSession` | table `training_session` (+ formateurs en `@ElementCollection`) |
| Entity | `Room` (`@Immutable`) | table `room` (lecture seule) |
| Entity (statut) | `status/TrainingSessionStatusHistory` | une ligne d'historique des statuts, avec `comment` |
| Entity (vue) | `view/SessionListView` | une ligne de la vue |
| Repository | `TrainingSessionRepository`, `RoomRepository`, `SessionListViewRepository`, `status/TrainingSessionStatusHistoryRepository` | accès aux données |
| DTO | `SessionRequest`, `SessionDetailDto`, `SessionListDto`, `CancelSessionRequest`, `reference/RoomDto` | entrées et sorties |
| Service | `TrainingSessionService`, `StatusHistoryService` (complété), `ReferenceDataService` (`getRooms`) | règles, statuts, historique |
| Controller | `TrainingSessionController`, `ReferenceDataController` (`/rooms`) | adresses de l'API |
| Tests | `requests/sessions.http` | requêtes de test (avec variables) |

---

## 9.4 L'entité `TrainingSession`

| Champ | Type | Remarque |
|---|---|---|
| `trainingId` | `Long` | formation de la session (ne change jamais) |
| `startDate`, `endDate` | **`LocalDate`** | colonnes `DATE` : un jour, sans heure |
| `deliveryModeId` | `Short` | mode de la session (peut différer de celui de la formation) |
| `maxParticipants` | `Integer` | facultatif |
| `meetingLink` | `String` | seulement en virtuel ou hybride |
| `countryId`, `roomId` | `Long` | seulement en présentiel ou hybride |
| `trainerIds` | `Set<Long>` | `@ElementCollection` sur `session_trainer` |

**Pas de champ statut** : il est dans `training_session_status_history` (même modèle que les autres éléments).

---

## 9.5 Le cycle de vie et les statuts

```
            replanifier
   ┌─────────────────────────────┐
   ▼                             │
PLANNED ──── annuler (motif) ──► CANCELLED
   │                             ▲
   ▼                             │
IN_PROGRESS ── annuler (motif) ──┘
   │
   ▼
COMPLETED
```

- Table de statuts : `session_status` (PLANNED, IN_PROGRESS, COMPLETED, CANCELLED).
- Table d'historique : `training_session_status_history` ; **chaque changement ajoute une ligne**.
- Une session peut être **annulée puis replanifiée autant de fois que nécessaire** : toute la chronologie est conservée.
- La colonne **`comment`** de l'historique (prévue dès la V4) contient le **motif d'annulation**.

**`StatusHistoryService`** (complété) :

| Méthode | Rôle |
|---|---|
| `changeSessionStatus(id, code)` | ajoute une ligne sans commentaire |
| `changeSessionStatus(id, code, comment)` | ajoute une ligne avec commentaire (motif) |
| `getSessionStatusCode(id)` | statut actuel (dernière ligne) |

Les passages **PLANNED → IN_PROGRESS → COMPLETED** sont **automatiques**, selon les dates (voir 9.5 bis).

### 9.5 bis Les statuts automatiques (selon les dates)

| Situation | Nouveau statut |
|---|---|
| PLANNED dont la date de début est arrivée (`startDate ≤ aujourd'hui`) | **IN_PROGRESS** |
| IN_PROGRESS dont la date de fin est passée (`endDate < aujourd'hui`) | **COMPLETED** |
| PLANNED dont les deux dates sont passées (serveur éteint plusieurs jours) | **IN_PROGRESS** puis **COMPLETED** (deux lignes) |
| CANCELLED ou COMPLETED | ne change **jamais** |

Une session qui se termine **aujourd'hui** reste IN_PROGRESS jusqu'au lendemain.

| Élément | Rôle |
|---|---|
| `TrainingSessionService.updateStatusesFromDates(LocalDate today)` | **les règles** : d'abord les IN_PROGRESS terminées, puis les PLANNED commencées (cet ordre évite de relire une session qui vient de changer) ; renvoie le nombre de changements ; petites méthodes privées `hasStarted`, `isFinished`, `complete` |
| `service/SessionStatusScheduler` | **le moment** : `@Scheduled(cron = "0 5 0 * * *")` (chaque nuit à 00:05) et `@EventListener(ApplicationReadyEvent.class)` (au démarrage, pour rattraper les jours où le serveur était éteint) ; journal `Automatic session statuses: N change(s)` ; une erreur est journalisée sans arrêter l'application |
| `LmsBackendApplication` | `@EnableScheduling` |
| `SessionListViewRepository.findByStatusCode` | les sessions d'un statut, lues dans la vue |

| Point | Explication |
|---|---|
| Historique | chaque changement ajoute une ligne avec le commentaire **« Automatic update (dates) »** et **sans admin** (`admin_id` vide : c'est le système) |
| Deux changements au même instant | la vue `v_session_current_status` trie par `changed_at DESC, id DESC` : le dernier enregistré (COMPLETED) est bien le statut actuel ; aucune migration nécessaire |
| La date est passée en paramètre | les règles se testent avec une date fixe, sans attendre minuit |
| Fuseau horaire | `LocalDate.now()` et le cron utilisent l'heure du serveur ; en production : `zone = "Indian/Mauritius"` |
| Conséquences | une session en cours n'est plus modifiable (règle existante) ; une session dont le début est déjà passé n'est **pas replanifiable** (règle 13 bis) : elle ne peut donc pas repartir directement en cours ou terminée |

**Tests unitaires** (dans `TrainingSessionServiceTest`, date fixe du 10/11/2026) : IN_PROGRESS terminée la veille → COMPLETED ; terminée aujourd'hui → aucun changement ; PLANNED qui commence aujourd'hui → IN_PROGRESS ; PLANNED aux dates passées → IN_PROGRESS puis COMPLETED (`InOrder`) ; PLANNED future → aucun changement ; nombre de changements juste.

**Test manuel :** modifier les dates d'une session en base, redémarrer le backend, lire la ligne `Automatic session statuses` dans la console.


---

## 9.6 Les règles de gestion

| # | Moment | Règle | Message (400) |
|---|---|---|---|
| 1 | Création | la formation doit **exister** et être **publiée** | « Only published trainings can have sessions » |
| 2 | Création, modification | date de fin **≥** date de début | « The end date must be on or after the start date » |
| 3 | Création, modification | places **≤** places maximum de la formation (si définies) | « This training is limited to X participants » |
| 4 | Création, modification | présentiel / hybride → **pays et salle obligatoires** ; la salle doit être **dans ce pays** ; places **≤ capacité** de la salle | messages correspondants |
| 5 | Création, modification | virtuel / hybride → **lien obligatoire** | « A meeting link is required for a virtual or hybrid session » |
| 6 | Création, modification | chaque formateur doit **exister** et être **actif** | « The trainer … is inactive » |
| 7 | Création | statut de départ **PLANNED** | — |
| 8 | Modification | seulement une session **PLANNED** | « Only a planned session (PLANNED) can be modified » |
| 9 | Modification | la **formation ne change pas** | « The training of a session cannot be changed » |
| 10 | Annulation | **motif obligatoire** (255 caractères max) | message de validation |
| 11 | Annulation | impossible si **COMPLETED** ou déjà **CANCELLED** | « A completed session cannot be cancelled », « This session is already cancelled » |
| 12 | Replanification | seulement une session **CANCELLED** | « Only a cancelled session can be replanned » |
| 13 | Replanification | sa formation doit être **encore publiée** | « Cannot replan: the training of this session is no longer published » |
| 13 bis | Replanification | sa **date de début n'est pas déjà passée** (aujourd'hui accepté) ; les dates ne sont pas modifiées : l'admin crée une nouvelle session | « Cannot replan: the start date of this session has already passed. Create a new session instead » |
| 14 | Création, modification | date de début **pas dans le passé** (pour la replanification, voir la règle 13 bis) | « The start date cannot be in the past » |
| 15 | Création, modification | un formateur **une seule fois** par session | « The same trainer cannot be added twice to a session » |
| 16 | Création, modification | le **mode** doit exister | « Invalid delivery mode (id n) » |
| 17 | Création, modification, replanification | la **salle** n'est pas déjà réservée sur des dates qui se chevauchent (sessions **annulées** ignorées, la session elle-même aussi) | « The room \"X\" is already booked from … to … (session \"…\") » |
| 18 | Création, modification, replanification | un **formateur** n'anime pas deux sessions qui se chevauchent (mêmes exceptions) | « The trainer X Y already leads a session from … to … (session \"…\") » |

**Chevauchement** (`isOverlapping`) : deux périodes se chevauchent si chacune commence au plus tard le dernier jour de l'autre (`début ≤ autreFin` et `fin ≥ autreDébut`). Une session du 5 au 6 et une autre du 7 au 8 ne se gênent pas ; du 5 au 6 et du 6 au 7, si. Les sessions de la salle sont lues dans la vue `v_session_list` (`findByRoomId`), celles d'un formateur par `findIdsByTrainerId` puis la vue (statut actuel).

**Hybride = présentiel + en ligne** : il demande à la fois un lieu et un lien (`isInPerson`, `isOnline`).

---

## 9.7 Le service `TrainingSessionService`

### Méthodes publiques

| Méthode | Transaction | Étapes |
|---|---|---|
| `getAll()` | `readOnly` | vue `v_session_list` → `SessionListDto` |
| `getById(id)` | `readOnly` | `findSession` (404) → `SessionDetailDto.from(session, statusCode)` |
| `create(request)` | oui | `checkTraining` · `checkDates` · `checkMaxParticipants` · `checkVenueAndLink` · `checkTrainers` · `copyFields` · `save` · statut **PLANNED** · `logCreate` |
| `update(id, request)` | oui | trouver (404) · PLANNED ? · même formation ? · mêmes règles · photo avant · `copyFields` · `save` · `logUpdate` |
| `cancel(id, reason)` | oui | trouver (404) · ni COMPLETED ni CANCELLED · ligne **CANCELLED** avec le motif |
| `replan(id)` | oui | trouver (404) · CANCELLED ? · formation publiée ? · `checkStartDateNotPassed` · salle et formateurs libres (règles 17 et 18) · ligne **PLANNED** |

### Méthodes privées

| Méthode | Rôle |
|---|---|
| `checkTraining`, `checkDates`, `checkMaxParticipants`, `checkVenueAndLink`, `checkTrainers` | **une règle = une méthode**, réutilisée par la création et la modification |
| `copyFields(session, request)` | recopie le formulaire ; garde le lieu **seulement** en présentiel/hybride et le lien **seulement** en virtuel/hybride (passer en virtuel efface l'ancienne salle) |
| `isInPerson(mode)`, `isOnline(mode)` | traduisent le code du mode |
| `snapshot(session)` | photo pour l'historique : formation, dates, mode, places, lien, pays, salle, formateurs (triés) |
| `findSession(id)` | trouve ou lance une erreur 404 |

**Le code du mode** est lu avec `referenceDataService.getCode("deliveryModes", id)` : aucun id en dur.

---

## 9.8 La vue `v_session_list`

| Colonne | Origine |
|---|---|
| `training_title` | `JOIN training` |
| `delivery_mode_code`, `delivery_mode_label` | `JOIN delivery_mode` |
| `country_name`, `room_name` | **`LEFT JOIN`** `country` et `room` (une session virtuelle n'a ni pays ni salle : un `JOIN` simple la ferait disparaître) |
| `status_code`, `status_label` | `JOIN v_session_current_status` |
| `trainer_count` | `COUNT(*)` dans `session_trainer` |
| `trainer_names` | `string_agg(prénom \|\| ' ' \|\| nom, '\|')` → `"Aina Rakoto\|Hery Andria"` |
| `status_comment` | commentaire de la **dernière** ligne d'historique (`ORDER BY changed_at DESC, id DESC LIMIT 1`) → motif d'annulation |

Une seule requête fournit tout ce que la liste affiche, y compris le contenu déplié : aucun appel supplémentaire.

---

**Export Excel des sessions :** `POST /api/sessions/export` avec les ids des sessions affichées (`SessionExportService`), voir l'**étape 15**.

---

## 9.9 Tests (`requests/sessions.http`)

Le fichier utilise des **variables** (`@trainingId`, `@virtualModeId`, `@roomMU`…) : les ids ne sont à changer qu'à un endroit.

| Section | Contenu |
|---|---|
| 0 | salles |
| 1 | création en présentiel, virtuel, hybride (201) |
| 2 | erreurs : champs manquants, lien manquant, dates, salle manquante, salle d'un autre pays, capacité, formation non publiée, formateur inexistant (400) |
| 3 | liste, détail, 404 |
| 4 | modification, passage en virtuel (lieu effacé), changement de formation refusé, historique |
| 5 | annulation sans motif (400), avec motif (200), deux fois (400), modification d'une session annulée (400) |
| 6 | replanification (200), deux fois (400), modification après replanification, deuxième cycle annuler / replanifier |

Vérification de la chronologie en base :
```sql
SELECT s.code, h.comment, h.changed_at
FROM training_session_status_history h
JOIN session_status s ON s.id = h.session_status_id
WHERE h.training_session_id = 1
ORDER BY h.changed_at;
```

---

## 9.10 Questions possibles du jury

**Pourquoi vérifier aussi la salle et les formateurs à la replanification ?** Pendant que la session était annulée, sa salle ou son formateur ont pu être donnés à une autre session : la remettre en PLANNED créerait une double réservation.

**Pourquoi les sessions terminées comptent-elles ?** La règle exclut seulement les sessions annulées, qui n'ont pas eu lieu. Une session terminée ne peut de toute façon pas chevaucher une nouvelle session, dont la date de début n'est jamais passée.

**Pourquoi refuser de replanifier une session dont le début est passé ?** Elle repasserait en PLANNED avec des dates passées, et la tâche de nuit la ferait aussitôt passer en cours, voire terminée, sans qu'elle ait eu lieu. On ne change pas ses dates à la place de l'admin : la session annulée reste dans l'historique, et on en crée une nouvelle.

**Comment les sessions passent-elles en cours puis terminées ?** Automatiquement : une tâche planifiée applique les règles chaque nuit et au démarrage. Chaque changement est tracé, avec le commentaire « Automatic update (dates) ».

**Pourquoi séparer les règles et la tâche planifiée ?** Les règles sont dans le service et reçoivent la date en paramètre : on les teste sans attendre minuit. Le planificateur décide seulement du moment.

**Pourquoi une table `room` plutôt qu'un champ texte ?** Les salles sont des données de l'entreprise, réutilisées par toutes les sessions : une table évite les fautes de frappe, permet de vérifier qu'une salle appartient au pays choisi et de contrôler sa capacité.

**Pourquoi le nom du batch n'est-il pas enregistré ?** Il se déduit entièrement de la date de début : l'enregistrer créerait une donnée en double, qui pourrait devenir incohérente si la date change.

**Pourquoi ne peut-on modifier qu'une session planifiée ?** Une session en cours, terminée ou annulée appartient à l'historique de l'entreprise ; la modifier fausserait les informations sur ce qui s'est réellement passé.

**Comment gérez-vous les annulations répétées ?** Chaque annulation et chaque replanification ajoutent une ligne dans l'historique des statuts, avec le motif dans `comment` : on sait combien de fois une session a été annulée, quand et pourquoi.

**Pourquoi un `LEFT JOIN` pour le pays et la salle ?** Une session virtuelle n'en a pas ; avec un `JOIN` simple, elle n'apparaîtrait pas dans la liste.

**Pourquoi la formation d'une session ne peut-elle pas changer ?** Une session est la réalisation d'une formation précise ; pour une autre formation, on crée une autre session.

---

## 9.11 Invitations de calendrier par email

Les formateurs reçoivent une **invitation de calendrier** (.ics) : Gmail et Outlook affichent les boutons Accepter / Refuser,
et l'événement s'ajoute à leur agenda. Une annulation le retire.

### Les 4 cas (et seulement eux)

| Événement | Destinataires | Type |
|---|---|---|
| Création d'une session | ses formateurs | invitation (`METHOD:REQUEST`) |
| Modification : formateur **ajouté** | seulement le nouveau formateur | invitation |
| Annulation | tous ses formateurs | annulation (`METHOD:CANCEL`), avec le motif dans l'email |
| Replanification | tous ses formateurs | invitation |

### Comment c'est fait
- **Une seule classe** : `SessionInvitationService` (construit le .ics et envoie l'email ; `spring-boot-starter-mail`).
- **Appelée par le contrôleur**, après le service : `TrainingSessionController` ne contient **que des appels**
  (création → `invite` ; modification → `currentTrainerIds` avant, `inviteAdded` après ; annulation → `cancel` ; replanification → `invite`).
  Quand le service rend la main, sa transaction est **déjà validée** : c'est l'équivalent d'un envoi « après commit ». Si l'enregistrement
  échoue, le service lance une exception et **aucun email ne part**. `TrainingSessionService` ne change pas (ses tests non plus).
- **Les formateurs ajoutés** sont calculés dans le service (`addedTrainerIds` : ceux d'après qui n'étaient pas là avant).
- **Un email ne bloque jamais une opération** : chaque méthode capture toute erreur et l'écrit dans le journal (`log.error`) ;
  une erreur sur un formateur n'empêche pas d'envoyer aux autres. Délai SMTP de 5 secondes au plus (`application.yaml`).
- **Interrupteur** : `lms.mail.enabled` (`false` par défaut). Sans serveur SMTP configuré, Spring ne crée pas `JavaMailSender` :
  le service le demande avec `ObjectProvider`, l'application démarre donc quand même (et n'envoie rien).

### Le fichier .ics (RFC 5545)
- `UID:session-{id}@spoon-lms` : le même pour tous les envois d'une session (une annulation retire le bon événement) ;
- `DTSTAMP` (UTC) et `SEQUENCE` = l'heure de l'envoi en secondes (elle augmente à chaque envoi, sans rien enregistrer) ;
- journée entière : `DTSTART;VALUE=DATE` = début, `DTEND;VALUE=DATE` = **fin + 1 jour** (la fin est exclue dans ce format) ;
- `SUMMARY` « Training – {titre} », `LOCATION` (salle et pays, ou lien de réunion), `ORGANIZER` (adresse d'envoi), `ATTENDEE` (le formateur, RSVP) ;
- annulation : `METHOD:CANCEL` et `STATUS:CANCELLED` ;
- fins de ligne CRLF, lignes repliées à 75 octets, caractères spéciaux échappés (`,` `;` `\`).

L'email : un court texte en anglais (qui se termine par « This is an automatic message from Spoon LMS. Please do not reply. »),
une partie `text/calendar; method=REQUEST` (ou `CANCEL`) et la pièce jointe `invite.ics`.

**Au nom de l'application** : l'expéditeur est **« Spoon LMS <adresse de lms.mail.from> »**, et l'organisateur du .ics aussi
(`ORGANIZER;CN="Spoon LMS":mailto:…`). Le nom vient de `lms.mail.from-name` (`application.yaml`, « Spoon LMS » par défaut).

### Configuration (Gmail)
Le serveur SMTP est dans `lms-backend/config/mail.yaml`, **hors Git** (`.gitignore`), importé comme `secrets.yaml`.
Modèle sans mot de passe : `config/mail.example.yaml`.
1. Compte Google → Sécurité → activer la **validation en deux étapes** ;
2. Compte Google → Sécurité → **Mots de passe des applications** → en créer un (ex : « Spoon LMS ») ;
3. copier `mail.example.yaml` en `mail.yaml`, et remplir `username`, `password` (les 16 caractères, sans espaces) et `lms.mail.from` ;
4. redémarrer le backend (depuis `lms-backend`).

**Avec Gmail, l'adresse reste celle du compte** (Gmail l'impose) : seul le nom affiché devient « Spoon LMS ».
**Au déploiement**, une vraie adresse `noreply@spoonconsulting.com` demandera le **serveur d'emails de l'entreprise** :
il suffira de changer `host`, `port`, `username`, `password` et `lms.mail.from` dans `config/mail.yaml`, **sans changer le code**.

### Limites et évolutions possibles
- **Aucun email** pour : un changement de dates, de mode, de salle ou de lien ; le retrait d'un formateur ; les passages automatiques
  (IN_PROGRESS, COMPLETED) ; la cascade de désactivation (formateur, entreprise) ; la synchronisation Salesforce.
  Évolutions : invitation mise à jour quand le lieu ou les dates changent, annulation pour un formateur retiré.
- Les réponses Accepter / Refuser arrivent dans la boîte de l'adresse d'envoi : le LMS ne les lit pas.
- L'envoi se fait pendant la requête (une à deux secondes de plus) ; évolution : un envoi en arrière-plan.

### Tests
`SessionInvitationFromNameTest` (2 tests : l'organisateur « Spoon LMS » dans le .ics ; l'expéditeur « Spoon LMS <adresse> » et la phrase de fin)
et `SessionInvitationServiceTest` (11 tests, `JavaMailSender` simulé) : le .ics (UID, fin + 1 jour, session d'un jour, REQUEST / CANCEL,
échappement, CRLF), les formateurs ajoutés (aucun, un, retrait seulement), les destinataires (création, ajout, aucun ajout, annulation),
l'interrupteur à `false`, une erreur d'envoi sans effet sur l'opération, l'absence de serveur SMTP. Aucun test existant n'a changé.
