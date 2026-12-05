# 14. Frontend – Formateurs internes avec Salesforce

## 14.1 Fichiers

| Fichier | Action |
|---|---|
| `services/trainerService.js` | + `getInternalCandidates`, `createInternalTrainer`, `updateInternalTrainer` |
| `views/trainers/TrainerFormView.vue` | onglet *Internal* branché sur Salesforce ; modification d'un interne (spécialité seulement) |
| `views/trainers/TrainerListView.vue` | badge **Salesforce**, bouton *Edit* pour tous, libellé « Salesforce ID » dans l'historique |
| `data/internalEmployees.js` | **supprimé** (et le dossier `data/`) : plus aucune donnée en dur |

## 14.2 L'onglet *Internal* (création)

| Élément | Comportement |
|---|---|
| Chargement | « Loading employees from Salesforce... » à l'ouverture de l'onglet |
| Erreur | message du backend (ex : « Unable to connect to Salesforce… ») + bouton **Retry** |
| Recherche | par nom, email, service, poste |
| Liste | nom, numéro d'employé, poste, service, pays, email ; un clic sélectionne l'employé |
| Employé choisi | informations en **lecture seule**, mention « Managed in Salesforce » |
| Specialty | obligatoire, **pré-remplie avec le poste** (`title`), modifiable |
| Création | `createInternalTrainer({ salesforceEmployeeId, specialty })` → retour à la liste |
| Liste vide | « All active employees from Salesforce are already registered as trainers. » |

L'onglet *External* est inchangé.

## 14.3 La modification d'un interne

Informations en lecture seule (« Managed in Salesforce », avec l'Id Salesforce) ; seul le champ **Specialty** est modifiable → `updateInternalTrainer`. Le formulaire reconnaît un interne grâce à l'id du type INTERNAL lu dans `/references` (jamais écrit en dur). Le téléphone d'un interne est affiché tel qu'il est enregistré.

## 14.4 Tests

| Action | Attendu |
|---|---|
| Register New → *Internal* | les 5 employés actifs (pas l'employé désactivé dans Salesforce) |
| Choisir un employé → créer | formateur Internal, badge Salesforce, actif |
| Revenir sur *Internal* | cet employé n'est plus proposé |
| Historique | Create, avec l'admin dans « By » |
| Edit | seule la spécialité est modifiable ; historique Update |
| Désactiver / réactiver, affecter à une formation et à une session | fonctionne comme pour un externe |
| Mauvais secret Salesforce | message clair + Retry |

## 14.5 Questions possibles du jury

**Pourquoi l'admin ne saisit-il pas le nom et l'email ?** Ils appartiennent à Salesforce : on évite les fautes et les doublons.

**Pourquoi pré-remplir la spécialité avec le poste ?** C'est un bon point de départ (« Salesforce Technical Architect »), que l'admin peut ajuster.

---

## 14.6 Synchronisation avec Salesforce (liste des formateurs)

- Bouton secondaire **« Sync with Salesforce »** à côté de « Export to Excel » ; « Syncing... » pendant l'appel
  (`syncTrainersWithSalesforce()` dans `trainerService.js`, `POST /trainers/sync-salesforce`).
- Succès : la liste est rechargée, et une fenêtre affiche le **résumé** : checked, updated, deactivated, unchanged,
  skipped (inactive) ; puis **« To handle »** : le nom (lien vers la fiche du formateur) et la raison.
- Erreur (Salesforce indisponible, aucun employé renvoyé) : le message dans le bandeau rouge habituel ; rien n'a été modifié.
- La même synchronisation tourne chaque nuit (sans auteur : voir le document backend, 14.8).
