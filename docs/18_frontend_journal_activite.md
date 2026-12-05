# Étape 18 – Journal d'activité global (frontend)

Une page **Activity Log**, en lecture seule, avec le même style que les autres listes : les filtres en haut, le tableau, la pagination.
**Différence importante :** les filtres et la pagination sont faits par le **backend** (voir le document backend, 18.4).

---

## 18.1 Les fichiers

| Fichier | Statut | Rôle |
|---|---|---|
| `services/activityLogService.js` | créé | `getActivityLog(filters)` : envoie seulement les filtres remplis |
| `views/activity/ActivityLogView.vue` | créé | la page |
| `router/index.js` | modifié | route `/activity-log` |
| `components/layout/Sidebar.vue` | modifié | lien **Activity log** juste sous Dashboard (sans sous-menu, même style) |

`Pagination.vue` est réutilisé tel quel : il reçoit le `total` renvoyé par le backend.

---

## 18.2 La page

| Zone | Contenu |
|---|---|
| Filtres | recherche sur le nom de l'élément ; auteur (admins venant de `GET /api/admins`, inactifs compris, + « System (automatic) ») ; type d'élément ; type d'action (Created, Updated, Status changes) ; dates **From** / **To** ; nombre d'actions ; Reset |
| Tableau | date et heure (« 2 Dec 2026, 14:32 »), auteur, élément (type + nom), action, détail |
| Pagination | 20 lignes par page |

### Le fonctionnement
- Chaque changement de filtre appelle `applyFilters()` : retour à la page 1 et nouvelle demande au backend.
- La recherche est envoyée avec **Entrée** ou en quittant le champ (`v-model.lazy`), pas à chaque lettre.
- Un changement de page appelle `changePage(page)` : seule cette page est demandée.
- **Période par défaut** : au premier chargement, les dates sont vides ; le backend prend les 7 derniers jours et renvoie
  `from` / `to`, que la page affiche dans les champs date. La règle des 7 jours n'est écrite qu'une fois (backend).
- **Reset** vide tous les filtres (donc retour aux 7 derniers jours).

### L'affichage
- **Auteur** : « System » (passage automatique des sessions) en **gris italique** ; « — » pour une autre ligne sans auteur.
- **Action** : « Created », « Updated », ou « Ancien → Nouveau » (ex : « Planned → Cancelled »).
- **Détail** : les noms des champs modifiés, ou le commentaire du statut (motif d'annulation, « Automatic update (dates) »).
- **Nom de l'élément** : un lien vers sa page.

| Élément | Page ouverte |
|---|---|
| Formateur | sa fiche `/trainers/:id` |
| Formation | son détail `/formations/:id` |
| Quiz | le détail de sa formation `/formations/:id` (onglet Quiz) |
| Session | la liste `/sessions` |
| Learning path | la liste `/learning-paths` |
| Entreprise | la liste `/companies` (pas de page de détail) |
| Administrateur | `/administrators` |

Si l'élément n'existe plus, le nom reste en texte simple (« — »).

---

## 18.3 Tests manuels

1. Menu **Activity log** (sous Dashboard) → les 7 derniers jours, dates remplies.
2. Modifier une formation → elle apparaît en haut : « Updated » + les champs modifiés.
3. Désactiver une entreprise → « Active → Inactive ».
4. Annuler une session → « Planned → Cancelled » + le motif.
5. Filtres : auteur, élément, action, dates, recherche ; Reset.
6. « System (automatic) » → seulement les passages automatiques des sessions.
7. Cliquer sur un nom → la bonne page.

---

## 18.4 Question possible du jury

**Pourquoi cette page charge-t-elle page par page, et pas les autres ?** Le journal grandit à chaque action : on ne demande
que les 20 lignes affichées. Les autres listes ont une taille bornée, on les charge en entier et on les découpe dans le navigateur.
