# CONTEXT — LMS Spoon Consulting

## Titre du projet
Développement du cœur administratif d'une plateforme de gestion de l'apprentissage

## Contexte
Projet de fin d'études (Licence Informatique). Projet réel pour Spoon Consulting, société de conseil IT présente à Maurice et Madagascar. Le projet se fait en plusieurs phases sur plusieurs mois. Pour la soutenance, on présente la base fonctionnelle.

## Stack technique
- **Backend** : Spring Boot + Spring Security (JWT) + JPA/Hibernate + API REST
- **Frontend** : Vue.js + Vite + Tailwind CSS
- **Base de données** : PostgreSQL (avec JSONB pour l'audit trail)
- **Langage** : Java (back) + JavaScript (front)
- **Conception** : UML + Merise (Power Designer) + BPMN

## Rôles
- **ADMIN** : accès complet, seul à pouvoir publier une formation et attribuer des formateurs
- **TRAINER (Formateur)** : peut créer/éditer ses formations (statut Brouillon uniquement), mêmes écrans que l'admin mais droits restreints

## Règles métier importantes
1. Un formateur crée une formation → statut **Brouillon**
2. Seul l'admin peut passer en **Publié**
3. L'attribution formateur↔formation n'est possible **qu'après publication**
4. Un formateur interne est sélectionné depuis **Salesforce** (API REST OAuth) — pour l'instant implémentation mock
5. Seuls les employés devenus formateurs sont stockés localement (avec leur `salesforce_id`)
6. Un formateur externe est saisi manuellement avec sa société rattachée
7. La publication est refusée si la formation n'a aucun module
8. Statut session : Planifiée → En cours → Terminée / Annulée
9. Nommage auto des sessions : "Batch YYYY-MM-DD"

## Entités principales (base de données)
- `app_user` : compte utilisateur (admin/formateur)
- `role` : ADMIN, TRAINER
- `country` : MU (Maurice +230), MG (Madagascar +261)
- `tax_document` : TAN/BRN (MU), NIF/STAT (MG)
- `grade` : grade RH (Consultant, Senior Consultant, Manager…)
- `sub_group` : sous-groupe RH (G2_Consultant…)
- `employee` : copie locale employé Salesforce (salesforce_id, practice, primary_cluster, grade, sub_group)
- `trainer_type` : INTERNAL / EXTERNAL
- `company` : société partenaire (formateur externe)
- `trainer` : formateur (interne lié à employee, externe lié à company)
- `formation` : cours (statut : DRAFT/PUBLISHED/ARCHIVED, catégorie, jours, mode, niveau…)
- `module` : module d'une formation (séquence)
- `lesson` : leçon d'un module (contenu texte riche)
- `competency` : référentiel de compétences
- `formation_competency` : N-N formation↔compétence + niveau
- `formation_trainer` : N-N formation↔formateur (après publication)
- `training_session` : batch (date début/fin, statut, mode, lien réunion)
- `assessment` : évaluation (note de passage, tentatives, durée)
- `question` : banque de questions (QCM/Vrai-Faux + bonne réponse)
- `learning_path` : parcours (5 standards : Junior Consultant, Senior Consultant, PM, Solution Architect, AI Developer)
- `learning_path_formation` : N-N parcours↔formation + ordre + prérequis
- `audit_log` : journal JSONB (entity_type, entity_id, action, old_values, new_values)

## Pages à développer (dans l'ordre)

### LOGIN & SÉCURITÉ
- [ ] Page de connexion (login) — **Obligatoire**

### SOCLE
- [ ] Layout principal + Sidebar de navigation — **Obligatoire**

### DASHBOARD
- [ ] Dashboard Admin (KPI globaux) — **Obligatoire**

### FORMATEURS
- [ ] Annuaire des formateurs (liste + filtres + KPI + tableau) — **Obligatoire**
- [ ] Formulaire ajout formateur (interne Salesforce + externe + société) — **Obligatoire**
- [ ] Modale édition formateur externe — **Obligatoire**
- [ ] Modale audit trail formateur — **Obligatoire**
- [ ] Fiche détail d'un formateur — Optionnel
- [ ] Import CSV/Excel des formateurs — **Obligatoire**
- [ ] Export Excel de l'annuaire — **Obligatoire**

### ENTREPRISES
- [ ] Liste des sociétés partenaires — Optionnel
- [ ] Formulaire ajout/édition société — Optionnel

### FORMATIONS
- [ ] Liste des formations (filtres + statut + KPI) — **Obligatoire**
- [ ] Formulaire création/édition formation (métadonnées complètes) — **Obligatoire**
- [ ] Page détail formation (onglets : Modules, Compétences, Sessions, Formateurs, Quiz) — **Obligatoire**
- [ ] Éditeur modules et leçons — **Obligatoire**
- [ ] Gestion compétences liées (N-N + niveau) — **Obligatoire**
- [ ] Upload/download supports par leçon — Optionnel

### PUBLICATION & ATTRIBUTION
- [ ] Action publication Brouillon → Publié (bouton + confirmation) — **Obligatoire**
- [ ] Écran attribution formateurs à une formation publiée — **Obligatoire**

### SESSIONS / BATCHES
- [ ] Liste sessions d'une formation (compteur + nommage auto) — **Obligatoire**
- [ ] Formulaire création/édition session — **Obligatoire**

### QUIZ & ÉVALUATIONS
- [ ] Banque de questions (QCM / Vrai-Faux) — **Obligatoire**
- [ ] Formulaire question — **Obligatoire**
- [ ] Écran génération quiz par IA (bouton → propositions → validation) — **Obligatoire**
- [ ] Configuration évaluation / checkpoint — **Obligatoire**

### PARCOURS D'APPRENTISSAGE
- [ ] Liste des parcours (5 standards) — **Obligatoire**
- [ ] Éditeur de parcours (séquencer formations + prérequis) — **Obligatoire**

### INTÉGRATION SALESFORCE
- [ ] Écran recherche/sélection employé Salesforce — **Obligatoire**
- [ ] Page configuration connecteur Salesforce — Optionnel

### AUDIT TRAIL
- [ ] Page historique global des actions — Optionnel

## Ce qui est déjà fait (frontend Vue.js, pas encore branché au backend)
- Annuaire des formateurs (liste + KPI + filtres + modale Edit + modale Audit)
- Formulaire ajout formateur (interne/externe + société + docs fiscaux MU/MG)
- Composant Sidebar (ébauche)

## 2. Charte Graphique & Palette de Couleurs
* **Primary (Deep Emerald Teal) :** `#073F3B` — Utilisation sur les titres principaux et en-têtes de tableau.
* **Secondary (Excellence Teal) :** `#16756F` — Boutons d'action principaux et badges actifs.
* **Signature Accent (Refined Gold) :** `#D6A33A` — Éléments de mise en valeur, badges d'avertissement et accents visuels.
* **Human Accent (Burnished Coral) :** `#D9684A` — Indicateurs de statut inactif, réinitialisation de filtres et accents réseau.
* **Light Background (Porcelain) :** `#F8F6F0` — Fond général de l'application.
* **Light Neutral (Mist) :** `#E7ECE8` — Bordures et séparateurs de cartes.
* **Dark Background (Midnight Teal) :** `#071F20` — Fond des modales et éléments sombres.
* **Dark Neutral (Graphite) :** `#252A29` — Fond de la Sidebar, de l'en-tête de navigation et texte principal.

## Intégration Salesforce
- Les formateurs internes viennent de Salesforce (annuaire RH)
- Attributs récupérés : firstName, lastName, email, practice, primaryCluster, grade, subGroup, startDateActive, endDateActive, isActive, salesforceId
- Stratégie : recherche à la demande via API Salesforce, stockage local uniquement du sous-ensemble "formateurs"
- Interface Java : `EmployeeDirectoryProvider` avec implémentation mock + implémentation Salesforce REST OAuth

## IA — Génération de quiz
- Bouton sur une leçon/formation : "Générer quiz avec l'IA"
- Envoie le contenu texte de la leçon à un LLM via API
- Retourne des QCM (question + options + bonne réponse) en JSON
- L'admin relit, corrige et valide avant enregistrement
- Pattern : "l'IA propose, l'humain valide"

## Notes importantes
- Pas d'export PDF du package complet (trop long) → Export Excel seulement
- Pas de gestion des apprenants pour l'instant (hors périmètre soutenance)
- Les Learning Paths sont obligatoires car présentés en soutenance
- La connexion Salesforce est obligatoire (mock pour dev, réelle pour prod)
- Le projet est extensible : apprenants, certifications, badges, coach IA → phases suivantes
