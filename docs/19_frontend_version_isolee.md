# Étape 19 – Version isolée (frontend) : sans Salesforce, sans connexion, sans invitations

Branche Git : `isolation`. Voir aussi `19_backend_version_isolee.md` (base `lms_db_isolation`).

## 1. Plus de connexion
- **Supprimés** : `views/LoginView.vue` (bouton « Sign in with Salesforce »), `services/authService.js`,
  `assets/Salesforce Logo.jpg`.
- `router/index.js` : plus de route `/login`, plus de vérification avant chaque page (`beforeEach`).
  L'application s'ouvre directement sur le tableau de bord.
- `services/api.js` : plus de `withCredentials` (cookie de session) ni d'intercepteur 401 → `/login`.
- `components/layout/Sidebar.vue` : plus de pied de menu avec le nom de l'admin et le bouton de déconnexion.
- `views/admins/AdminListView.vue` : plus de mention « You » ; le bouton Disable est sur toutes les lignes ;
  sous-titre « Administrators of the LMS », champ « Email » (au lieu de « Salesforce email »).

## 2. Formateurs
- `services/trainerService.js` : plus de `getInternalCandidates`, `createInternalTrainer`, `syncTrainersWithSalesforce`.
- `views/trainers/TrainerFormView.vue` : plus d'étape 1 « Select classification » ni de liste des employés
  Salesforce. « Add trainer » affiche directement le formulaire du formateur **externe**.
  La modification d'un formateur interne existant (spécialité seule) est gardée, sans mention de Salesforce.
- `views/trainers/TrainerListView.vue` : plus de bouton « Sync with Salesforce » ni de fenêtre de résumé.
- `views/trainers/TrainerDetailView.vue` : plus de « · Salesforce » ni de ligne « Salesforce ID ».

## 3. Ce qui reste
Les textes de démonstration qui parlent de Salesforce **comme sujet de formation**
(ex : « Salesforce Administrator Essentials », liens Trailhead) sont des contenus métier,
pas une connexion à Salesforce : ils sont gardés.
