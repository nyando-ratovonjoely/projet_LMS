# 11. Frontend – Quiz IA

## 11.1 Objectif

Permettre à l'admin de **générer** le quiz d'une formation, puis de le **relire**, le **corriger** et le **valider**.

| Endroit | Ce qui s'affiche |
|---|---|
| Page détail → onglet **Quiz** | l'état du quiz et le bouton adapté |
| Page **`/formations/:id/quiz-validation`** | le quiz complet : relecture, correction, validation |

## 11.2 Fichiers

| Fichier | Action |
|---|---|
| `services/quizService.js` | **créé** : `getQuiz`, `generateQuiz`, `updateQuiz`, `validateQuiz` |
| `views/formations/QuizValidationView.vue` | **réécrit** (c'était la maquette sur Pinia) |
| `views/formations/FormationDetailView.vue` | onglet Quiz branché |
| `stores/formations.js`, `data/formations.js` | **supprimés** |
| `main.js`, `package.json` | **Pinia retiré** (`npm uninstall pinia`) |

Aucune route ajoutée : `/formations/:id/quiz-validation` existait déjà.

## 11.3 L'onglet Quiz (page détail)

| État (`quiz.statusCode`) | Affichage |
|---|---|
| `NOT_GENERATED` | « One AI-generated quiz per formation », nombre de questions et durée **prévus** + **Generate Quiz with AI** |
| — sans leçon | « Add at least one lesson… », pas de bouton |
| — formation archivée | « An archived training cannot get a quiz », pas de bouton |
| `GENERATED` | « Quiz generated — waiting for review » + **Review & Validate Quiz** |
| `VALIDATED` | « ✅ Quiz validated » + **View Quiz** |

`loadQuiz()` est appelé au chargement de la page. Après la génération (`confirm` puis `generateQuiz`), `router.push` ouvre directement la page de relecture.

## 11.4 La page du quiz (`QuizValidationView.vue`)

| Donnée | Rôle |
|---|---|
| `quiz` | réponse de l'API (statut, nombre de questions, durée, minutes de leçons, date de génération) |
| `questions` | **copie modifiable** : `{ statement, answers: [4 textes], correctIndex }` |
| `savedJson` | état enregistré, pour détecter les modifications |
| `isEditable` | `statusCode === 'GENERATED'` |
| `hasChanges` | `JSON.stringify(questions) !== savedJson` |

| Zone | Rôle |
|---|---|
| Résumé | badge de statut, questions, durée, minutes de leçons, date de génération |
| NOT_GENERATED | explication du calcul + bouton de génération (« Generating… ») |
| Questions | énoncé (`textarea`), 4 réponses (A–D), **bouton radio** pour la bonne réponse |
| Actions (GENERATED) | « Unsaved changes », **Save Changes** (actif seulement s'il y a des modifications), **Validate Quiz** |
| VALIDATED | message vert, tout en **lecture seule** (`:disabled`) |

**Points clés :**
- `correctIndex = answers.findIndex(a => a.correct)` : conversion API → formulaire.
- Les boutons radio d'une même question partagent le même `name` : **une seule** bonne réponse, comme la règle du backend.
- **Validate** enregistre d'abord les corrections non sauvegardées, puis valide.
- `confirm(...)` avant la génération et la validation : actions **définitives**.

## 11.5 Le retrait de Pinia

La page du quiz était la dernière à utiliser `stores/formations.js`. Après vérification (`Ctrl+Shift+F` : `stores/`, `useFormationsStore`, `pinia`), le store, ses fausses données et Pinia ont été retirés. **Tout le frontend est alimenté par l'API**, sauf `data/internalEmployees.js` (simulation de Salesforce).

`npm uninstall pinia` a signalé des vulnérabilités dans des dépendances : `npm audit fix` (mises à jour compatibles) est sans risque ; **pas** `npm audit fix --force`, qui peut installer des versions majeures et casser le projet.

## 11.6 Tests

| Action | Attendu |
|---|---|
| Onglet Quiz d'une formation avec leçons | valeurs prévues + bouton |
| Generate | page du quiz, GENERATED, vraies questions (Gemini) ou questions d'exemple (fausse IA) |
| Modifier un énoncé, une réponse, la bonne réponse → Save | « Changes saved », conservé après `F5` |
| Vider un énoncé → Save | message rouge en anglais |
| Validate | VALIDATED, lecture seule |
| Formation sans leçon | message, pas de bouton |

## 11.7 Questions possibles du jury

**Pourquoi une copie modifiable des questions ?** L'admin modifie librement sans toucher à la base ; rien n'est enregistré avant **Save Changes**.

**Comment savez-vous qu'il y a des modifications ?** On compare la copie à l'état enregistré, transformés en texte JSON.

**Pourquoi avoir retiré Pinia ?** Il servait à partager de fausses données entre les maquettes. Maintenant, chaque page charge ses données depuis l'API : il n'y a plus rien à partager en mémoire.
