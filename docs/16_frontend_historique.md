# 16. Frontend – Historique simple des formations, sessions et learning paths

## 16.1 Fichiers

| Fichier | Action |
|---|---|
| `components/history/HistoryTimeline.vue` | **créé** : la liste des actions, réutilisée sur 3 pages |
| `services/historyService.js` | + `getTimeline(entity, id)` |
| `views/formations/FormationDetailView.vue` | bouton **History / Hide history** à côté d'*Export PDF* ; l'historique s'affiche au-dessus du contenu des onglets |
| `views/sessions/SessionListView.vue` | bouton **History** dans les actions de la carte (bloc d'actions désormais toujours visible, pour une session terminée aussi) ; l'historique s'affiche dans la carte |
| `views/learning-paths/LearningPathListView.vue` | bouton **History** dans les actions de l'accordéon ; l'historique s'affiche dessous |

| `views/companies/CompanyListView.vue`, `views/trainers/TrainerListView.vue` | dans la fenêtre *History* : partie **« Status changes »** (`HistoryTimeline` avec `status-only`) **au-dessus** du tableau `HistoryTable`, inchangé |

## 16.2 Le composant `HistoryTimeline.vue`

| Propriété | Rôle |
|---|---|
| `entity`, `entityId` | l'élément (ex : `TRAINING`, 5) |
| `labels` | nom technique d'un champ → libellé lisible (défini dans chaque page à partir des champs réels de l'historique) |
| `statusOnly` | ne garde que les changements de statut ; titre « Status changes », message « No status change yet. », colonnes date / admin / action |

| Affichage | Contenu |
|---|---|
| Une ligne | date et heure, admin, **badge** de l'action, détail |
| *Updated* | les libellés des champs, séparés par des virgules ; `moduleCount` et `lessonCount` ignorés ; un champ sans libellé passe en mots (`maxParticipants` → « Max participants ») |
| Changement de statut | « From → To », et « · Reason: … » pour une annulation |
| États | « Loading... », erreur, « No history yet. » |

**Couleurs des badges :** Created / Published / Republished / Reactivated = `primary` ; Updated = `primary-dark` ; Archived / Cancelled / Deactivated = `coral` ; Back to draft / Started / Replanned = `gold` ; Completed = `ink`.

**Rechargement :** le composant est affiché avec `v-if` : il est recréé, donc l'historique est relu, à chaque ouverture.

## 16.3 Libellés des champs

| Élément | Champs (noms techniques → libellés) |
|---|---|
| Formation | title, description, categoryId (Category), numberOfDays (Days), deliveryModeId (Delivery mode), levelId (Level), providerTypeId (Provider), maxParticipants, outline, outcomes, targetRoleIds (Target population), competencies, trainerIds (Trainers), structure |
| Session | trainingId (Training), startDate, endDate, deliveryModeId, maxParticipants, meetingLink, countryId (Country), roomId (Room), trainerIds (Trainers) |
| Learning path | name, description, structure |

## 16.4 Tests

| Action | Attendu dans *History* |
|---|---|
| Formation créée, modifiée, publiée, archivée, republiée | Republished, Archived, Published, Updated (champs), Created |
| Session annulée puis replanifiée | Replanned, Cancelled (avec le motif) |
| Session passée automatiquement en cours | Started, par « System » |
| Learning path modifié puis publié | Published, Updated (Name, Structure) |
| Formateur désactivé puis réactivé → *History* | « Status changes » : Reactivated, Deactivated (date, admin) ; le tableau habituel en dessous |
| Entreprise jamais désactivée → *History* | « No status change yet. » au-dessus du tableau |

## 16.5 Questions possibles du jury

**Pourquoi un composant commun ?** Le même affichage sert aux trois éléments : un seul code à maintenir.

**Que voit-on pour une action faite avant la connexion Salesforce ?** « — » à la place du nom : l'admin n'était pas encore enregistré à ce moment-là.
