# 15. Backend – Exports (Excel et PDF)

## 15.1 Objectif

| Export | Exigence | Format | Adresse | Fichier |
|---|---|---|---|---|
| **Liste des formateurs** | EF-2.4 (Must have) | Excel | `POST /api/trainers/export` (corps : les ids) | `trainers-AAAA-MM-JJ.xlsx` |
| **Fiche d'une formation** | EF-3.8 (Must have) | PDF | `GET /api/trainings/{id}/export/pdf` | `training-<id>.pdf` |
| **Liste des sessions** | (en plus du cahier des charges) | Excel | `POST /api/sessions/export` (corps : les ids) | `sessions-AAAA-MM-JJ.xlsx` |

**Les deux exports Excel suivent les filtres de la liste :** ils contiennent **exactement les lignes affichées**, dans **le même ordre** qu'à l'écran (voir 15.4 bis).

Les fichiers sont **générés par le backend**, puis téléchargés par le frontend. Les adresses sont **protégées** comme le reste de l'API (401 sans connexion).

## 15.2 Les bibliothèques

| Bibliothèque | Version | Rôle | Remarque |
|---|---|---|---|
| **Apache POI** (`poi-ooxml`) | 5.5.1 | fichiers Excel `.xlsx` | dernière version stable 5.x ; version à indiquer dans `pom.xml` (non gérée par Spring Boot) |
| **OpenPDF** (`com.github.librepdf:openpdf`) | **2.0.5** | fichiers PDF | les versions à partir de 2.1.0 sont compilées pour **Java 21** ; le projet est en **Java 17** : 2.0.5 est la dernière version compatible |

**À retenir :** une bibliothèque se choisit aussi selon sa **compatibilité** avec le projet (version de Java), pas seulement selon sa date.

## 15.3 Les choix communs

| Choix | Pourquoi |
|---|---|
| Un **service par export** (`SessionExportService`, `TrainerExportService`, `TrainingPdfService`) | code simple, chaque export lisible seul ; pas de classe générique |
| Données lues dans les **vues SQL existantes**, **sans les modifier** | exigence de l'école (listes calculées par des vues) et code plus simple |
| Le frontend envoie les **ids des lignes affichées** | l'export suit les filtres sans recopier leur logique dans le backend |
| Le service renvoie des **octets** (`byte[]`) ; le controller ajoute les en-têtes | séparation des rôles : le service fabrique, le controller livre |
| `Content-Disposition: attachment; filename="…"` | le navigateur **télécharge** le fichier au lieu de l'afficher |
| try-with-resources | le classeur ou le document est toujours fermé, même en cas d'erreur |
| Pas de conflit entre `/export` et `/{id}` | Spring choisit toujours un chemin exact avant un chemin à variable |

## 15.4 Les fichiers Excel (Apache POI)

| Élément | Code |
|---|---|
| Classeur / feuille | `XSSFWorkbook`, `createSheet("Trainers")` |
| En-têtes | gras sur fond gris |
| Première ligne figée | `createFreezePane(0, 1)` |
| Filtres Excel | `setAutoFilter(...)` sur les en-têtes |
| Dates | **vraies cellules de date**, format `dd/mm/yyyy` (triables dans Excel) |
| Nombres | cellules numériques (ex : nombre de places) |
| Largeur | `autoSizeColumn`, avec une largeur maximale pour les longs textes |

### Sessions (`SessionExportService.exportSessions(ids)`)
- **Sessions** : exactement celles affichées dans la liste, **quel que soit leur statut**, dans l'ordre de l'écran ; feuille « Sessions ».
- **10 colonnes** : Training, Start date, End date, Delivery mode, Country, Room, Meeting link, Trainers (les `|` de `trainer_names` remplacés par des virgules), Seats, Status.

### Formateurs (`TrainerExportService.exportTrainers(ids)`)
- **Formateurs** : exactement ceux affichés dans la liste (internes, externes, actifs ou inactifs selon les filtres), dans l'ordre de l'écran, depuis la vue `v_trainer_list`.
- **11 colonnes** : Last name, First name, Email, Phone, Type, Company (« Spoon Consulting » pour un interne), Country, Specialty, Status (Active / Inactive), Salesforce ID, Created on.

### 15.4 bis Les exports suivent les filtres

| Étape | Ce qui se passe |
|---|---|
| 1 | la page envoie la **liste des ids des lignes affichées** (la même liste que le `v-for`, filtres appliqués), dans l'ordre de l'écran |
| 2 | le backend relit ces lignes dans la vue : `findAllById(ids)` |
| 3 | une petite méthode privée `inIdsOrder` remet les lignes **dans l'ordre des ids** (via une `Map` par id) ; un id inconnu est **ignoré** |
| 4 | le fichier est généré ; une liste vide donne seulement la ligne d'en-têtes |

**Pourquoi des ids plutôt que les filtres ?** La logique des filtres reste à **un seul endroit** (la page) : l'export correspond **toujours** à l'écran, sans recopier les filtres dans le backend. `POST` est utilisé car on envoie une liste dans le corps de la requête.

**Sécurité :** l'adresse est protégée comme le reste de l'API ; envoyer d'autres ids ne donne rien de plus que ce que l'admin voit déjà dans la liste.

## 15.5 La fiche PDF d'une formation (`TrainingPdfService`)

| Section | Contenu |
|---|---|
| En-tête | titre, statut, catégorie, durée en jours |
| General information | mode, niveau, fournisseur, places, dates de création et de modification |
| Description, Target population, Outline, Outcomes | texte (ou « Not provided », « Not defined ») |
| Linked competencies | tableau compétence / niveau |
| Modules and lessons | modules numérotés, leçons (`1.1`, type, durée, pièces jointes), **total des minutes** |
| Assigned trainers | nom, type, spécialité |
| Quiz | statut, nombre de questions, durée (sans les questions) |
| Pied de page | « Generated by Spoon Consulting LMS on dd/MM/yyyy » + numéro de page (classe interne `Footer`, événement de page) |

| Point | Explication |
|---|---|
| Libellés | tous les ids sont convertis en libellés avec `ReferenceDataService.getLabel(refType, id)` (nouvelle méthode, sur le modèle de `getCode`) ; aucun id dans le PDF |
| Présentation | A4, Helvetica, titres de section en `#16756F`, tableaux à bordures légères |
| Caractères | Helvetica gère les accents français ; des écritures non latines demanderaient une police TTF |
| Formation inexistante | `ResourceNotFoundException` (404) |
| Sections vides | textes de remplacement (« No module defined. », « No trainer assigned. »…) |

## 15.6 Tests

| Test | Vérifie |
|---|---|
| `SessionExportServiceTest` | avec les ids `[2, 99, 1]` : l'ordre 2 puis 1, l'id 99 ignoré, une session annulée exportée ; 10 en-têtes, vraie date, places en nombre, virgules ; liste vide → seulement l'en-tête |
| `TrainerExportServiceTest` | l'ordre des ids respecté ; 11 en-têtes, « Spoon Consulting » pour l'interne, « Inactive », date |
| `TrainingPdfServiceTest` | le fichier commence par `%PDF-` ; le texte extrait (`PdfTextExtractor`) contient le titre, la catégorie, la leçon et le formateur ; formation inexistante → 404 |

**Fichiers `.http`** : une requête par export (avec le cookie de session) ; REST Client affiche un contenu binaire illisible : on y vérifie le statut et les en-têtes, le vrai test se fait dans le navigateur.

## 15.7 Questions possibles du jury

**Pourquoi générer les fichiers dans le backend ?** Les données et les libellés y sont déjà ; le frontend ne fait que télécharger. Et on évite une bibliothèque Excel ou PDF dans le navigateur.

**Pourquoi un vrai `.xlsx` plutôt qu'un CSV ?** Les dates restent des dates, les accents s'affichent correctement, et on peut figer la ligne d'en-têtes et ajouter des filtres.

**Pourquoi OpenPDF 2.0.5 et pas la dernière version ?** Les versions récentes exigent Java 21 ; le projet est en Java 17.

**L'export suit-il les filtres ?** Oui : la page envoie les ids des lignes affichées, et le fichier contient exactement ces lignes, dans le même ordre.

**Pourquoi `POST` pour un export ?** Parce qu'on envoie la liste des ids dans le corps de la requête.
