# Projet LMS – Liste des modules et fonctionnalités

✅ = fait · ⬜ = à faire

---

## 1. Dashboard
- ✅ Voir les indicateurs clés (formations, formateurs, entreprises, sessions, learning paths)
- ✅ Voir les formations par statut et par catégorie
- ✅ Voir le top des formateurs par charge de travail
- ✅ Voir l'alerte des sessions sans formateur
- ✅ Voir les prochaines sessions
- ✅ Voir les formations récemment ajoutées

## 2. Entreprises
- ✅ Lister les entreprises (recherche, filtres, KPI, pagination)
- ✅ Créer une entreprise (avec ses identifiants fiscaux selon le pays)
- ✅ Modifier une entreprise
- ✅ Désactiver / réactiver une entreprise
- ✅ Désactiver une entreprise désactive aussi ses formateurs (alerte avant, blocage si une session a lieu dans les 2 jours)
- ✅ Voir l'historique des modifications d'une entreprise

## 3. Formateurs
- ✅ Lister les formateurs (recherche, filtres, KPI, pagination)
- ✅ Créer un formateur externe (rattaché à une entreprise active)
- ✅ Modifier un formateur externe
- ✅ Désactiver / réactiver un formateur
- ✅ Voir l'historique des modifications d'un formateur
- ✅ Voir la fiche détaillée d'un formateur (informations, statut, formations, sessions)
- ✅ Exporter les formateurs affichés en Excel (filtres appliqués)
- ✅ Ajouter un formateur interne depuis Salesforce (et modifier sa spécialité)

## 4. Formations
- ✅ Créer une formation (informations, public cible, compétences, modules, leçons, pièces jointes)
- ✅ Lister le catalogue (recherche, filtres, KPI, pagination)
- ✅ Voir le détail d'une formation (présentation, modules et leçons)
- ✅ Modifier une formation
- ✅ Publier une formation
- ✅ Archiver une formation
- ✅ Republier une formation archivée
- ✅ Dupliquer une formation
- ✅ Affecter / retirer des formateurs
- ✅ Voir l'historique des affectations de formateurs
- ✅ Voir l'historique (créations, modifications, changements de statut)
- ✅ Voir les sessions d'une formation (onglet Sessions) et en planifier une
- ✅ Exporter la fiche d'une formation en PDF
- ✅ Joindre de vrais PDF aux leçons, et les afficher dans la fiche de la formation

## 5. Quiz IA
- ✅ Générer un quiz par l'IA pour une formation (une seule fois)
- ✅ Calculer le nombre de questions et la durée selon la durée des leçons
- ✅ Générer les questions à partir des PDF de la formation
- ✅ Relire et modifier les questions proposées
- ✅ Valider le quiz
- ✅ Voir le quiz d'une formation

## 6. Learning paths
- ✅ Créer un parcours (sections ordonnées, formations publiées)
- ✅ Lister les parcours (recherche, filtre, KPI, pagination)
- ✅ Voir le contenu d'un parcours (sections et formations)
- ✅ Modifier un parcours
- ✅ Publier un parcours
- ✅ Archiver un parcours
- ✅ Republier un parcours archivé
- ✅ Voir l'historique (créations, modifications, changements de statut)

## 7. Sessions
- ✅ Créer une session (dates, mode, places, salle ou lien, formateurs)
- ✅ Lister les sessions (recherche, filtres, KPI, pagination)
- ✅ Modifier une session planifiée
- ✅ Annuler une session (avec un motif)
- ✅ Replanifier une session annulée
- ✅ Passage automatique en cours puis terminée selon les dates
- ✅ Voir l'historique (créations, modifications, changements de statut)
- ✅ Exporter les sessions affichées en Excel (filtres appliqués)
- ⬜ Empêcher qu'un formateur soit sur deux sessions en même temps

## 8. Authentification
- ✅ Se connecter avec son compte Salesforce
- ✅ Se déconnecter
- ✅ Accès aux pages et à l'API réservé aux admins connectés
- ✅ Voir quel admin a fait chaque action dans les historiques
