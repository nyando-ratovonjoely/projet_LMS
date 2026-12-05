# Projet LMS – Règles de gestion par module

---

## Règles générales (tous les modules)

1. On ne supprime jamais un élément : on le **désactive**, l'**archive** ou l'**annule**. Tout est réversible.
2. Chaque création et chaque modification est enregistrée dans l'**historique du contenu**, avec seulement les champs modifiés (ancienne et nouvelle valeur).
3. Chaque changement de statut est enregistré dans l'**historique des statuts** : une nouvelle ligne est ajoutée, rien n'est écrasé.
4. Le statut actuel d'un élément est toujours **le dernier statut enregistré**.
5. On ne peut pas passer un élément au statut qu'il a déjà (ex : publier une formation déjà publiée).
6. Toute valeur choisie dans une liste (pays, catégorie, mode, niveau…) doit **exister** dans la base.
7. Les emails sont enregistrés **en minuscules**, et leur unicité ne tient pas compte des majuscules.

---

## Entreprises

1. Le nom, l'email et le pays sont obligatoires.
2. L'email d'une entreprise est **unique**.
3. Les identifiants fiscaux dépendent du **pays** de l'entreprise (ex : NIF et STAT à Madagascar, BRN et TAN à Maurice).
4. Un même type d'identifiant fiscal ne peut être saisi **qu'une seule fois** par entreprise.
   Un même identifiant fiscal (**même type et même valeur**) n'appartient qu'à **une seule entreprise** :
   la valeur est comparée sans espaces et sans tenir compte des majuscules (« 3001 234 567 » = « 3001234567 »).
   Message affiché sous le champ : « This NIF is already used by another company. »
   En modification, l'entreprise peut garder son propre identifiant. La base le garantit aussi (index unique, V10).
5. Une nouvelle entreprise est **active**.
6. Une entreprise peut être réactivée à tout moment ; sa **réactivation ne réactive pas** ses formateurs.
7. **Désactiver une entreprise désactive aussi tous ses formateurs actifs**, en une seule opération (tout ou rien).
8. La désactivation est **refusée** si un formateur actif de l'entreprise anime une session **planifiée ou en cours**
   qui a lieu **aujourd'hui ou dans les 2 jours suivants** (début ≤ aujourd'hui + 2 et fin ≥ aujourd'hui).
   Il faut d'abord le remplacer sur ces sessions. Le délai (2 jours) est réglé dans `application.yaml`
   (`lms.trainers.deactivation-notice-days`).
9. Sinon, chaque formateur actif est **retiré de ses sessions planifiées à venir** (après ce délai) et de **toutes
   ses formations**, puis passe **INACTIVE**. Les sessions terminées et annulées gardent leurs formateurs.
   Les formateurs déjà inactifs ne sont pas touchés.
10. Avant de désactiver, l'admin voit les conséquences (formateurs, formations, sessions) dans une fenêtre d'alerte.

---

## Connexion de l'admin

1. L'admin se connecte **avec son compte Salesforce** : le LMS ne stocke aucun mot de passe.
2. Seuls les admins **enregistrés dans le LMS** (par leur email) et **actifs** peuvent entrer ; un autre compte Salesforce, ou un admin inactif, est refusé avec le même message.
3. Sans connexion, **aucune donnée** n'est accessible (API et PDF compris).
4. Chaque action est enregistrée avec **l'admin qui l'a faite**.
5. Un admin **désactivé pendant qu'il est connecté** est refusé dès sa requête suivante, et renvoyé à la page de connexion.

---

## Administrateurs

1. Un admin est ajouté avec **son email seulement** (celui de son compte Salesforce).
2. Le **prénom** et le **nom** sont déduits de l'email : prénom = avant le premier point, nom = le reste (les points suivants deviennent des espaces) ; chaque mot commence par une majuscule, les tirets sont gardés (`jean-paul.randria@…` → Jean-Paul Randria).
3. Un email **sans point avant @** est refusé (« The email must be in the form firstname.lastname@… »).
4. L'email est enregistré en **minuscules** et doit être **unique**, quel que soit le statut de l'admin.
5. Un nouvel admin a le rôle **ADMIN** et le statut **ACTIVE**. Le rôle n'est utilisé par aucune règle : tous les admins ont les mêmes droits.
6. Un admin n'est **jamais supprimé ni modifié** : il est **désactivé**, puis éventuellement **réactivé**.
7. Un admin **ne peut pas se désactiver lui-même**, et il reste toujours **au moins un admin actif**.
8. La création et chaque changement de statut sont tracés dans l'historique, avec l'**auteur**.
9. Limite : l'email n'est pas vérifié dans Salesforce ; s'il est faux, la personne ne pourra pas se connecter.

---

## Formateurs

1. Le prénom, le nom, l'email, le pays et la spécialité sont obligatoires.
2. L'email d'un formateur est **unique**.
3. Un formateur **externe** doit être rattaché à une entreprise.
4. Cette entreprise doit être **active** (sauf si c'est déjà son entreprise actuelle).
5. Un nouveau formateur est **actif**.
6. La désactivation d'un formateur est **refusée** s'il anime une session **planifiée ou en cours** qui a lieu
   **aujourd'hui ou dans les 2 jours suivants** (même règle que pour une entreprise) : il faut d'abord le remplacer.
7. Sinon, il est **retiré de ses sessions planifiées à venir** et de **toutes ses formations**, puis passe INACTIVE.
   Les sessions terminées et annulées gardent leurs formateurs. Un formateur inactif ne peut plus être affecté.
8. Un formateur **externe** ne peut être **réactivé** que si son entreprise est **active** (« reactivate it first »).
   Un formateur interne (sans entreprise) peut toujours être réactivé. La réactivation ne le réaffecte à rien.
9. **Synchronisation avec Salesforce** (bouton « Sync with Salesforce » et tâche de nuit) : pour chaque formateur **interne actif**,
   le prénom, le nom, l'email, le téléphone et le pays sont mis à jour s'ils ont changé dans Salesforce. La **spécialité n'est
   jamais modifiée** (elle appartient au LMS). Chaque changement est tracé dans l'historique.
10. Un formateur interne qui n'est **plus actif dans Salesforce** est **désactivé**, avec la même règle que la désactivation
    manuelle (règles 6 et 7). S'il anime une session dans les 2 jours, il **reste actif** et apparaît « à traiter ».
11. Un formateur interne **déjà inactif** n'est **jamais réactivé** automatiquement, même si son compte Salesforce est actif.
12. Si le nouvel email est déjà utilisé par un autre formateur, le formateur **n'est pas modifié** (à traiter). Un pays inconnu
    du LMS est ignoré (le pays actuel est gardé). Si Salesforce ne répond pas, ou ne renvoie aucun employé, **rien n'est modifié**.
13. Chaque formateur est traité séparément : une erreur sur l'un n'empêche pas de traiter les autres.
14. Limite : la synchronisation de **nuit** n'a pas d'auteur ; ses changements s'affichent « — » dans les historiques et le journal.

---

### Formateurs internes (Salesforce)
- Un formateur interne est un **employé actif** de l'entreprise dans Salesforce (avec un numéro d'employé).
- Ses informations (nom, email, téléphone, pays) viennent de **Salesforce** ; seule sa **spécialité** est saisie et modifiable dans le LMS.
- Un employé ne peut devenir formateur **qu'une seule fois**.
- Son **pays** doit exister dans le LMS, et son email ne doit pas être déjà utilisé.
- Un formateur interne n'a **pas d'entreprise**.

---

## Formations

### Création et modification
1. Le titre, la catégorie, le nombre de jours, le mode, le niveau et le fournisseur sont obligatoires.
2. Le nombre de jours est supérieur à 0, avec une décimale au maximum (ex : 0,5).
3. Une compétence ne peut être ajoutée **qu'une seule fois** par formation.
4. Chaque module et chaque leçon ont un titre ; chaque leçon a un type et une durée d'au moins 1 minute.
5. Une pièce jointe de type **lien** doit avoir une adresse.
6. Une nouvelle formation est en **brouillon (DRAFT)**.
7. Une formation **publiée** doit toujours garder **au moins une leçon**.
8. Une formation **archivée** qui est modifiée **repasse en brouillon**.

### Publication
9. Une formation déjà publiée ne peut pas être publiée à nouveau.
10. Une formation **sans aucune leçon** ne peut pas être publiée.
11. Une formation archivée peut être **republiée** (mêmes règles).

### Archivage
12. Une formation déjà archivée ne peut pas être archivée à nouveau.
13. Une formation qui a des sessions **planifiées ou en cours** ne peut pas être archivée.
14. Une formation qui fait partie d'un **learning path publié** ne peut pas être archivée.

### Duplication
15. La copie reprend **tout** le contenu (informations, public cible, compétences, modules, leçons, pièces jointes).
16. La copie est en **brouillon**, avec le titre « (Copy) » et la date du jour.
17. Les formateurs affectés **ne sont pas copiés**.

### Affectation des formateurs
18. Les formateurs ne peuvent être affectés qu'à une formation **publiée**.
19. Le formateur doit être **actif**.
20. Un formateur ne peut être affecté **qu'une seule fois** à la même formation.
21. Les formateurs d'une formation sont une **liste de référence**, pas une obligation : **retirer** un formateur d'une formation
    ne touche pas à ses sessions (il garde celles qu'il anime déjà). Le formulaire de session permet d'ailleurs de choisir
    des formateurs qui ne sont pas affectés à la formation.

---

## Learning paths

1. Le nom est obligatoire ; un parcours contient **au moins une section**.
2. Chaque section a un titre et **au moins une formation**.
3. Seules les formations **publiées** peuvent être ajoutées.
4. Une formation ne peut apparaître **qu'une seule fois** dans tout le parcours.
5. Les sections et les formations gardent l'**ordre** choisi.
6. Un nouveau parcours est en **brouillon**.
7. Un parcours **archivé** qui est modifié **repasse en brouillon**.
8. Un parcours ne peut être publié que si **toutes ses formations sont encore publiées**.
9. Un parcours archivé peut être **republié** (mêmes règles).

---

## Sessions

### Création et modification
1. La formation, la date de début, la date de fin et le mode sont obligatoires.
2. Seules les formations **publiées** peuvent avoir des sessions.
3. La date de début **ne peut pas être passée**.
4. La date de fin est **égale ou postérieure** à la date de début.
5. Le nombre de places ne dépasse pas celui prévu par la formation.
6. En **présentiel** ou en **hybride** : le pays et la salle sont obligatoires, la salle doit être **dans ce pays**, et les places ne dépassent pas sa **capacité**.
7. En **virtuel** ou en **hybride** : le lien de réunion est obligatoire.
8. Chaque formateur doit être **actif**, et ne peut être ajouté **qu'une fois** à la session.
   Un formateur ne peut pas **animer deux sessions aux mêmes dates**, et une **salle** ne peut pas être **réservée deux fois** aux mêmes dates (les sessions **annulées** ne comptent pas ; une session qui finit la veille ne gêne pas).
9. Une nouvelle session est **planifiée (PLANNED)**.
10. Seule une session **planifiée** peut être modifiée.
11. La formation d'une session **ne peut pas être changée**.

### Annulation et replanification
12. Un **motif** est obligatoire pour annuler une session.
13. Une session **terminée** ou **déjà annulée** ne peut pas être annulée.
14. Seule une session **annulée** peut être replanifiée.
15. Une session ne peut être replanifiée que si sa formation est **encore publiée**.
16. Une session dont la **date de début est déjà passée** ne peut pas être replanifiée (ses dates ne sont pas changées) : l'admin crée une **nouvelle session**.
    Elle n'est pas replanifiée non plus si sa **salle** ou l'un de ses **formateurs** a été pris entre-temps par une autre session aux mêmes dates.
17. Une session peut être annulée et replanifiée **autant de fois que nécessaire** ; chaque motif est conservé.

### Statuts automatiques
18. Une session **planifiée** passe **en cours** dès que sa date de début est arrivée.
19. Une session **en cours** passe **terminée** le lendemain de sa date de fin.
20. Une session **annulée** ou **terminée** ne change jamais de statut automatiquement.
21. Ces changements sont faits par le **système** (chaque nuit et au démarrage), et tracés dans l'historique des statuts.

### Invitations de calendrier (email)
22. Les formateurs reçoivent une **invitation de calendrier** (.ics) par email dans **4 cas seulement** : création d'une session
    (ses formateurs), formateur **ajouté** à une session (seulement lui), **annulation** (tous ses formateurs, avec le motif),
    **replanification** (tous ses formateurs).
23. Un email n'est envoyé qu'**après** l'enregistrement, et ne bloque **jamais** une opération : en cas d'échec, la session est
    enregistrée et l'erreur est seulement écrite dans le journal. L'envoi est désactivé par défaut (`lms.mail.enabled`).
24. Aucun email pour : un changement de dates ou de lieu, le retrait d'un formateur, les passages automatiques, la cascade de
    désactivation et la synchronisation Salesforce (évolutions possibles).

---

## Import des PDF

1. Seuls les fichiers **PDF** sont acceptés (extension `.pdf` **et** contenu commençant par `%PDF-`).
2. Un PDF fait **10 Mo maximum**.
3. Le PDF est rangé sous un **nom aléatoire** ; on ne peut ouvrir un fichier que par ce nom exact.
4. Une pièce jointe de formation ne peut pointer que vers un PDF **importé par l'application** (adresse `/files/…pdf`).
5. Un PDF reste attaché à la formation lorsqu'elle est **modifiée** ; une formation **dupliquée** pointe vers le même PDF.

---

## Quiz

1. Une formation a **un seul quiz**, créé **une seule fois** : **généré par l'IA** ou **créé à la main** (pas de régénération).
2. La formation doit avoir **au moins une leçon**, et ne pas être **archivée** (dans les deux cas).
3. **Nombre de questions proposé** = 2 par heure de durée réelle des leçons (somme des minutes), **au moins 5**.
   L'admin peut **choisir un autre nombre** avant la création : de **1 à 50** avec l'IA (une génération trop longue risque
   d'échouer), de **1 à 100** pour la création manuelle. Sans choix, le nombre proposé est gardé. L'IA doit renvoyer **exactement** ce nombre.
4. **Durée du quiz** = 1,5 minute par question, arrondie au-dessus.
5. Chaque question a **4 réponses**, dont **exactement une** correcte.
6. La réponse de l'IA est **vérifiée** avant d'être enregistrée ; si elle est invalide, rien n'est enregistré.
7. L'IA se base sur le texte de la formation et sur ses **PDF importés** (10 Mo maximum au total).
8. Tant qu'il n'est pas validé (**GENERATED**), l'admin peut corriger le quiz, **ajouter une question vide** ou **supprimer une
   question**, quelle que soit son origine (IA, à la main, import). Le quiz garde **de 1 à 100 questions** ; à l'enregistrement,
   le nombre de questions et la **durée** sont recalculés à partir des questions, et les numéros restent continus (1, 2, 3…).
9. Un quiz **validé** (**VALIDATED**) est **définitif** : il ne peut plus être modifié.
10. La version proposée par l'IA et chaque correction de l'admin sont conservées dans l'**historique**.
11. **Création manuelle** (« Create manually ») : sans l'IA (utile si Spoon a déjà un quiz, ou si l'IA est indisponible).
    Même nombre de questions (proposé ou choisi) et même durée que la génération ; chaque question a **4 réponses vides** et **aucune
    bonne réponse**. L'admin les remplit ensuite dans la même page de relecture.
12. Un quiz (créé à la main ou par l'IA) peut être **enregistré incomplet** et repris plus tard : seuls le nombre de
    questions (1 à 100) et les 4 réponses par question sont imposés.
13. La **validation** est refusée tant qu'une question n'a pas d'**énoncé**, **4 réponses remplies** et **une bonne réponse**
    (y compris une question **ajoutée** et laissée vide).
14. L'**origine** du quiz est tracée dans l'historique des statuts (ligne GENERATED, avec l'admin et la date) :
    « Generated by AI », « Created manually » ou « Imported from Excel ». Tous restent au statut GENERATED, puis VALIDATED.
15. **Import d'un fichier Excel** (« Import from Excel ») : pour reprendre un quiz existant. Mêmes conditions que la génération
    (un seul quiz, au moins une leçon, formation non archivée). Format **strict** : fichier `.xlsx` de **2 Mo** maximum,
    première feuille, ligne 1 = **Question, Answer A, Answer B, Answer C, Answer D, Correct answer** ; une question par ligne ;
    lettre **A, B, C ou D** (majuscules et espaces ignorés) ; lignes vides ignorées. Un modèle est téléchargeable.
16. Le nombre de questions est celui du **fichier** (de **1 à 100**) ; la durée suit la règle habituelle (1,5 minute par question,
    arrondie au-dessus). Le champ « Number of questions » ne sert pas à l'import.
17. Le fichier doit être **complet** (énoncé, 4 réponses remplies, une lettre valide, 500 caractères maximum par réponse).
    **Tout ou rien** : à la moindre erreur, rien n'est enregistré, et **toutes** les erreurs sont listées avec leur **numéro de ligne**.

---

## Historique

1. Chaque création, modification et changement de statut est enregistré, avec la **date** et l'**admin** (ou « System » pour un changement automatique de session).
2. Pour les formations, sessions et learning paths, l'historique affiche **une ligne par action** : la nature de l'action et, pour une modification, **les champs modifiés** (sans les valeurs, qui restent enregistrées en base).
3. Le statut posé à la création n'apparaît pas séparément : la ligne « Created » le représente.
4. Pour les entreprises et les formateurs, chaque **désactivation** et **réactivation** est visible (date, admin), au-dessus du détail des modifications.
5. Le **journal d'activité** réunit toutes les actions de tous les éléments, de la plus récente à la plus ancienne. Il est en **lecture seule**.
6. Par défaut, le journal montre les **7 derniers jours** (aujourd'hui compris) ; la date de début ne peut pas être après la date de fin.
7. Dans le journal, l'auteur est « **System** » seulement pour les passages automatiques des sessions ; une autre action sans auteur s'affiche « — ».

---

## Exports

1. Les exports Excel (**formateurs**, **sessions**) contiennent **exactement les lignes affichées** dans la liste, **filtres appliqués**, dans le même ordre.
2. Un formateur interne a « Spoon Consulting » comme entreprise dans l'export.
3. Il n'y a rien à exporter quand la liste affichée est vide.
4. La **fiche PDF** d'une formation reprend toutes ses informations, sa structure, ses formateurs et l'état de son quiz (sans les questions).
5. Les exports sont réservés aux **admins connectés**.

---

## Dashboard

1. Les formations, parcours et sessions **archivés ou annulés** ne sont pas comptés dans les totaux.
2. Seuls les formateurs et entreprises **actifs** sont comptés comme actifs.
3. La charge d'un formateur = nombre de **formations** affectées + nombre de **sessions non annulées**.
4. Une formation présente dans plusieurs parcours n'est comptée **qu'une fois**.
5. Les « prochaines sessions » sont les sessions **planifiées** qui commencent aujourd'hui ou plus tard.
6. L'alerte concerne les sessions **planifiées ou en cours** qui n'ont **aucun formateur**.
