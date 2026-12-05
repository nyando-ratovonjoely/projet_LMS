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
| `NOT_GENERATED` | « One quiz per training », le nombre proposé, les limites (50 avec l'IA, 100 à la main) ; champ **Number of questions** (pré-rempli avec le nombre proposé) et la durée qui suit ; **Generate Quiz with AI**, **Create manually** (envoient le nombre choisi) et **Import from Excel** (nombre du fichier) + lien **Download template** |
| — sans leçon | « Add at least one lesson… », pas de bouton |
| — formation archivée | « An archived training cannot get a quiz », pas de bouton |
| `GENERATED` | « Quiz generated — waiting for review » + **Review & Validate Quiz** |
| `VALIDATED` | « ✅ Quiz validated » + **View Quiz** |

`loadQuiz()` est appelé au chargement de la page. Après la génération (`confirm` puis `generateQuiz`) ou la création manuelle (`confirm` puis `createManualQuiz`, adresse `POST /quiz/manual`), `router.push` ouvre directement la page de relecture.

Dans la page de relecture :
- la case de la date s'appelle **« Created »** (juste dans les deux cas) ;
- une question sans bonne réponse (quiz créé à la main) est chargée avec `correctIndex: null` (et non `-1`, que l'API refuserait) ;
- **Save Changes** accepte un quiz incomplet ; **Validate** affiche le message du backend tant qu'une question est incomplète.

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
| Questions | énoncé (`textarea`), 4 réponses (A–D), **bouton radio** pour la bonne réponse ; **icône supprimer** (confirmation, désactivée s'il ne reste qu'une question) ; bouton **+ Add question** sous la dernière (désactivé au maximum) |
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

### Import depuis Excel
- **Import from Excel** ouvre le choix du fichier (champ `<input type="file" accept=".xlsx">` caché, `importInput.value.click()`).
- Pendant l'envoi : « Importing… », et les trois boutons sont désactivés.
- `importQuiz(trainingId, file)` envoie un `FormData` (champ `file`) ; succès → la page de relecture, comme les autres modes.
- Erreur : un encadré rouge sous les boutons avec le message, puis la **liste des erreurs** (`error.response.data.details`),
  une par ligne du fichier. Le champ fichier est vidé : on peut renvoyer le même fichier après l'avoir corrigé.
- **Download template** : `downloadQuizTemplate()` (`responseType: 'blob'` + lien `<a download>` temporaire, comme les exports).

### Nombre de questions modifiable
- **Onglet Quiz** : `chosenCount` est pré-rempli avec le nombre proposé ; `chosenDuration = Math.ceil(n × minutesPerQuestion)`
  (la valeur vient de l'API). `generateQuiz(id, n)` et `createManualQuiz(id, n)` envoient `{ numberOfQuestions: n }`.
  Le backend revérifie les limites et affiche son message dans le bandeau rouge.
- **Page de relecture** (quiz GENERATED seulement) : `addQuestion()` ajoute `{ statement: '', answers: ['', '', '', ''], correctIndex: null }` ;
  `removeQuestion(index)` supprime après `confirm`. Les cases « Questions » et « Duration » suivent (`shownCount`, `shownDuration`).
  **Save** envoie seulement la liste des questions : le backend recalcule le nombre et la durée.
  Rien de tout ça sur un quiz validé.

## 11.7 Questions possibles du jury

**Pourquoi le navigateur n'envoie-t-il pas le nombre de questions ?** Le backend le recalcule à partir de la liste reçue :
on ne fait pas confiance au navigateur, et il n'y a qu'une source de vérité.

**Que se passe-t-il si l'IA est indisponible ?** L'admin clique sur « Create manually » et saisit le quiz lui-même, dans la même page de relecture.

**Pourquoi une copie modifiable des questions ?** L'admin modifie librement sans toucher à la base ; rien n'est enregistré avant **Save Changes**.

**Comment savez-vous qu'il y a des modifications ?** On compare la copie à l'état enregistré, transformés en texte JSON.

**Pourquoi avoir retiré Pinia ?** Il servait à partager de fausses données entre les maquettes. Maintenant, chaque page charge ses données depuis l'API : il n'y a plus rien à partager en mémoire.
