# 15. Frontend – Exports (Excel et PDF)

## 15.1 Les boutons

| Page | Bouton | Service | Fichier téléchargé |
|---|---|---|---|
| *Session List* | **Export to Excel** (à côté de *Create Session*) | `exportSessions(ids)` | `sessions-AAAA-MM-JJ.xlsx` |
| *Trainer List* | **Export to Excel** | `exportTrainers(ids)` | `trainers-AAAA-MM-JJ.xlsx` |
| Détail d'une formation | **Export PDF** (à côté de *Edit Course*) | `exportTrainingPdf(id)` | `training-<id>.pdf` |

Même style et même code sur les trois pages.

**Les exports Excel suivent les filtres :** le bouton envoie les **ids de la liste affichée** (`filteredSessions` / `filteredTrainers`, la même liste que le `v-for`), dans l'ordre de l'écran. Il est **désactivé** quand la liste est vide (« No row to export ») ; son `title` indique « Exports the N rows currently displayed ».

## 15.2 Le service

```javascript
export async function exportTrainers(ids) {
  const response = await api.post('/trainers/export', ids, { responseType: 'blob' })
  return response.data
}
```
**`api.post(…, ids, …)`** : la liste des ids est envoyée dans le corps de la requête. **`responseType: 'blob'`** : la réponse est un **fichier** (des octets), et non du JSON. Le cookie de session est envoyé comme pour les autres appels (`withCredentials`).

## 15.3 Le téléchargement

1. Appel du service → un `Blob` (le fichier en mémoire).
2. `URL.createObjectURL(blob)` → une adresse temporaire vers ce fichier.
3. Un lien `<a>` temporaire avec l'attribut **`download`** (nom du fichier) → `click()`.
4. `URL.revokeObjectURL(...)` → libère la mémoire.

**Le nom du fichier est construit côté frontend** (date locale, ou id de la formation) : pas besoin de lire l'en-tête `Content-Disposition`, ce qui évite de modifier le CORS.

| État | Affichage |
|---|---|
| Pendant l'export | bouton désactivé, « Exporting... » |
| Erreur | « Export failed. Please try again. » dans la zone d'erreur de la page (avec `responseType: 'blob'`, le message JSON du backend n'est pas lisible directement : un message générique suffit) |
| Session expirée | l'API répond 401 et l'intercepteur renvoie vers `/login` |

**Pourquoi pas un simple lien `<a href>` vers l'API ?** Le code de téléchargement permet d'afficher « Exporting... » et un message en cas d'erreur, et de choisir le nom du fichier.

## 15.4 Tests

| Action | Attendu |
|---|---|
| *Session List* → filtres → Export to Excel | exactement les sessions affichées, dans le même ordre, quel que soit leur statut |
| *Trainer List* → filtres → Export to Excel | exactement les formateurs affichés ; internes avec « Spoon Consulting » |
| Filtres sans résultat | bouton désactivé, « No row to export » |
| Détail d'une formation complète → Export PDF | toutes les sections et le pied de page |
| Détail d'un brouillon presque vide → Export PDF | les textes de remplacement |
| Après Logout, l'adresse d'un export | 401 |

## 15.5 Questions possibles du jury

**Que fait `URL.createObjectURL` ?** Il crée une adresse temporaire vers un fichier en mémoire, pour pouvoir le télécharger comme un fichier venant d'un lien.

**L'export suit-il les filtres de la page ?** Oui : il contient exactement les lignes affichées, car la page envoie leurs ids au backend.
