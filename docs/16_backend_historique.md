# 16. Backend – Historique simple (formations, sessions, learning paths) et statuts des entreprises et formateurs

## 16.1 Objectif (EF-6.2)

Afficher, pour une **formation**, une **session** ou un **learning path**, un historique **simple** : **une ligne par action**, avec la date, l'admin, la nature de l'action et un court détail.

```
28/10/2026 14:32   Nyando Ratovonjoely   Published     Draft → Published
28/10/2026 14:20   Nyando Ratovonjoely   Updated       Title, Outline, Structure
25/10/2026 09:15   Nyando Ratovonjoely   Updated       Trainers
20/10/2026 11:02   Nyando Ratovonjoely   Created
```

**Pourquoi pas les anciennes et nouvelles valeurs ?** Un champ est enregistré en entier : enlever une lettre dans le programme (*outline*) donnerait deux longs textes presque identiques. Le cahier des charges demande « la date et la **nature** de l'action » : on affiche donc **les noms des champs modifiés**. Les valeurs restent **enregistrées en base** (`admin_action_field_change`) et peuvent être retrouvées si besoin.

Les **entreprises** et les **formateurs** gardent leur tableau détaillé (`HistoryTable`, champs courts), et leur fenêtre *History* affiche en plus, **au-dessus**, leurs **changements de statut** (Deactivated / Reactivated). Le **quiz** n'a pas d'historique affiché (ses deux historiques sont enregistrés).

## 16.2 Adresse

`GET /api/history/{entity}/{entityId}/timeline` → `List<TimelineEntryDto>` — pour `TRAINING`, `TRAINING_SESSION`, `LEARNING_PATH`, `COMPANY`, `TRAINER` ; autre élément (`QUIZ`) → 400 (« History timeline is not available for this element ») ; élément inexistant → 404. L'adresse existante `GET /api/history/{entity}/{entityId}` ne change pas.

```java
public record TimelineEntryDto(
        Instant date,
        String adminName,           // nom de l'admin, "System" ou "—"
        String action,              // "Created", "Updated", "Published", "Cancelled"...
        List<String> changedFields, // pour "Updated" : noms techniques des champs (le frontend met les libellés)
        String fromStatus,          // libellé de l'ancien statut (changement de statut)
        String toStatus,            // libellé du nouveau statut
        String reason               // motif d'annulation
) {}
```

## 16.3 Le service `HistoryTimelineService`

Il **fusionne les deux historiques**, puis trie par date **décroissante** (tri stable en cas d'égalité).

### Le contenu (`admin_action_history`)
- réutilise `AuditService.getHistory(...)` ;
- **regroupe les lignes par `actionId`** (une ligne par champ dans la vue → une ligne par action) ;
- CREATE → « **Created** » ; UPDATE → « **Updated** » + la liste des champs modifiés.

### Les statuts (`*_status_history`)
- lit l'historique complet **par `StatusHistoryService`** (`getCompanyStatusHistory`, `getTrainerStatusHistory`, `getTrainingStatusHistory`, `getLearningPathStatusHistory`, `getSessionStatusHistory`), qui s'appuient sur les méthodes `findBy…OrderByChangedAtAscIdAsc` des repositories : **les statuts ne sont lus qu'à un seul endroit** (règle du projet) ;
- les entités de statut n'ont pas de type commun : elles sont converties en une petite ligne interne (record privé), traitée par **une seule boucle** ;
- la **première ligne est ignorée** (le statut posé à la création : « Created » le représente déjà) ;
- le statut précédent est calculé dans la boucle → détail « Ancien → Nouveau » (libellés lus avec `ReferenceDataService.getLabel`).

| Élément | Nouveau statut | Action |
|---|---|---|
| Formation / Learning path | PUBLISHED (depuis DRAFT) | **Published** |
| Formation / Learning path | PUBLISHED (depuis ARCHIVED) | **Republished** |
| Formation / Learning path | ARCHIVED | **Archived** |
| Formation / Learning path | DRAFT (élément archivé modifié) | **Back to draft** |
| Session | IN_PROGRESS | **Started** |
| Session | COMPLETED | **Completed** |
| Session | CANCELLED | **Cancelled** (+ le **motif**) |
| Session | PLANNED (après CANCELLED) | **Replanned** |
| Entreprise / Formateur | INACTIVE | **Deactivated** |
| Entreprise / Formateur | ACTIVE (après INACTIVE) | **Reactivated** |

**Admin :** son nom ; « **System** » si `admin_id` est vide et que le commentaire est « Automatic update (dates) » (constante `AUTOMATIC_COMMENT` de `TrainingSessionService`) ; « — » pour les actions antérieures à la connexion.

**Petites méthodes privées :** `contentAction`, `statusAction`, `statusAdminName`, `checkSupported`, `checkExists`.

## 16.4 Tests

`HistoryTimelineServiceTest` (Mockito) : formation créée, modifiée, publiée → Published, Updated, Created (la ligne DRAFT initiale n'apparaît pas) ; archivée puis publiée → Archived, Republished ; session → Cancelled avec motif, Replanned, Started par « System » ; formateur désactivé puis réactivé → Reactivated, Deactivated ; `QUIZ` → 400.

Fichiers `.http` : requêtes TIMELINE dans `trainings.http`, `sessions.http` (avec un cas 400 sur `QUIZ`), `learning-paths.http`, `companies.http` et `trainers.http`.

## 16.5 Questions possibles du jury

**Pourquoi ne pas afficher les valeurs modifiées ?** Elles sont illisibles pour les textes longs ; le cahier des charges demande la date et la nature de l'action. Les valeurs restent en base.

**Comment sont réunis les deux historiques ?** Le service lit les deux, les transforme en lignes du même format, puis les trie par date.

**Où voit-on qui a désactivé un formateur ?** Dans sa fenêtre *History* : la partie « Status changes » montre chaque désactivation et réactivation, avec la date et l'admin.

**Pourquoi deux affichages (tableau détaillé et ligne par action) ?** Pour les entreprises et les formateurs, les champs sont courts : on montre les valeurs. Pour les formations, sessions et learning paths, certains champs sont de longs textes : on montre la nature de l'action et les champs modifiés. Toutes les valeurs restent en base.

**Pourquoi ignorer le premier statut ?** Il est posé en même temps que la création : sans cela, chaque élément aurait deux lignes au même moment (« Created » et « Draft »).
