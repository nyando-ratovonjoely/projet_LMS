# 12. Backend – Import des PDF (et quiz à partir des PDF)

## 12.1 Objectif

Permettre de **joindre de vrais PDF** aux leçons d'une formation, de les **ouvrir**, et de les **envoyer à l'IA** pour que le quiz porte sur leur contenu.

**Décision de périmètre :** **PDF uniquement**. Word, Excel, PowerPoint et vidéos ne sont pas importés (les vidéos restent des **liens externes**). Raisons : le travail principal (recevoir, ranger, retrouver, conserver à la modification) est le même pour tous les types, mais les vidéos ajoutent la gestion des gros fichiers, et seul le PDF est lu directement par l'IA. Le reste est présenté comme **évolution**.

## 12.2 Un module indépendant

```
com.spoonconsulting.lms.file/          ← tout l'import est ici
 ├── FileController.java      (POST /api/files, GET /api/files/{nom})
 ├── FileStorageService.java  (règles + rangement sur le disque + lecture)
 └── UploadedFileDto.java     (fileUrl, name, fileExtension, size)
```

**Comment il se branche :**
1. L'admin choisit un PDF : le frontend l'envoie **tout de suite** au module (`POST /api/files`).
2. Le module le range et renvoie son **adresse** (`/files/3f2a….pdf`).
3. Le formulaire enregistre cette adresse dans la pièce jointe (colonne **`file_url`**, déjà présente en V1).

Les formations ne savent **rien** du stockage : elles gardent une adresse. Passer au cloud (Drive, S3…) ne changerait **que** ce module.

## 12.3 Les règles

| Règle | Message / effet |
|---|---|
| Un fichier doit être envoyé | « Please choose a PDF file » |
| Extension `.pdf` | « Only PDF files are accepted » |
| **10 Mo** maximum | « The file is too large (10 MB maximum) » |
| Vrai PDF : le contenu commence par **`%PDF-`** | « This file is not a valid PDF » (un fichier renommé est refusé) |
| Rangé sous un **nom aléatoire** (`UUID` + `.pdf`) | pas de collision, adresse impossible à deviner |
| Ouverture : le nom doit avoir **exactement** le format `uuid.pdf` | sinon 404 : protection contre la lecture d'autres fichiers (`../application.yaml`) |
| Formation : `fileUrl` doit avoir le format `/files/<uuid>.pdf` (`@Pattern`) | « Invalid PDF file » : seule une adresse produite par le module est acceptée |

**Deux protections :** Tomcat refuse déjà toute adresse contenant une barre oblique encodée (`%2F`) ; le service vérifie en plus le format du nom.

## 12.4 Configuration

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 20MB
      max-request-size: 20MB
lms:
  files:
    dir: uploads
```

| Réglage | Pourquoi |
|---|---|
| `multipart` à **20 Mo** | au-dessus de notre règle (10 Mo) : c'est **notre** règle qui répond, avec un message clair |
| `dir: uploads` | dossier des PDF (`lms-backend/uploads/`), créé au démarrage ; **dans `.gitignore`** (des données, pas du code) |

## 12.5 Les classes

| Élément | Rôle |
|---|---|
| `storePdf(MultipartFile)` | règles → copie sous un nom UUID → `UploadedFileDto("/files/<uuid>.pdf", nom d'origine, "PDF", taille)` |
| `loadPdf(storedName)` | vérifie le format du nom et l'existence → `FileSystemResource` |
| `readPdf(fileUrl)` | contenu (octets) d'un PDF à partir de son adresse, pour l'IA ; réutilise `loadPdf` |
| `hasPdfSignature` | lit les 5 premiers octets : `%PDF-` |
| `FileController.upload` | `@PostMapping(consumes = MULTIPART_FORM_DATA)`, `@RequestParam("file")`, 201 |
| `FileController.open` | `Content-Type: application/pdf`, **`Content-Disposition: inline`** : le navigateur **affiche** le PDF |

## 12.6 Le branchement aux formations

| Fichier | Changement |
|---|---|
| `TrainingRequest.AttachmentRequest` | + `fileUrl` avec `@Pattern("^/files/[0-9a-f\\-]{36}\\.pdf$")` |
| `TrainingService.addAttachments` | `attachment.setFileUrl(a.fileUrl())` |
| `TrainingDetailDto.AttachmentDto` | + `fileUrl` (renvoyé au frontend) |
| `TrainingService.copyAttachment` | déjà en place : la copie pointe vers **le même PDF** |

**Pourquoi renvoyer `fileUrl` dans le détail ?** À la modification, la structure est **supprimée puis recréée**. Sans `fileUrl` dans le détail, le formulaire ne pourrait pas le renvoyer, et le lien vers le PDF serait perdu à chaque modification.

Les **anciennes** pièces jointes (avant l'import) gardent `file_url` vide : seul leur nom est affiché.

## 12.7 Le quiz à partir des PDF

```
QuizService   → collectPdfs : PDF importés de la formation (via FileStorageService.readPdf)
              → generateQuestions(texte, PDF, nombre)
GeminiQuizAiClient → un morceau "inline_data" par PDF (Base64, application/pdf), puis la consigne
FakeQuizAiClient   → ignore les PDF
```

| Règle | Pourquoi |
|---|---|
| Seuls les PDF **importés** sont envoyés | ce sont les seuls dont on a le contenu |
| **10 Mo** au total par génération (dans l'ordre des leçons) | le Base64 grossit les fichiers d'un tiers ; Gemini refuse les requêtes trop lourdes |
| PDF introuvable sur le disque → **ignoré** | un fichier manquant ne bloque pas le quiz |
| Formation sans PDF → comme avant | le texte de la formation suffit |

**La consigne s'adapte :** avec des PDF, l'IA doit se baser **surtout sur les documents** et utiliser la description comme contexte. Les **noms** des PDF sont listés sous chaque leçon dans le texte envoyé. Les PDF sont placés **avant** la consigne (recommandation de Google). Le journal DEBUG affiche le **nombre** de PDF, jamais leur contenu.

**Preuve de fonctionnement :** un PDF fictif aux faits inventés (« robot Zorbix-7 rechargé toutes les 6 heures… ») donne des questions sur ces faits, qui n'existent nulle part ailleurs.

**Limites (évolutions) :** Word / Excel / PowerPoint (à convertir en texte ou en PDF), vidéos (Gemini sait les analyser, après un envoi en plusieurs étapes ; Claude ne les lit pas), documents d'un Drive (connexion OAuth à l'API Google Drive).

## 12.8 Tests

**`requests/files.http`** :
| Test | Attendu |
|---|---|
| Envoi d'un vrai PDF | 201 + `fileUrl` ; fichier dans `uploads/` ; s'ouvre dans le navigateur |
| Faux PDF (fichier texte renommé) | 400 « not a valid PDF » |
| `GET /api/files/application.yaml` | 404 |
| Création d'une formation avec le `fileUrl` | 201 ; le détail renvoie `fileUrl` |
| `fileUrl` = `https://site.com/x.pdf` | 400 « Invalid PDF file » |

**Test unitaire :** `QuizServiceTest.generate_sendsUploadedPdfsToAi` (le PDF lu par le module est bien transmis à l'IA).

## 12.9 Problèmes rencontrés

| Problème | Cause | Solution |
|---|---|---|
| Erreur 500 *« Failed to find the canonical Record constructor »* | DevTools a gardé un mélange de l'ancienne et de la nouvelle version du record modifié | arrêt complet + `clean compile` + relance ; à faire après toute modification d'un record ou d'une entité |
| 400 Tomcat sur `..%2Fapplication.yaml` | Tomcat refuse les barres obliques encodées | normal : une protection de plus |

## 12.10 Questions possibles du jury

**Pourquoi un module séparé ?** Tout ce qui concerne le stockage est au même endroit ; les formations ne connaissent qu'une adresse. Changer de stockage ne touche qu'un module.

**Comment empêchez-vous l'envoi de faux fichiers ?** Extension, taille, et surtout la signature `%PDF-` du contenu.

**Pourquoi un nom aléatoire ?** Pas d'écrasement entre fichiers du même nom, et adresses impossibles à deviner.

**Où sont les fichiers en production ?** Sur le disque du serveur pour le projet ; en production, un stockage cloud, en ne modifiant que `FileStorageService`.

**Comment l'IA lit-elle les PDF ?** Gemini lit le PDF directement : on l'envoie encodé en Base64 dans la même requête que la consigne.
