# 11. Backend – Quiz IA

## 11.1 Objectif

Générer, pour chaque formation, **un quiz QCM proposé par une IA**, que l'admin **relit, corrige et valide** avant qu'il devienne définitif.

> Principe : **l'IA propose, l'humain décide, et l'historique le prouve.**

| Adresse | Rôle | Réponse |
|---|---|---|
| `GET /api/trainings/{id}/quiz` | le quiz, ou `NOT_GENERATED` avec le nombre de questions et la durée **prévus** | 200 (404 si formation inexistante) |
| `POST /api/trainings/{id}/quiz/generate` | générer le quiz avec l'IA (**une seule fois**) | 201 |
| `PUT /api/trainings/{id}/quiz` | corrections de l'admin (quiz non validé) | 200 |
| `PATCH /api/trainings/{id}/quiz/validate` | valider le quiz (définitif) | 200 |

Le quiz est **rattaché à une formation** : d'où les adresses sous `/api/trainings/{id}/quiz`.

**Aucune migration :** les tables `quiz`, `question`, `answer` (V1) et `quiz_status_history` (V4) existaient déjà.

---

## 11.2 Les règles de gestion

| # | Règle | Message |
|---|---|---|
| 1 | Un seul quiz par formation, généré **une seule fois** (pas de régénération) | « A quiz has already been generated for this training » |
| 2 | La formation ne doit pas être **archivée** | « Cannot generate a quiz for an archived training » |
| 3 | La formation doit avoir **au moins une leçon** | « The training must have at least one lesson to generate a quiz » |
| 4 | **Nombre de questions** = 2 par heure de **durée réelle des leçons** (somme des minutes), **au moins 5** | — |
| 5 | **Durée du quiz** = 1,5 minute par question, arrondie au-dessus | — |
| 6 | La réponse de l'IA est **vérifiée** avant tout enregistrement : bon nombre de questions, 4 réponses, une bonne réponse | « The AI response is not valid: … » |
| 7 | Seul un quiz **GENERATED** peut être corrigé, avec le **même nombre** de questions | « A validated quiz cannot be modified » |
| 8 | La validation passe le quiz en **VALIDATED** : il devient **définitif**. Elle est refusée si une question est **incomplète** (énoncé, 4 réponses remplies, une bonne réponse) | « This quiz is already validated » · « question 3 must have a statement » · « every answer of question 3 must have a text » · « question 3 must have one correct answer » |
| 9 | **Création manuelle** : mêmes règles 1 à 5 que la génération, **sans l'IA** ; questions vides (4 réponses vides, aucune bonne réponse) | mêmes messages que les règles 1 à 3 |
| 10 | Les **corrections** peuvent être enregistrées **incomplètes** : seuls le nombre de questions, les 4 réponses et une bonne réponse entre 0 et 3 (ou vide) sont vérifiés | « every question must have exactly 4 answers » |
| 11 | **Import Excel** : mêmes règles 1 à 3 (vérifiées **avant** de lire le fichier) ; nombre de questions = celui du **fichier** (1 à 100) ; durée = règle 5 | voir 11.12 |

**Exemple :** leçons de 210 minutes → 210 / 60 × 2 = **7 questions** → 7 × 1,5 = **11 minutes**. Une seule leçon de 30 minutes → **5 questions** (minimum), **8 minutes**.

**Pourquoi la durée réelle des leçons** (et non le nombre de jours) ? Elle est déjà saisie leçon par leçon et reflète le contenu réel à évaluer : le quiz est proportionné au contenu.

**Le statut NOT_GENERATED n'est pas enregistré :** une formation sans quiz est simplement « not generated » ; le quiz n'existe qu'à partir de sa génération (première ligne : GENERATED).

**Si l'IA échoue** (réponse invalide, service indisponible), **rien n'est enregistré** : la règle 1 ne compte que les générations réussies, l'admin peut réessayer.

---

## 11.3 L'architecture de l'IA : une interface

```
QuizService  →  QuizAiClient (interface)
                   ├── FakeQuizAiClient     (lms.ai.provider = fake : questions d'exemple)
                   ├── GeminiQuizAiClient   (lms.ai.provider = gemini : API Gemini)
                   └── (ClaudeQuizAiClient, prévu après la soutenance)
```

```java
public interface QuizAiClient {
    List<QuestionData> generateQuestions(String trainingContent, List<byte[]> pdfDocuments, int numberOfQuestions);
}
```

| Principe | Explication |
|---|---|
| **Inversion des dépendances** | le service dépend d'une **abstraction**, pas d'un fournisseur |
| **Patron Stratégie** | l'implémentation est choisie par **configuration** |
| `@ConditionalOnProperty(name = "lms.ai.provider", havingValue = "…")` | Spring ne crée que la classe correspondant au réglage : **une seule IA active** |
| Changer de fournisseur | écrire une classe + changer **une ligne** d'`application.yaml` ; règles, base et frontend inchangés |

**La fausse IA** (`FakeQuizAiClient`) : questions d'exemple, sans Internet. Elle sert au développement et de **plan de secours** pour la démonstration. La bonne réponse varie (`(i - 1) % 4`) pour tester correctement la relecture. Les tests unitaires, eux, utilisent **Mockito**.

Le paramètre `pdfDocuments` (contenu des PDF de la formation) est décrit à l'étape 12.

---

## 11.4 Le choix du fournisseur d'IA

| Critère | Gemini (gratuit) | Claude (payant) |
|---|---|---|
| Coût pendant le projet | 0 € | non financé pour le projet de fin d'études |
| Confidentialité | les données du niveau gratuit peuvent servir à Google → **acceptable car la démonstration n'utilise que des formations fictives** | données non réutilisées → **indispensable pour les vraies formations** |
| Qualité pour un QCM, réponse JSON | suffisante, oui | très bonne, oui |
| Lien avec l'entreprise | Spoon Consulting utilise aussi Gemini | **l'IA que Spoon Consulting fournira** |

**Décision :** API Gemini gratuite pour le prototype et la soutenance ; API Claude, fournie par l'entreprise, en production. Le passage est sans risque grâce à l'interface.

**Abonnement ≠ API :** un abonnement Claude ou Gemini (chat) ne donne pas accès à l'API. L'API demande une **clé** (Claude Console, ou Google AI Studio / Google Cloud).

---

## 11.5 Configuration

```yaml
lms:
  ai:
    provider: gemini        # fake | gemini
    gemini:
      api-key: ${LMS_GEMINI_API_KEY:}
      model: gemini-3.5-flash
      url: https://generativelanguage.googleapis.com/v1beta/models
```

| Réglage | Pourquoi |
|---|---|
| `${LMS_GEMINI_API_KEY:}` | la clé vient d'une **variable d'environnement** (`setx LMS_GEMINI_API_KEY "…"`), jamais du code ni de Git ; le `:` donne une valeur vide par défaut (l'application démarre quand même) |
| Nom `LMS_GEMINI_API_KEY` | évite les noms « officiels » détectés automatiquement par certains outils (ex : `ANTHROPIC_API_KEY` ferait payer Claude Code à l'usage) |
| `model` dans la configuration | les modèles sont retirés ou surchargés : on en change **sans toucher au code** |

**Choix du modèle :** un modèle **Flash, stable, à version fixe** (ni *preview*, ni *-latest*, ni *Pro*), **vérifié par un essai réel** avec la clé gratuite.

---

## 11.6 Les classes

### Entités : l'arbre quiz → questions → réponses
| Classe | Table | Points clés |
|---|---|---|
| `Quiz` (`TimestampedEntity`) | `quiz` | `trainingId` unique, `numberOfQuestions`, `durationMinutes`, `generatedAt` ; `questions` en cascade, `@OrderBy("position")` |
| `QuizQuestion` | `question` | `statement`, `position` ; `answers` en cascade |
| `QuizAnswer` | `answer` | `text`, `correct` (`is_correct`), `position` |
| `QuizStatusHistory` | `quiz_status_history` | même modèle que les autres historiques de statuts |

Noms `QuizQuestion` / `QuizAnswer` (et non `Question` / `Answer`) : leur rôle est clair dans le code. Pas de champ statut : le statut est dans sa table d'historique.

### DTO
| DTO | Rôle |
|---|---|
| `QuestionData(statement, answers, correctIndex)` | **une** question QCM : même forme pour la réponse de l'IA et pour les corrections de l'admin ; `@Size(min = 4, max = 4)`, 500 caractères maximum par réponse, `correctIndex` entre 0 et 3 **ou `null`** (pas encore choisie). L'énoncé et les réponses peuvent être **vides** : c'est la validation qui exige un quiz complet |
| `QuizUpdateRequest(questions)` | corrections : toutes les questions, `@Valid` |
| `QuizDto` | ce que reçoit Vue ; `notGenerated(...)` renvoie les valeurs **prévues** |

**`correctIndex`** : la **position** de la bonne réponse (0 = A … 3 = D) ; impossible d'avoir zéro ou deux bonnes réponses.

### `QuizService`
| Méthode | Rôle |
|---|---|
| `getByTraining` | quiz existant, ou `NOT_GENERATED` avec les valeurs prévues |
| `generate` | `checkCanCreateQuiz` (règles 1 à 3) → calcul → **appel à l'interface** → `checkStructure` + `checkComplete` (la réponse de l'IA doit être complète) → enregistrement (cascade) → GENERATED « Generated by AI » → historique |
| `createManually` | `checkCanCreateQuiz` → calcul → N questions vides → enregistrement → GENERATED « Created manually » → historique. **Aucun appel à l'IA** |
| `update` | règle 7 → `checkStructure` seulement (quiz incomplet accepté) → photo avant → `clear()` + **`flush()`** + recréation → historique |
| `validate` | règle 8 → `checkComplete` sur le quiz **enregistré** (`questionsOf`) → VALIDATED |
| `importFromExcel` | `checkCanCreateQuiz` → `QuizExcelService.readQuestions` (tout ou rien) → nombre = celui du fichier, durée = `durationMinutes` → enregistrement → GENERATED « Imported from Excel » → historique. **Aucun appel à l'IA** |
| `checkCanCreateQuiz` | règles 1 à 3, partagées par la génération, la création manuelle et l'import |
| `checkStructure` / `checkComplete` | **structure** (nombre de questions, 4 réponses, indice valide ou vide) / **contenu complet** (énoncé, 4 réponses remplies, une bonne réponse) |
| `totalLessonMinutes`, `numberOfQuestions`, `durationMinutes` | calculs ; règles en **constantes** (`QUESTIONS_PER_HOUR`, `MIN_QUESTIONS`, `MINUTES_PER_QUESTION`) |
| `trainingContent` | texte envoyé à l'IA : titre, description, programme, objectifs, modules, leçons (type, durée), noms des PDF |
| `snapshot` | photo pour l'historique ; la bonne réponse est marquée d'une `*` |

`Math.round(210 / 60.0 * 2)` : le `60.0` force un calcul à virgule (`210 / 60` donnerait 3).

### `QuizController`
5 adresses, aucune règle (tout est dans le service), dont `POST .../import` (multipart, champ `file`). Le modèle est dans `QuizTemplateController` : `GET /api/quiz/import-template` (adresse qui ne dépend d'aucune formation).

### `StatusHistoryService`
+ `changeQuizStatus(quizId, code)`, `changeQuizStatus(quizId, code, comment)` (origine du quiz) et `getQuizStatusCode(quizId)`.

---

## 11.7 L'appel à Gemini (`GeminiQuizAiClient`)

| Étape | Code |
|---|---|
| 1. Requête | `contents` (PDF puis consigne) + `generationConfig` : `responseMimeType: application/json`, **`responseSchema`** (forme de `QuestionData`), `temperature` (0.7, lu dans `lms.ai.gemini.temperature`) |
| 2. Appel | `RestClient.builder().baseUrl(url).build()`, `POST /{model}:generateContent`, en-tête **`x-goog-api-key`** |
| 3. Réponse | texte JSON lu avec un `JsonMapper` qui **ignore les champs inconnus** → `candidates[0].content.parts[0].text` → `QuestionData[]` |

**`responseSchema`** impose à Gemini un JSON exactement de la forme attendue : réponse fiable et facile à lire. **`temperature`** règle la créativité (0 = identique, 1 = très varié).

**Les erreurs :**
| Erreur | Traitement | Message utilisateur |
|---|---|---|
| **503** (modèle surchargé) | **3 essais**, attente de 2 s puis 4 s (`log.warn`) ; réglables dans `lms.ai.gemini.max-attempts` et `wait-millis` | « The AI service is busy right now… » |
| **429** (quota) | arrêt | « The AI quota has been reached… » |
| autre erreur HTTP | détail dans le journal (`log.error` avec le message de Google) | « The AI service is unavailable… » |
| réseau | journal | même message |
| JSON illisible | — | « The AI response is not valid… » |

L'utilisateur voit un message simple ; le **détail technique** va dans le **journal du serveur**. L'ordre des `catch` va du plus précis au plus général.

**Journal détaillé (facultatif) :** `logging.level.com.spoonconsulting.lms.ai: DEBUG` affiche la consigne envoyée et la réponse brute ; jamais la clé ni le contenu des PDF. Remettre `INFO` ensuite.

---

## 11.8 Traçabilité

| Historique | Contenu |
|---|---|
| `admin_action_history` (`QUIZ`) | **Create** = ce que l'IA a proposé ; **Update** = chaque correction de l'admin (`numberOfQuestions`, `durationMinutes`, `questions` en texte) |
| `quiz_status_history` | GENERATED, puis VALIDATED, avec l'admin et les dates. Le **commentaire** de la ligne GENERATED donne l'**origine** : « Generated by AI » ou « Created manually » (vide pour les quiz créés avant cette évolution) |

L'historique reste lisible même après une suppression technique du quiz (pas de clé étrangère vers les éléments).

**Non enregistré :** la consigne envoyée, la réponse brute, les générations échouées, le modèle utilisé (amélioration possible : colonne `ai_model`).

---

### Création manuelle : pourquoi pas de migration
- **Statut** : on garde GENERATED (« quiz créé, à relire ») ; l'origine est dans la colonne `comment`, qui existait déjà.
- **Questions vides** : la base n'a que des `NOT NULL` (`question.statement TEXT`, `answer.text VARCHAR(500)`,
  `answer.is_correct BOOLEAN DEFAULT FALSE`) et aucun `CHECK` : une chaîne vide `''` est acceptée, et
  « aucune bonne réponse » = `is_correct = false` partout. La règle « une bonne réponse » est vérifiée en Java, à la validation.
- **Adresse** : `POST /api/trainings/{id}/quiz/manual` (201).

## 11.9 Tests

**`requests/quiz.http`** (avec la fausse IA) : NOT_GENERATED et calcul, génération (201), deuxième génération (400), quiz GENERATED, mauvais nombre de questions (400), question incomplète (400 + `fieldErrors`), validation (200 puis 400), correction d'un quiz validé (400), formation inexistante (404), historique.

Pour rejouer : `DELETE FROM quiz WHERE training_id = N;` (cascade sur questions, réponses, statuts) — **en développement uniquement**.

**Tests unitaires `QuizServiceTest`** (Mockito : repositories, services, **IA** et module de fichiers simulés) :
| Test | Règle |
|---|---|
| `generate_whenQuizAlreadyExists_isRefused` | génération unique ; l'IA n'est **pas appelée** (`verify(..., never())`) |
| `generate_trainingWithoutLesson_isRefused` | au moins une leçon |
| `generate_computesQuestionsAndDurationFromLessons` | 210 min → 7 questions, 11 min (`ArgumentCaptor`) |
| `generate_sendsUploadedPdfsToAi` | les PDF importés sont envoyés à l'IA (étape 12) |
| `update_validatedQuiz_isRefused` | quiz validé non modifiable |

---

**Import Excel** : `QuizExcelServiceTest` (13 tests : fichier valide, lignes vides, minuscules, nombres, plusieurs erreurs
listées avec leur ligne, réponse trop longue, lettre manquante, mauvais en-têtes, 7e colonne, 0 et 101 questions, 50 erreurs
listées au maximum, faux fichiers, fichier absent ou trop gros, modèle) et `QuizImportTest` (5 tests : quiz enregistré avec le
nombre du fichier et sa durée, statut et commentaire ; fichier invalide → rien enregistré ; quiz existant, formation archivée
ou sans leçon → refus **sans lire le fichier**). `QuizServiceTest` n'a pas changé.
Fichiers d'exemple : `requests/quiz-import-valid.xlsx` (7 questions) et `requests/quiz-import-errors.xlsx` (6 erreurs) ; cas I1 à I8 de `quiz.http`.

---

## 11.10 Problèmes rencontrés

| Problème | Cause | Solution |
|---|---|---|
| `No qualifying bean of type 'RestClient.Builder'` | Spring ne fournit pas cet outil dans la configuration du projet | la classe crée elle-même `RestClient` et `JsonMapper` |
| Gemini : **404** sur `gemini-2.5-flash` | modèle visible dans la liste mais fermé aux nouvelles clés | test réel de plusieurs modèles ; choix d'un modèle stable qui répond |
| Gemini : **503** « high demand » | surcharge du niveau gratuit | essais automatiques + modèle configurable |
| Essais automatiques sans effet | modifications non enregistrées / pas recompilées | `clean compile` + redémarrage complet |

---

## 11.11 Questions possibles du jury

**Pourquoi un format aussi strict pour l'import ?** Un fichier strict se vérifie simplement et sans ambiguïté ; le modèle
téléchargeable évite les erreurs. Toutes les erreurs sont listées en une fois, avec leur ligne : on corrige le fichier en un passage.

**Pourquoi « tout ou rien » ?** Un quiz à moitié importé serait faux et difficile à repérer. Soit le fichier est entièrement bon, soit rien ne change.

**Pourquoi pas de nouveau statut pour un quiz créé à la main ?** Le cycle de vie est le même (créé → relu → validé). L'origine est une information, pas un état : elle est dans le commentaire de l'historique des statuts. Pas de migration.

**Pourquoi la validation vérifie-t-elle ce que l'IA vérifiait déjà ?** Un quiz peut maintenant être enregistré à moitié rempli. La règle « quiz complet » est donc vérifiée au moment où elle compte : avant qu'il devienne définitif.

**Le parcours avec l'IA a-t-il changé ?** Non : une réponse incomplète de l'IA est toujours refusée à la génération (`checkComplete`), et les tests existants repassent.

**Pourquoi Gemini et pas Claude ?** Gemini gratuit pour le prototype (données fictives) ; Claude, fourni par l'entreprise, en production. Le fournisseur est interchangeable : une classe et une ligne de configuration.

**Et si l'IA se trompe ?** Sa réponse est vérifiée avant enregistrement, et l'admin relit, corrige et valide toujours le quiz. L'historique garde la version de l'IA et les corrections.

**Pourquoi une génération unique ?** C'est une règle de l'entreprise : le quiz est relu puis figé ; on évite de régénérer et de perdre les corrections.

**Comment testez-vous sans dépendre de l'IA ?** Mockito remplace l'IA dans les tests unitaires ; la fausse IA sert au développement et à la démonstration hors ligne.

**Et si Internet coupe pendant la soutenance ?** `provider: fake`, ou un quiz déjà généré et validé.

---

## 11.12 Import d'un quiz depuis un fichier Excel

Pour reprendre un quiz **existant** (Spoon en a déjà) sans le ressaisir. Apache POI (déjà utilisé pour les exports) lit le fichier.

| Élément | Contenu |
|---|---|
| Adresses | `POST /api/trainings/{id}/quiz/import` (multipart, champ `file`, 201) ; `GET /api/quiz/import-template` (le modèle) |
| Configuration | `lms.quiz.import.max-size-mb: 2`, `lms.quiz.import.max-questions: 100` |
| Service | `QuizExcelService` : `readQuestions(file)` (lecture stricte) et `buildTemplate()` (modèle : en-têtes en gras, ligne figée, une ligne d'exemple) |

**Vérifications, dans l'ordre :**
1. **Le fichier** : présent, 2 Mo maximum, commence par la signature **ZIP** (`PK`), car un `.xlsx` est un ZIP, et POI arrive à l'ouvrir
   comme classeur. On ne fait **pas confiance à l'extension** (comme pour les PDF). Un `.xls`, un fichier protégé ou renommé est refusé :
   « This file is not a valid Excel file (.xlsx) ».
2. **Les en-têtes** (ligne 1 de la **première feuille**) : exactement `Question, Answer A, Answer B, Answer C, Answer D, Correct answer`,
   dans cet ordre (espaces autour et majuscules ignorés), et rien après la 6e colonne. Sinon : le message rappelle le format attendu.
3. **Chaque ligne** : les lignes entièrement vides sont ignorées. Une erreur par problème, avec le **numéro de ligne Excel** :
   « Line 3: the question is empty », « Line 4: Answer C is empty », « Line 4: Answer B is longer than 500 characters »,
   « Line 5: the correct answer must be A, B, C or D ». La lettre est lue sans tenir compte des majuscules et des espaces.
   Les colonnes après la 6e sont ignorées. Une cellule est lue comme Excel l'affiche (un nombre 42 → « 42 » ; une formule → son dernier résultat).
4. **Le nombre** : « The file contains no question » ; « The file contains 120 questions: 100 maximum ».
5. **Tout ou rien** : au moins une erreur → **400**, rien n'est enregistré.

**La réponse d'erreur** : `ErrorResponse` a un champ **`details`** (liste de textes, `null` pour les autres erreurs), rempli à partir de
`BusinessException(message, details)`. Au plus 50 erreurs sont listées, puis « … and N more errors ».

```json
{ "status": 400, "message": "The file contains 6 errors. Nothing was imported.",
  "details": ["Line 3: the question is empty", "Line 4: Answer C is empty", "…"] }
```

**Pas de limite pour l'énoncé** : comme pour la génération et la création manuelle (colonne `TEXT`) ; 500 caractères par réponse.

**Limite connue** : au-delà de 20 Mo, le fichier est arrêté par la limite générale de Spring (`spring.servlet.multipart.max-file-size`)
avant notre vérification.
