# 10. Frontend – Dashboard (statistiques)

*Suite du backend de l'étape 10.*

## 10.1 Objectif

Afficher le tableau de bord avec les vraies données, **sans rien compter dans le navigateur** : la page fait **un seul appel** et affiche les résultats calculés par les vues SQL.

```
DashboardView.vue  →  dashboardService.getDashboard()  →  GET /api/dashboard
```

## 10.2 Fichiers

| Fichier | Action | Rôle |
|---|---|---|
| `services/dashboardService.js` | créé | `getDashboard()` |
| `views/DashboardView.vue` | réécrit | page branchée sur l'API, design inchangé |

Après cette étape, plus aucune page n'utilise Pinia ni `data/`, sauf les deux exceptions volontaires de l'époque (quiz IA en maquette, simulation Salesforce). Le quiz IA a été branché à l'étape 11, et Pinia retiré : seule reste la simulation Salesforce.

---

## 10.3 La page `DashboardView.vue`

### Données
| Donnée | Contenu |
|---|---|
| `dashboard` | réponse complète de l'API |
| `loading`, `errorMessage` | état et erreur |
| `kpi` (computed) | raccourci vers `dashboard.kpi` |

### États de la page
- `loading` → « Loading... »
- erreur → message rouge
- sinon → `<template v-else>` avec tout le contenu : les valeurs calculées ne sont lues que lorsque les données existent.

### Valeurs calculées (seulement des additions et des pourcentages)
| Valeur | Calcul |
|---|---|
| `activeTrainings` | publiées + brouillons |
| `activeTrainers` | internes + externes actifs |
| `percent(value, total)` | pourcentage arrondi (0 si le total est nul) |
| `statusBreakdown` | 3 barres : Published, Draft, Archived |
| `categoryBreakdown` | une barre par catégorie, par rapport aux formations non archivées |
| `topTrainers` | le premier (le plus chargé) = 100 %, les autres proportionnels |
| `batchLabel(session)` | « Batch AAAA-MM-JJ » |
| `trainingStatusClass(code)` | couleur du badge (vert / jaune / rouge) |

### Les blocs
| Bloc | Données |
|---|---|
| 5 cartes KPI | `kpi.*`, `activeTrainings`, `activeTrainers` |
| Alerte « Sessions without a trainer » | `kpi.sessionsWithoutTrainer` + `dashboard.sessionsWithoutTrainer` (lien vers la page Sessions) |
| Formations par statut / par catégorie | `statusBreakdown`, `categoryBreakdown` |
| Top formateurs | `topTrainers` (initiales, barre, nombre de formations et de sessions) |
| Prochaines sessions | `dashboard.upcomingSessions` (lien vers la formation) |
| Formations récentes | `dashboard.recentTrainings` (badge de statut) |

---

## 10.4 Syntaxes utilisées

| Syntaxe | Exemple | Signification |
|---|---|---|
| `:style="{ width: x + '%' }"` | barres | largeur calculée à partir d'une valeur |
| `condition ? a : b` | `percent` | évite une division par zéro |
| `{ ...row, percent }` | `topTrainers` | copie un objet en lui ajoutant une propriété |
| `<template v-else>` | contenu | regroupe des blocs sans ajouter de balise |
| `.charAt(0)` | initiales | premier caractère d'un texte |

---

## 10.5 Vérification

| Bloc | Attendu |
|---|---|
| Formations | publiées + brouillons du catalogue |
| Trainers | formateurs actifs |
| Companies | total et actives de la liste des entreprises |
| Sessions | non annulées ; « without trainer » = alerte |
| Learning Paths | parcours non archivés et formations couvertes |
| Top formateurs | affecter un formateur → il monte dans le classement |
| Prochaines sessions | PLANNED, à partir d'aujourd'hui, de la plus proche à la plus lointaine |

---

## 10.6 Questions possibles du jury

**Pourquoi la page ne compte-t-elle rien ?** Les comptages sont faits par la base (plus juste et plus rapide) ; la page ne calcule que la longueur des barres.

**Pourquoi un seul appel ?** Le dashboard s'affiche d'un coup, sans attendre plusieurs réponses, et sans télécharger les listes complètes.

**D'où vient l'alerte des sessions sans formateur ?** De la vue des KPI (le nombre) et de la vue des sessions (les 4 premières) ; un clic mène à la page Sessions pour affecter un formateur.
