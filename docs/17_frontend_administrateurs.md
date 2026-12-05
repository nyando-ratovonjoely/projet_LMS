# Étape 17 – Gestion des administrateurs (frontend)

Une seule page, **Administrators**, sur le modèle de la liste des formateurs : la liste, le filtre par statut,
la pagination, l'ajout dans une petite fenêtre, l'activation / désactivation et l'historique.

---

## 17.1 Les fichiers

| Fichier | Statut | Rôle |
|---|---|---|
| `services/adminService.js` | créé | `getAdmins`, `createAdmin(email)`, `deactivateAdmin(id)`, `activateAdmin(id)` |
| `views/admins/AdminListView.vue` | créé | la page (liste + fenêtre d'ajout + fenêtre d'historique) |
| `router/index.js` | modifié | route `/administrators` |
| `components/layout/Sidebar.vue` | modifié | lien **Administrators** (un seul lien, sans sous-menu, même style que Dashboard) |

Aucun nouveau composant : la pagination (`Pagination.vue`) et l'historique (`HistoryTimeline`, `HistoryTable`) sont réutilisés.

---

## 17.2 La page `AdminListView`

| Zone | Contenu |
|---|---|
| En-tête | titre « Administrators » + bouton **Add administrator** |
| Filtres | recherche (nom, email) + statut (All / Active Only / Inactive Only) + Reset |
| Tableau | initiales + nom (« You » sous sa propre ligne), email, statut (pastille), date d'ajout, actions |
| Actions | **History** (horloge) ; **Disable / Enable** (caché sur la ligne de l'admin connecté) |
| Pagination | 10 lignes, sur la liste filtrée (`pagedAdmins = filteredAdmins.slice(...)`) |

- **Disable caché sur sa propre ligne** : `currentAdmin.value.id === admin.id` (`currentAdmin` vient d'`authService`,
  rempli par `/api/auth/me`). Le backend refuse quand même (« You cannot deactivate your own account »).
- Après une activation / désactivation : la liste est rechargée et un message s'affiche (`showToast`).
  Une erreur du backend s'affiche dans le bandeau rouge.

### La fenêtre d'ajout
- Un seul champ : l'**email** (Salesforce). Pas de route séparée.
- **Add** → `createAdmin(email)` → liste rechargée, fenêtre fermée, message « Administrator added. ».
- Erreur : affichée **sous le champ** : `getFieldErrors(error).email` (format, email déjà utilisé, email invalide),
  sinon le message général.
- Le prénom et le nom ne sont pas saisis : le backend les déduit de l'email (`jean-paul.randria@` → Jean-Paul Randria).

### La fenêtre d'historique
Même fenêtre que pour les formateurs :
```html
<HistoryTimeline status-only entity="ADMIN" :entity-id="historyAdmin.id" />
<HistoryTable entity="ADMIN" :entity-id="historyAdmin.id" :labels="historyLabels" />
```
- en haut : les changements de statut (« Active → Inactive », avec l'auteur) ;
- en dessous : la création (prénom, nom, email).

---

## 17.3 La connexion côté frontend

Rien n'a changé dans le code : un admin désactivé pendant sa session reçoit **401** à sa requête suivante ;
l'intercepteur de `api.js` (déjà existant) le renvoie à `/login`. Un admin inactif qui essaie de se connecter
arrive sur `/login?error=not_admin`, avec le même message qu'un compte qui n'est pas admin.

---

## 17.4 Tests manuels

1. Menu **Administrators** → la liste, avec sa propre ligne marquée « You » et sans bouton Disable.
2. **Add administrator** → `prenom.nom@…` → la ligne apparaît (prénom et nom en majuscules), statut Active.
3. Ajouter le même email (même avec des majuscules) → message sous le champ.
4. Ajouter `prenomnom@…` → « The email must be in the form firstname.lastname@… » sous le champ.
5. **Disable** sur l'admin ajouté → statut Inactive ; **Enable** → Active.
6. **History** → « Deactivated », « Reactivated » avec ton nom, et la création.

---

## 17.5 Question possible du jury

**Pourquoi cacher le bouton Disable alors que le backend refuse déjà ?** Pour ne pas proposer une action impossible.
La vraie règle reste dans le backend : on ne fait jamais confiance au navigateur.
