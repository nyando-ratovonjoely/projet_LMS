# 2. Backend – Module Entreprises (Company)

## 2.1 Objectif

Gérer les **entreprises partenaires** (formateurs externes) : liste, détail, création, modification, activation/désactivation, avec **historique champ par champ**.

**Tables utilisées :**
- `company` : nom, email, téléphone, adresse, pays, description (`brief`)
- `company_status_history` : **historique des statuts** (ACTIVE / INACTIVE) ; le statut actuel = la dernière ligne
- `company_tax_id` : identifiants fiscaux de l'entreprise (ex : NIF + STAT pour Madagascar). Une entreprise = plusieurs lignes, **un seul identifiant par type** (contrainte d'unicité)

**Endpoints :**

| Action | Méthode + adresse | Code réussite |
|---|---|---|
| Liste | `GET /api/companies` | 200 |
| Détail | `GET /api/companies/{id}` | 200 (404 si inexistante) |
| Création | `POST /api/companies` | 201 |
| Modification | `PUT /api/companies/{id}` | 200 |
| Désactivation | `PATCH /api/companies/{id}/deactivate` | 200 |
| Réactivation | `PATCH /api/companies/{id}/activate` | 200 |
| Historique | `GET /api/history/COMPANY/{id}` | 200 |

---

## 2.2 Fichiers créés

| Couche | Fichier | Rôle |
|---|---|---|
| Migration | `R__v_company_list.sql` | Vue de la liste |
| Entity | `Company`, `CompanyTaxId` | Tables `company` et `company_tax_id` |
| Entity (vue) | `CompanyListView` | Une ligne de la vue |
| Repository | `CompanyRepository`, `CompanyListViewRepository` | Accès table / vue |
| DTO | `CompanyListDto`, `CompanyDetailDto`, `CompanyTaxIdDto`, `CompanyRequest` | Sortie liste, sortie détail, identifiant fiscal, entrée formulaire |
| Service | `CompanyService` | Règles métier + historique |
| Controller | `CompanyController` | Adresses de l'API |
| Tests | `requests/companies.http` | Requêtes de test (REST Client) |

**Méthode suivie (une étape = un test + un commit) :** entités → liste → détail → création → modification → activation → branchement frontend.

---

## 2.3 Les entités

### `Company` (hérite de `TimestampedEntity`)
```java
@Getter @Setter @Entity @Table(name = "company")
public class Company extends TimestampedEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name, email, phone, address, brief;   // (annotations @Column détaillées dans le code)
    @Column(name = "country_id", nullable = false) private Long countryId;
    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CompanyTaxId> taxIds = new ArrayList<>();
}
```

| Élément | Explication |
|---|---|
| `extends TimestampedEntity` | Récupère `createdAt` / `updatedAt` automatiques |
| `@Setter` | Nécessaire : une entreprise se modifie (contrairement aux pays) |
| `@GeneratedValue(IDENTITY)` | L'id est généré par PostgreSQL (`BIGSERIAL`) |
| `countryId` (simple id) | **Règle du projet** : dans les entités, les liens vers les tables de référence sont de simples ids ; les noms sont affichés grâce aux vues |
| Pas de champ `active` | Le statut n'est pas dans l'entité : il est **historisé** dans `company_status_history` (via `StatusHistoryService`) |
| `@OneToMany` | Une entreprise a **plusieurs** identifiants fiscaux |
| `cascade = ALL` | Enregistrer l'entreprise enregistre aussi ses identifiants |
| `orphanRemoval = true` | Retirer un identifiant de la liste le **supprime** en base |
| `columnDefinition = "text"` (sur `brief`) | La colonne est de type `TEXT` en base |

### `CompanyTaxId`
- `@ManyToOne` vers `Company` : **plusieurs** identifiants appartiennent à **une** entreprise (lien inverse du `@OneToMany`).
- `taxIdTypeId` : simple id vers `tax_id_type` (NIF, STAT, BRN, TAN).
- Pas de `TimestampedEntity` : la table n'a pas de dates.
- Pas de repository : enregistré **avec** l'entreprise grâce à la cascade.

---

## 2.4 La liste : vue `v_company_list`

```sql
CREATE OR REPLACE VIEW v_company_list AS
SELECT c.id, c.name, c.email, c.phone, c.country_id,
       co.name AS country_name,
       (cs.status_code = 'ACTIVE') AS is_active,
       (SELECT COUNT(*) FROM trainer t WHERE t.company_id = c.id) AS trainer_count,
       c.created_at,
       c.address
FROM company c
JOIN country co                  ON co.id = c.country_id
JOIN v_company_current_status cs ON cs.company_id = c.id;
```
- **`v_company_current_status`** donne le statut actuel ; `(status_code = 'ACTIVE')` produit vrai/faux : la colonne `is_active` garde le même nom et le même type qu'avant.
- **Pourquoi une vue ?** La table ne contient que `country_id` ; la liste a besoin du **nom du pays** et du **nombre de formateurs**. La vue fait la jointure et le comptage une seule fois, dans la base.
- `address` est à la fin : avec `CREATE OR REPLACE VIEW`, une nouvelle colonne s'ajoute **toujours en dernier**.
- Java : `CompanyListView` (`@Immutable`, lecture seule) + `CompanyListViewRepository.findAllByOrderByNameAsc()` (tri par nom, SQL généré depuis le nom de la méthode).

---

## 2.5 Les DTO

| DTO | Sens | Contenu |
|---|---|---|
| `CompanyListDto` | sortie (liste) | id, name, email, phone, countryId, countryName, active, trainerCount, createdAt, address |
| `CompanyDetailDto` | sortie (détail) | tous les champs + `taxIds` + dates |
| `CompanyTaxIdDto` | entrée **et** sortie | `taxIdTypeId`, `value` |
| `CompanyRequest` | entrée (formulaire) | name, email, phone, address, countryId, brief, taxIds |

Chaque DTO de sortie a une méthode **`from()`** qui le construit à partir de l'entité (ou de la vue).

Le détail renvoie des **ids** (`countryId`, `taxIdTypeId`) : le frontend a déjà les noms via `/api/countries`, et le formulaire a justement besoin des ids.

### La validation (`CompanyRequest`, `CompanyTaxIdDto`)

| Annotation | Règle |
|---|---|
| `@NotBlank` | Texte obligatoire (non vide) |
| `@NotNull` | Valeur obligatoire (nombre) |
| `@Email` | Doit avoir la forme d'un email |
| `@Size(max = …)` | Longueur maximale, **identique à la colonne SQL** (`VARCHAR(200)`…) |
| `@Valid` (sur la liste `taxIds`) | Chaque identifiant fiscal est vérifié aussi |

Si une règle n'est pas respectée, Spring lance `MethodArgumentNotValidException` → le `GlobalExceptionHandler` renvoie **400** avec le message de **chaque champ**.

---

## 2.6 Le service : `CompanyService`

Dépendances injectées : `CompanyListViewRepository`, `CompanyRepository`, `CountryRepository`, `AuditService`, `StatusHistoryService`,
et pour la désactivation en cascade : `TrainerRepository`, `TrainingRepository`, `TrainingListViewRepository`,
`TrainerService`. Les règles du formateur (sessions bloquantes, retraits) sont dans `TrainerService` : elles servent
aussi à la désactivation d'un formateur seul (voir `03_backend_formateurs.md`).

### Méthodes publiques

| Méthode | Transaction | Étapes |
|---|---|---|
| `getAll()` | `readOnly` | Lit la vue triée par nom → `CompanyListDto.from()` pour chaque ligne |
| `getById(id)` | `readOnly` | `findById(id).orElseThrow(ResourceNotFoundException)` → `CompanyDetailDto.from(company, isCompanyActive(id))` |
| `create(request)` | oui | 1. règles métier · 2. nouvelle entreprise + `copyFields` + `replaceTaxIds` · 3. `save` · 4. `logCreate` · 5. **statut ACTIVE** (`changeCompanyStatus`) |
| `update(id, request)` | oui | 1. trouver (404) · 2. règles métier · 3. **photo avant** · 4. `copyFields` + `replaceTaxIds` + `save` · 5. **photo après** + `logUpdate` |
| `setActive(id, active)` | oui | trouver (404) · refus si c'est déjà le statut actuel (400) · **en désactivation** : formateurs actifs → `checkNoTrainerLeadsSoon` (tous) → `trainerService.deactivateAndUnassign` (chacun) · **ajout d'une ligne** ACTIVE ou INACTIVE dans `company_status_history` |
| `getDeactivationImpact(id)` | `readOnly` | trouver (404) · pour chaque formateur actif : titres de ses formations + ses sessions PLANNED / IN_PROGRESS avec `blocking` · `blocked` = au moins une session bloquante |

### Méthodes privées

| Méthode | Rôle |
|---|---|
| `copyFields(company, request)` | Recopie les champs simples du formulaire dans l'entité (`.trim()` retire les espaces en trop). Utilisée par la création **et** la modification |
| `checkCountryAndTaxIds(request)` | **Règles métier** : le pays existe ; un même type d'identifiant fiscal n'apparaît **qu'une fois** (`The same tax identifier type cannot be added twice`) ; chaque identifiant fiscal appartient à ce pays (pas de BRN mauricien pour une entreprise malgache) → sinon `BusinessException` (400) |
| `checkTaxIdsAreFree(request, country, idActuel)` | **Règle** : chaque identifiant (type + valeur) n'est pas déjà utilisé par **une autre** entreprise (`companyRepository.existsTaxIdUsedByAnotherCompany`). Valeur comparée **sans espaces et en majuscules** ; `idActuel` = `null` en création, l'id de l'entreprise en modification (elle n'est pas comptée). Erreur 400 **sur le champ** : `new BusinessException("taxId_3", "This NIF is already used by another company.")` |
| `taxIdTypeCode(country, typeId)` | Code du type (NIF, STAT, BRN, SIREN…) lu dans le pays, pour le message : aucun code écrit en dur |
| `checkEmailIsFree(email, idActuel)` | l'email n'est pas déjà utilisé par **une autre** entreprise, **majuscules ignorées** (`existsByEmailIgnoreCase…`) → `This email is already used by another company`. L'email est enregistré **en minuscules** |
| `snapshot(company)` | **Photo** pour l'historique : `LinkedHashMap` champ → valeur texte (`name`, `email`, `phone`, `address`, `countryId`, `brief`, et `taxId_1`, `taxId_2`… pour chaque identifiant fiscal) |
| `replaceTaxIds(company, requested)` | Remplace les identifiants fiscaux par ceux du formulaire (voir ci-dessous) |
| `activeTrainers(companyId)` | Formateurs de l'entreprise (`trainerRepository.findByCompanyId`) dont le statut actuel est ACTIVE (`isTrainerActive`) |
| `checkNoTrainerLeadsSoon(trainers, today)` | **Règle** : si `trainerService.leadsSessionSoon` pour un des formateurs → `BusinessException` (400) « This company cannot be deactivated: … ». Tous les formateurs sont vérifiés **avant** le premier retrait |

### La désactivation en cascade
```
setActive(id, false)                                   (CompanyService)
 ├─ activeTrainers(id)                                 formateurs ACTIFS seulement
 ├─ checkNoTrainerLeadsSoon(...)                       400 si un formateur anime une session aujourd'hui → J+2
 │    └─ TrainerService.leadsSessionSoon
 ├─ pour chaque formateur : TrainerService.deactivateAndUnassign
 │    ├─ TrainingSessionService.removeTrainer         historique de la session (trainerIds)
 │    ├─ TrainingService.unassignTrainer              historique de la formation (même méthode que le retrait manuel)
 │    └─ StatusHistoryService.changeTrainerStatus(INACTIVE)
 └─ StatusHistoryService.changeCompanyStatus(INACTIVE)
```
- **Une seule transaction** : `removeTrainer` et `unassignTrainer` sont aussi `@Transactional` ; elles **rejoignent** la
  transaction de `setActive` (comportement par défaut de Spring). Une erreur au milieu annule **tout**.
- **Aujourd'hui** = `LocalDate.now()`, la même date que `SessionStatusScheduler`.
- **Pas de dépendance circulaire** : `CompanyService` → `TrainerService` → `TrainingService` / `TrainingSessionService` ;
  aucun ne remonte vers le précédent (`TrainerService` lit l'entreprise avec `CompanyRepository`, pas `CompanyService`).
- **La règle des 2 jours est écrite une seule fois** (`TrainerService.isBlocking`) : elle sert à l'impact, à la
  désactivation de l'entreprise et à celle d'un formateur seul. Délai : `lms.trainers.deactivation-notice-days`.
- `TrainingSessionService.removeTrainer(sessionId, trainerId)` (nouvelle) : seulement sur une session PLANNED ; photo
  avant / après avec la même `snapshot()` que la modification d'une session.
- Sessions COMPLETED et CANCELLED : jamais lues pour la cascade, elles gardent leurs formateurs.
- La réactivation (`setActive(id, true)`) ne touche pas aux formateurs. Et un formateur externe ne peut être réactivé
  qu'**après** son entreprise (règle de `TrainerService`).

### Un identifiant fiscal = une seule entreprise (V10)
Deux protections, avec **la même règle** de comparaison :
- **Java** (`checkTaxIdsAreFree`) : message clair, rangé sous le champ du formulaire.
  `BusinessException` a un 2ᵉ constructeur `(field, message)` ; `GlobalExceptionHandler` met alors le message
  dans `fieldErrors` (`{ "taxId_3": "This NIF is already used by another company." }`). Le nom `taxId_<id du type>`
  est le même que dans l'historique. Sans champ, la réponse ne change pas.
- **Base** (`V10__company_tax_id_value_unique.sql`) :
  ```sql
  CREATE UNIQUE INDEX uq_company_tax_id_type_value
      ON company_tax_id (tax_id_type_id, UPPER(REPLACE(value, ' ', '')));
  ```
  Un index sur une **expression** : la base compare elle aussi sans espaces et en majuscules. Les valeurs
  restent enregistrées telles qu'elles ont été saisies.
- La contrainte de V1 (`uq_company_tax_id`, `company_id + tax_id_type_id`) reste : une entreprise n'a qu'un NIF.

### `replaceTaxIds` et `flush()`
```java
company.getTaxIds().clear();     // 1. retirer les anciens (orphanRemoval → suppression)
companyRepository.flush();       // 2. exécuter la suppression TOUT DE SUITE en base
// 3. ajouter ceux du formulaire (setCompany + setTaxIdTypeId + setValue)
```
**Pourquoi `flush()` ?** Hibernate exécute normalement les **ajouts avant les suppressions**. Sans `flush()`, il ajouterait le nouveau NIF alors que l'ancien existe encore → la contrainte d'unicité (un seul NIF par entreprise) serait violée. `flush()` force les suppressions d'abord.

L'historique reste exact : il compare les **photos** avant/après, pas les lignes en base.

### Pourquoi `@Transactional` sur create / update / setActive ?
L'entreprise, ses identifiants fiscaux **et** l'historique sont enregistrés dans **un seul bloc**. Si une étape échoue (règle métier, contrainte de base…), **rien** n'est enregistré : jamais de modification sans trace.

### Pourquoi « désactiver » au lieu de « supprimer » ?
- Des formateurs peuvent être rattachés à l'entreprise (`ON DELETE RESTRICT` l'interdit de toute façon).
- L'historique reste consultable.
- Une désactivation se corrige (réactivation).

---

## 2.7 Le controller : `CompanyController`

```java
@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class CompanyController { ... }
```

| Annotation | Rôle |
|---|---|
| `@RestController` | Classe qui répond aux requêtes HTTP en JSON |
| `@RequestMapping("/api/companies")` | Préfixe commun à toutes les adresses de la classe |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping` | Méthode HTTP de chaque adresse |
| `@PathVariable` | Récupère une valeur de l'adresse (`/api/companies/3` → `id = 3`) |
| `@RequestBody` | Transforme le JSON reçu en `CompanyRequest` |
| `@Valid` | Déclenche la validation du DTO |
| `@ResponseStatus(HttpStatus.CREATED)` | Renvoie **201** après une création (convention REST) |

**GET / POST / PUT / PATCH :**
- `GET` = lire · `POST` = créer
- `PUT` = **remplacer** : le formulaire est envoyé **en entier**
- `PATCH` = modifier **une partie** : ici seulement le statut (une ligne ajoutée dans l'historique des statuts)

Le controller ne contient **aucune logique** : il délègue tout au service.

---

## 2.8 Exemple complet : modification d'un email

1. Vue envoie `PUT /api/companies/3` avec le formulaire complet.
2. `@Valid` vérifie les champs (sinon 400 + détail par champ).
3. `update()` : `findById(3)` (sinon 404) → `checkCountryAndTaxIds` (sinon 400).
4. Photo avant : `email = ancien@mail.com`.
5. `copyFields` + `replaceTaxIds` + `save`.
6. Photo après : `email = nouveau@mail.com`.
7. `logUpdate` compare : seul `email` a changé → 1 action UPDATE + 1 ligne de champ.
8. Fin de la transaction : tout est enregistré ensemble. Réponse 200 avec `CompanyDetailDto`.

---

## 2.9 Tests (`requests/companies.http`, extension REST Client)

| Test | Attendu |
|---|---|
| Création valide | 201 + entreprise avec son id |
| Nom vide + email invalide | 400 + `fieldErrors` |
| BRN (Maurice) pour une entreprise malgache | 400 « … does not belong to the country Madagascar » |
| Même type d'identifiant fiscal deux fois | 400 « The same tax identifier type cannot be added twice » |
| Email déjà utilisé (même avec d'autres majuscules) | 400 « This email is already used by another company » |
| Modification email / téléphone / NIF | 200 + historique des 3 champs |
| Mêmes données renvoyées | 200, **aucune** nouvelle ligne d'historique |
| Suppression du STAT | historique `taxId_2` : valeur → vide |
| Id 999 | 404 |
| Désactivation / réactivation | `company_status_history` : ACTIVE → INACTIVE → ACTIVE ; désactiver deux fois → 400 |

**Attention :** PostgreSQL ne réutilise jamais un id supprimé : toujours utiliser l'id renvoyé par la création.

---

## 2.10 Questions possibles du jury

**Pourquoi deux entités pour une entreprise ?** Deux tables : `company` et `company_tax_id` (plusieurs identifiants par entreprise, selon le pays).

**Comment garantissez-vous qu'un identifiant fiscal correspond au pays ?** Règle métier dans `checkCountryAndTaxIds` : chaque type envoyé doit appartenir aux types du pays choisi, sinon `BusinessException`.

**Comment l'historique ne garde-t-il que les champs modifiés ?** Photo avant / photo après, comparées champ par champ dans `logUpdate`.

**Que se passe-t-il si l'enregistrement de l'historique échoue ?** Toute la transaction est annulée : l'entreprise n'est pas modifiée non plus.

**Pourquoi une vue pour la liste et la table pour le détail ?** La liste a besoin de données calculées (nom du pays, nombre de formateurs) ; le détail a besoin de l'entreprise complète avec ses identifiants fiscaux.

**Pourquoi `flush()` ?** Pour forcer la suppression des anciens identifiants avant l'ajout des nouveaux, à cause de la contrainte d'unicité.

**Pourquoi vérifier les doublons d'identifiant fiscal en Java ET dans la base ?** Le Java donne un message clair sous le bon champ. La base est la dernière sécurité : même si deux enregistrements arrivent en même temps, ou si une donnée est insérée sans passer par l'application, le doublon est impossible.

**Pourquoi un index sur `UPPER(REPLACE(value, ' ', ''))` et pas une contrainte simple ?** Une contrainte simple comparerait la valeur exacte : « 3001 234 567 » et « 3001234567 » seraient acceptés tous les deux. L'index applique la même règle que le Java.

**En modification, pourquoi l'entreprise peut-elle garder son NIF ?** La recherche exclut l'entreprise modifiée (`t.company.id <> :companyId`) : on ne cherche que chez les **autres** entreprises.

**Que devient un formateur quand son entreprise est désactivée ?** Il est désactivé aussi, retiré de ses formations et de ses sessions planifiées à venir. Chaque retrait a son historique, comme un retrait fait à la main.

**Pourquoi bloquer si une session a lieu dans les 2 jours ?** On ne laisse pas une session imminente sans formateur : l'admin doit d'abord le remplacer. Au-delà, la session apparaît dans « Sessions without a trainer » du dashboard, et il reste le temps d'en trouver un autre. Le délai est un réglage (`application.yaml`), pas une valeur écrite dans le code.

**Que se passe-t-il si une erreur survient au milieu de la cascade ?** Tout est dans une seule transaction : rien n'est enregistré, ni l'entreprise, ni les formateurs, ni les retraits.

**Le frontend affiche déjà le blocage : pourquoi le backend le revérifie ?** On ne fait jamais confiance au navigateur : une session peut être créée entre l'ouverture de la fenêtre et le clic, ou l'API peut être appelée directement.

**Pourquoi la réactivation ne réactive-t-elle pas les formateurs ?** Certains formateurs pouvaient être inactifs pour une autre raison : l'admin choisit lesquels réactiver. Les retraits des formations et des sessions ne sont pas annulés non plus.

**Pourquoi les sessions terminées et annulées gardent-elles leurs formateurs ?** C'est l'historique : on doit toujours savoir qui a animé une session passée.
