# Étape 19 – Version isolée (backend) : sans Salesforce, sans connexion, sans invitations

Branche Git : `isolation`. Cette version du code ne dépend d'**aucun service extérieur de l'entreprise** :
ni Salesforce (connexion de l'admin, formateurs internes), ni serveur d'emails (invitations de calendrier).
Le reste de l'application est identique à la branche principale.

## 1. Base de données séparée : `lms_db_isolation`
Cette branche a **sa propre base** (`spring.datasource.url` dans `application.yaml`) :
après V12, la structure n'est plus celle de la branche principale, qui garde `lms_db`.
- Création, une seule fois : `createdb -U postgres lms_db_isolation`.
- Au premier démarrage, Flyway construit tout (V1 à V12, vues, données de référence) et
  `InitialAdminCreator` crée l'admin initial (`config/secrets.yaml`).
- Données de démonstration : `psql -v ON_ERROR_STOP=1 -U postgres -d lms_db_isolation -f docs\demo_data.sql`.
- **Après chaque changement de branche : `.\mvnw.cmd clean`** avant de démarrer. Sinon le dossier
  `target/` peut garder une copie de `V12__remove_salesforce.sql` et l'appliquer à `lms_db`.

## 2. Ce qui a été retiré

| Fonction retirée | Code supprimé | Étape d'origine |
|---|---|---|
| Connexion de l'admin avec Salesforce (OAuth 2.0, PKCE) | `config/SecurityConfig`, `security/AdminLoginSuccessHandler`, `security/CurrentAdminService`, `controller/AuthController`, `dto/auth/CurrentAdminDto`, dépendance `spring-boot-starter-security-oauth2-client`, configuration `spring.security.oauth2` | 13 |
| Import des formateurs internes depuis Salesforce | package `salesforce/` (`SalesforceClient`, `SalesforceApiClient`, `SalesforceEmployee`), `dto/trainer/InternalTrainerRequest`, routes `GET /api/trainers/internal/candidates` et `POST /api/trainers/internal` | 14 |
| Synchronisation des formateurs internes (bouton + tâche de nuit) | `TrainerSyncService`, `TrainerSyncScheduler`, `dto/trainer/SyncResultDto`, route `POST /api/trainers/sync-salesforce`, configuration `lms.salesforce.*` | 14 |
| Invitations de calendrier (.ics par email) | `SessionInvitationService`, ses 4 appels dans `TrainingSessionController`, dépendance `spring-boot-starter-mail`, configuration `spring.mail` et `lms.mail`, `config/mail.example.yaml` | 9 (section 9.11) |

Tests supprimés : `AdminLoginSuccessHandlerTest`, `TrainerSyncTest`, `SessionInvitationServiceTest`,
`SessionInvitationFromNameTest`, les 4 tests `createInternal_…` de `TrainerServiceTest`
et le test « se désactiver soi-même » de `AdminServiceTest`.

## 3. Ce qui change

### Plus de connexion
- **Plus de Spring Security** du tout : l'API est ouverte, aucune page de connexion.
- Personne n'est connecté : `AuditService` et `StatusHistoryService` enregistrent un **auteur vide**
  (`admin_id = null`, `changed_by_admin_id = null`). La base l'acceptait déjà (colonnes facultatives).
  Le journal d'activité et l'historique affichent « — » comme auteur.
- `AdminService` : la règle « un admin ne peut pas se désactiver lui-même » est retirée
  (il n'y a plus d'admin connecté). La règle « au moins un admin actif » reste.
- `InitialAdminCreator` reste : il crée le premier admin à partir de `config/secrets.yaml`.

### Formateurs
- Seuls des **formateurs externes** sont créés.
- Les formateurs internes déjà en base resteraient affichés ; seule leur **spécialité** est modifiable
  (`PUT /api/trainers/{id}/internal`, inchangé).
- `TrainerService` : plus de `getInternalCandidates`, `createInternal`, `updateFromSalesforce`,
  `deactivateFromSalesforce`, ni des règles propres à Salesforce. La désactivation est inchangée.
- L'export Excel des formateurs n'a plus la colonne « Salesforce ID » (10 colonnes).

### Migration `V12__remove_salesforce.sql`
```sql
DROP VIEW IF EXISTS v_trainer_list;
ALTER TABLE trainer DROP COLUMN salesforce_employee_id;   -- supprime aussi l'index de V8
```
La vue `v_trainer_list` utilisait la colonne : on la supprime d'abord, puis Flyway la recrée
sans la colonne (fichier `R__v_trainer_list.sql` modifié). Entités modifiées : `Trainer`,
`TrainerListView` ; DTO : `TrainerDetailDto`, `TrainerListDto`.

### Configuration
- `application.yaml` : base `lms_db_isolation` ; plus de `spring.security.oauth2`, `spring.mail`,
  `lms.frontend-url`, `lms.mail`, `lms.salesforce`. Seul `config/secrets.yaml` est encore importé (admin initial).
- `config/secrets.example.yaml` : seulement l'admin initial.
- `CorsConfig` : plus de `allowCredentials` (plus de cookie de session).

### Tests manuels
`requests/*.http` : plus de ligne `Cookie: JSESSIONID=…` ni de variable `@session` ;
`salesforce.http` supprimé ; requêtes d'import et de synchronisation retirées de `trainers.http`.
