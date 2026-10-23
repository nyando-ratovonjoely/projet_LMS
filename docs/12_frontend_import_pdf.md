# 12. Frontend – Import et affichage des PDF

## 12.1 Objectif

- **Joindre** un PDF à une leçon depuis le formulaire de formation.
- **Ouvrir** le PDF depuis le formulaire et depuis la page détail (**aperçu dans la page**).

## 12.2 Fichiers

| Fichier | Action |
|---|---|
| `services/fileService.js` | **créé** : `uploadPdf(file)`, `fileLink(fileUrl)` |
| `views/formations/FormationFormView.vue` | envoi du PDF dès le choix, conservation de `fileUrl`, nom cliquable |
| `views/formations/FormationDetailView.vue` | PDF cliquable dans l'onglet Modules + **fenêtre d'aperçu** |

Tout ce qui concerne les fichiers côté frontend est dans **`fileService.js`**, comme le module `file/` côté backend.

## 12.3 `fileService.js`

| Fonction | Rôle |
|---|---|
| `uploadPdf(file)` | `FormData` avec le champ `file` (même nom que `@RequestParam("file")`), `POST /files` en `multipart/form-data` ; renvoie `{ fileUrl, name, fileExtension, size }` |
| `fileLink(fileUrl)` | adresse complète : `VITE_API_URL + fileUrl` |

## 12.4 Le formulaire de formation

| Élément | Comportement |
|---|---|
| Champ de fichier | `accept=".pdf"`, désactivé pendant l'envoi |
| `handleFileSelect` | envoie le PDF **tout de suite** ; ajoute la pièce jointe avec `fileUrl` ; en cas de refus, message rouge en anglais (non PDF, trop gros, faux PDF) |
| `uploadingKey` | leçon en cours d'envoi → « Uploading... » |
| `event.target.value = ''` | permet de choisir à nouveau le même fichier |
| `fillForm` | recopie `fileUrl` : **le PDF est conservé à la modification** |
| `addExternalLink` | `fileUrl: null` (toutes les pièces jointes ont la même forme) |
| Liste des pièces jointes | nom d'un PDF importé = **lien** (nouvel onglet) |

**Pourquoi envoyer le PDF dès le choix ?** Le formulaire de formation reste en JSON : il n'enregistre que l'**adresse** renvoyée par le module. Contrepartie : un PDF choisi puis abandonné (formulaire non enregistré) reste sur le disque sans être utilisé (nettoyage possible plus tard).

## 12.5 La page détail : l'aperçu

| Pièce jointe | Affichage |
|---|---|
| Lien externe | lien, nouvel onglet |
| **PDF importé** (`fileUrl`) | bouton « nom (PDF) » → **fenêtre d'aperçu** |
| Ancien fichier (sans `fileUrl`) | nom et extension, non cliquable |

| Élément | Rôle |
|---|---|
| `previewFile` | `{ name, url }` du PDF affiché, ou `null` (fenêtre fermée) |
| `openPreview(att)` / `closePreview()` | ouvrir / fermer |
| `<iframe :src="previewFile.url">` | le navigateur affiche le PDF avec **son lecteur intégré** (grâce à `Content-Disposition: inline`) |
| `@click.self="closePreview"` | un clic sur le fond gris ferme la fenêtre, pas un clic dans le PDF |
| « Open in new tab » | lecture en plein écran |

**Avec l'authentification (étape 13) :** l'adresse `/api/files/**` est protégée comme le reste de l'API. L'aperçu et le nouvel onglet fonctionnent quand même : le navigateur envoie le cookie de session, le frontend et le backend étant sur le même site (`localhost`).

## 12.6 Tests

| Action | Attendu |
|---|---|
| Choisir un PDF dans une leçon | « Uploading... », puis la pièce jointe apparaît, nom en lien |
| Fichier non PDF / plus de 10 Mo | message rouge |
| Enregistrer → détail → Modules → clic sur le PDF | fenêtre d'aperçu avec le PDF |
| Edit Course → Update | le PDF est toujours là |
| Duplicate | la copie contient le même PDF |

## 12.7 Questions possibles du jury

**Comment le PDF s'affiche-t-il dans la page ?** Dans une `iframe` : le serveur l'envoie en `inline`, et le navigateur utilise son lecteur PDF intégré.

**Comment le PDF est-il conservé à la modification ?** Le détail renvoie `fileUrl`, le formulaire le garde et le renvoie ; le backend recrée la pièce jointe avec la même adresse.
