-- =====================================================================
-- DONNÉES DE DÉMONSTRATION — LMS Spoon Consulting (Madagascar et Maurice)
-- =====================================================================
-- À lancer APRÈS demo_reset.sql, backend arrêté :
--     $env:PGCLIENTENCODING = "UTF8"
--     psql -v ON_ERROR_STOP=1 -U postgres -d lms_db -f docs\demo_reset.sql
--     psql -v ON_ERROR_STOP=1 -U postgres -d lms_db -f docs\demo_data.sql
--
-- Les données sont créées COMME SI l'admin les avait saisies dans l'application :
--   - historique du contenu (Created / Updated) avec les mêmes "photos" que les services Java ;
--   - historique des statuts (publication, archivage, désactivation, annulation, replanification…) ;
--   - passages automatiques des sessions (sans admin, "Automatic update (dates)").
--
-- Contenu : 12 entreprises, 18 formateurs externes, 20 formations, 7 parcours,
--           36 sessions d'août à décembre 2026.
-- Les actions de l'admin sont datées d'avril au 14 novembre 2026. Le statut des sessions
-- (terminée, en cours, planifiée) est calculé selon le jour où le script est lancé.
--
-- Formateurs créés : EXTERNES uniquement. Les formateurs INTERNES (importés depuis Salesforce
-- par l'application) sont affectés s'ils existent (idéal : au moins 10 ; s'il y en a moins,
-- certains sont réutilisés ; s'il n'y en a aucun, ces affectations sont ignorées).
-- Tout est dans une transaction : en cas d'erreur, rien n'est enregistré.
-- =====================================================================

BEGIN;

-- =====================================================================
-- 1. OUTILS (fonctions temporaires, supprimées à la fin de la connexion)
-- =====================================================================

-- Id d'une valeur de référence à partir de son code
CREATE FUNCTION pg_temp.ref(tbl text, c text) RETURNS smallint AS $$
DECLARE r smallint;
BEGIN
    EXECUTE format('SELECT id FROM %I WHERE code = $1', tbl) INTO r USING c;
    IF r IS NULL THEN RAISE EXCEPTION 'Référence introuvable : % %', tbl, c; END IF;
    RETURN r;
END $$ LANGUAGE plpgsql;

CREATE FUNCTION pg_temp.country(abbr text) RETURNS bigint AS $$
    SELECT id FROM country WHERE abbreviation = abbr;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.room(n text) RETURNS bigint AS $$
    SELECT id FROM room WHERE name = n;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.adm() RETURNS bigint AS $$
    SELECT id FROM admin ORDER BY id LIMIT 1;
$$ LANGUAGE sql;

-- Valeur d'une clé dans une "photo" {clé1, valeur1, clé2, valeur2…}
CREATE FUNCTION pg_temp.arr_get(arr text[], k text) RETURNS text AS $$
DECLARE i int;
BEGIN
    FOR i IN 1 .. COALESCE(array_length(arr, 1), 0) BY 2 LOOP
        IF arr[i] = k THEN RETURN arr[i + 1]; END IF;
    END LOOP;
    RETURN NULL;
END $$ LANGUAGE plpgsql;

-- ---------- Les "photos" (mêmes champs et même format que les méthodes snapshot() Java) ----------

CREATE FUNCTION pg_temp.snap_company(cid bigint) RETURNS text[] AS $$
DECLARE r text[]; tx record;
BEGIN
    SELECT ARRAY['name', name, 'email', email, 'phone', phone, 'address', address,
                 'countryId', country_id::text, 'brief', brief]
    INTO r FROM company WHERE id = cid;
    FOR tx IN SELECT tax_id_type_id, value FROM company_tax_id WHERE company_id = cid ORDER BY id LOOP
        r := r || ARRAY['taxId_' || tx.tax_id_type_id, tx.value];
    END LOOP;
    RETURN r;
END $$ LANGUAGE plpgsql;

CREATE FUNCTION pg_temp.snap_trainer(tid bigint) RETURNS text[] AS $$
    SELECT ARRAY['firstName', first_name, 'lastName', last_name, 'email', email, 'phone', phone,
                 'countryId', country_id::text, 'companyId', company_id::text, 'specialty', specialty,
                 'salesforceEmployeeId', salesforce_employee_id]
    FROM trainer WHERE id = tid;
$$ LANGUAGE sql;

-- Structure d'une formation, ex : "Module (Leçon [THEORY, 60min], Leçon [PRACTICE, 90min, Lien]) | Module (...)"
CREATE FUNCTION pg_temp.training_structure(tid bigint) RETURNS text AS $$
    SELECT COALESCE(string_agg(md.txt, ' | ' ORDER BY md.position), '')
    FROM (
        SELECT m.position,
               m.title || ' (' || COALESCE((
                   SELECT string_agg(
                              l.title || ' [' || lt.code || ', ' || l.duration_minutes || 'min'
                              || COALESCE(', ' || (SELECT string_agg(a.name, ' + ' ORDER BY a.position)
                                                   FROM lesson_attachment a WHERE a.lesson_id = l.id), '')
                              || ']', ', ' ORDER BY l.position)
                   FROM lesson l JOIN lesson_type lt ON lt.id = l.lesson_type_id
                   WHERE l.module_id = m.id), '') || ')' AS txt
        FROM module m WHERE m.training_id = tid
    ) md;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.snap_training(tid bigint) RETURNS text[] AS $$
    SELECT ARRAY[
        'title', t.title, 'description', t.description, 'categoryId', t.category_id::text,
        'numberOfDays', t.number_of_days::text, 'deliveryModeId', t.delivery_mode_id::text,
        'levelId', t.level_id::text, 'providerTypeId', t.provider_type_id::text,
        'maxParticipants', t.max_participants::text, 'outline', t.outline, 'outcomes', t.outcomes,
        'targetRoleIds', COALESCE((SELECT string_agg(r.target_role_id::text, ',' ORDER BY r.target_role_id::text COLLATE "C")
                                   FROM training_target_role r WHERE r.training_id = tid), ''),
        'competencies', COALESCE((SELECT string_agg(c.competency_id || ':' || c.competency_level_id, ','
                                                    ORDER BY (c.competency_id || ':' || c.competency_level_id) COLLATE "C")
                                  FROM training_competency c WHERE c.training_id = tid), ''),
        'trainerIds', COALESCE((SELECT string_agg(x.trainer_id::text, ',' ORDER BY x.trainer_id::text COLLATE "C")
                                FROM training_trainer x WHERE x.training_id = tid), ''),
        'moduleCount', (SELECT COUNT(*) FROM module m WHERE m.training_id = tid)::text,
        'lessonCount', (SELECT COUNT(*) FROM lesson l JOIN module m ON m.id = l.module_id WHERE m.training_id = tid)::text,
        'structure', pg_temp.training_structure(tid)]
    FROM training t WHERE t.id = tid;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.snap_session(sid bigint) RETURNS text[] AS $$
    SELECT ARRAY[
        'trainingId', s.training_id::text, 'startDate', s.start_date::text, 'endDate', s.end_date::text,
        'deliveryModeId', s.delivery_mode_id::text, 'maxParticipants', s.max_participants::text,
        'meetingLink', s.meeting_link, 'countryId', s.country_id::text, 'roomId', s.room_id::text,
        'trainerIds', COALESCE((SELECT string_agg(x.trainer_id::text, ',' ORDER BY x.trainer_id::text COLLATE "C")
                                FROM session_trainer x WHERE x.training_session_id = sid), '')]
    FROM training_session s WHERE s.id = sid;
$$ LANGUAGE sql;

-- Structure d'un parcours, ex : "Section (Formation A, Formation B) | Section (Formation C)"
CREATE FUNCTION pg_temp.snap_path(pid bigint) RETURNS text[] AS $$
    SELECT ARRAY['name', p.name, 'description', p.description, 'structure',
        COALESCE((SELECT string_agg(sec.txt, ' | ' ORDER BY sec.position) FROM (
            SELECT s.position, s.title || ' (' || COALESCE((
                SELECT string_agg(t.title, ', ' ORDER BY st.position)
                FROM learning_path_section_training st JOIN training t ON t.id = st.training_id
                WHERE st.learning_path_section_id = s.id), '') || ')' AS txt
            FROM learning_path_section s WHERE s.learning_path_id = pid) sec), '')]
    FROM learning_path p WHERE p.id = pid;
$$ LANGUAGE sql;

-- ---------- L'historique du contenu (comme AuditService) ----------

-- Création : toutes les valeurs de départ (sauf les valeurs vides)
CREATE FUNCTION pg_temp.log_create(entity text, eid bigint, at timestamptz, snap text[]) RETURNS void AS $$
DECLARE hid bigint; i int;
BEGIN
    INSERT INTO admin_action_history (admin_id, action_type_id, entity_name, entity_id, action_date)
    VALUES (pg_temp.adm(), pg_temp.ref('action_type', 'CREATE'), entity, eid, at)
    RETURNING id INTO hid;
    FOR i IN 1 .. array_length(snap, 1) BY 2 LOOP
        IF snap[i + 1] IS NOT NULL THEN
            INSERT INTO admin_action_field_change (admin_action_history_id, field_name, old_value, new_value)
            VALUES (hid, snap[i], NULL, snap[i + 1]);
        END IF;
    END LOOP;
END $$ LANGUAGE plpgsql;

-- Modification : seulement les champs qui ont changé (rien si aucun changement)
CREATE FUNCTION pg_temp.log_update(entity text, eid bigint, at timestamptz, before text[], after text[]) RETURNS void AS $$
DECLARE hid bigint; i int; old_v text;
BEGIN
    FOR i IN 1 .. array_length(after, 1) BY 2 LOOP
        old_v := pg_temp.arr_get(before, after[i]);
        IF old_v IS DISTINCT FROM after[i + 1] THEN
            IF hid IS NULL THEN
                INSERT INTO admin_action_history (admin_id, action_type_id, entity_name, entity_id, action_date)
                VALUES (pg_temp.adm(), pg_temp.ref('action_type', 'UPDATE'), entity, eid, at)
                RETURNING id INTO hid;
            END IF;
            INSERT INTO admin_action_field_change (admin_action_history_id, field_name, old_value, new_value)
            VALUES (hid, after[i], old_v, after[i + 1]);
        END IF;
    END LOOP;
END $$ LANGUAGE plpgsql;

-- ---------- L'historique des statuts (comme StatusHistoryService) ----------

CREATE FUNCTION pg_temp.st_company(eid bigint, c text, at timestamptz) RETURNS void AS $$
    INSERT INTO company_status_history (company_id, activation_status_id, admin_id, changed_at)
    VALUES (eid, pg_temp.ref('activation_status', c), pg_temp.adm(), at);
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.st_trainer(eid bigint, c text, at timestamptz) RETURNS void AS $$
    INSERT INTO trainer_status_history (trainer_id, activation_status_id, admin_id, changed_at)
    VALUES (eid, pg_temp.ref('activation_status', c), pg_temp.adm(), at);
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.st_training(eid bigint, c text, at timestamptz) RETURNS void AS $$
    INSERT INTO training_status_history (training_id, training_status_id, admin_id, changed_at)
    VALUES (eid, pg_temp.ref('training_status', c), pg_temp.adm(), at);
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.st_path(eid bigint, c text, at timestamptz) RETURNS void AS $$
    INSERT INTO learning_path_status_history (learning_path_id, learning_path_status_id, admin_id, changed_at)
    VALUES (eid, pg_temp.ref('learning_path_status', c), pg_temp.adm(), at);
$$ LANGUAGE sql;

-- Changement de statut d'une session par l'admin (avec un commentaire éventuel, ex : motif)
CREATE FUNCTION pg_temp.st_session(eid bigint, c text, at timestamptz, cmt text) RETURNS void AS $$
    INSERT INTO training_session_status_history (training_session_id, session_status_id, admin_id, changed_at, comment)
    VALUES (eid, pg_temp.ref('session_status', c), pg_temp.adm(), at, cmt);
$$ LANGUAGE sql;

-- ---------- Les actions de l'admin ----------

-- Entreprise : insérer (les identifiants fiscaux s'ajoutent juste après), puis created_company()
CREATE FUNCTION pg_temp.add_company(n text, e text, ph text, addr text, abbr text, brief text, at timestamptz)
RETURNS bigint AS $$
    INSERT INTO company (name, email, phone, address, country_id, brief, created_at, updated_at)
    VALUES (n, lower(e), ph, addr, pg_temp.country(abbr), brief, at, at)
    RETURNING id;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.add_tax_id(cid bigint, type_code text, val text) RETURNS void AS $$
    INSERT INTO company_tax_id (company_id, tax_id_type_id, value)
    SELECT cid, t.id, val FROM tax_id_type t JOIN company c ON c.country_id = t.country_id
    WHERE c.id = cid AND t.code = type_code;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.created_company(cid bigint, at timestamptz) RETURNS void AS $$
BEGIN
    PERFORM pg_temp.log_create('COMPANY', cid, at, pg_temp.snap_company(cid));
    PERFORM pg_temp.st_company(cid, 'ACTIVE', at);
END $$ LANGUAGE plpgsql;

-- Formateur externe
CREATE FUNCTION pg_temp.add_external(fn text, ln text, e text, ph text, abbr text, spec text, cid bigint, at timestamptz)
RETURNS bigint AS $$
DECLARE tid bigint;
BEGIN
    INSERT INTO trainer (trainer_type_id, first_name, last_name, email, phone, country_id, specialty, company_id,
                         created_at, updated_at)
    VALUES (pg_temp.ref('trainer_type', 'EXTERNAL'), fn, ln, lower(e), ph, pg_temp.country(abbr), spec, cid, at, at)
    RETURNING id INTO tid;
    PERFORM pg_temp.log_create('TRAINER', tid, at, pg_temp.snap_trainer(tid));
    PERFORM pg_temp.st_trainer(tid, 'ACTIVE', at);
    RETURN tid;
END $$ LANGUAGE plpgsql;

-- Formation : insérer (public cible, compétences "Nom:NIVEAU"), ajouter modules et leçons, puis created_training()
CREATE FUNCTION pg_temp.add_training(ttl text, descr text, cat text, days numeric, mode text, lvl text,
                                     provider text, maxp int, outl text, outc text,
                                     roles text[], comps text[], at timestamptz)
RETURNS bigint AS $$
DECLARE tid bigint; r text; c text;
BEGIN
    INSERT INTO training (title, description, category_id, number_of_days, delivery_mode_id, level_id,
                          provider_type_id, max_participants, outline, outcomes, created_at, updated_at)
    VALUES (ttl, descr, pg_temp.ref('training_category', cat), days, pg_temp.ref('delivery_mode', mode),
            pg_temp.ref('training_level', lvl), pg_temp.ref('trainer_type', provider), maxp, outl, outc, at, at)
    RETURNING id INTO tid;
    FOREACH r IN ARRAY roles LOOP
        INSERT INTO training_target_role (training_id, target_role_id) VALUES (tid, pg_temp.ref('target_role', r));
    END LOOP;
    FOREACH c IN ARRAY comps LOOP
        INSERT INTO training_competency (training_id, competency_id, competency_level_id)
        SELECT tid, cp.id, pg_temp.ref('competency_level', split_part(c, ':', 2))
        FROM competency cp WHERE cp.name = split_part(c, ':', 1);
    END LOOP;
    RETURN tid;
END $$ LANGUAGE plpgsql;

CREATE FUNCTION pg_temp.add_module(tid bigint, pos int, ttl text) RETURNS bigint AS $$
    INSERT INTO module (training_id, title, position) VALUES (tid, ttl, pos) RETURNING id;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.add_lesson(mid bigint, pos int, ttl text, typ text, mins int) RETURNS void AS $$
    INSERT INTO lesson (module_id, title, position, lesson_type_id, duration_minutes)
    VALUES (mid, ttl, pos, pg_temp.ref('lesson_type', typ), mins);
$$ LANGUAGE sql;

-- Lien externe sur une leçon (les PDF, eux, s'importent par l'application)
CREATE FUNCTION pg_temp.add_link(mid bigint, lesson_pos int, n text, url text) RETURNS void AS $$
    INSERT INTO lesson_attachment (lesson_id, attachment_type_id, external_link, name, position)
    SELECT l.id, pg_temp.ref('attachment_type', 'LINK'), url, n, 1
    FROM lesson l WHERE l.module_id = mid AND l.position = lesson_pos;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.created_training(tid bigint, at timestamptz) RETURNS void AS $$
BEGIN
    PERFORM pg_temp.log_create('TRAINING', tid, at, pg_temp.snap_training(tid));
    PERFORM pg_temp.st_training(tid, 'DRAFT', at);
END $$ LANGUAGE plpgsql;

-- Affecter un formateur à une formation (comme assignTrainer : historique "Updated — Trainers")
CREATE FUNCTION pg_temp.assign_training(tid bigint, trainer bigint, at timestamptz) RETURNS void AS $$
DECLARE b text[];
BEGIN
    IF trainer IS NULL THEN RETURN; END IF;
    b := pg_temp.snap_training(tid);
    INSERT INTO training_trainer (training_id, trainer_id) VALUES (tid, trainer);
    UPDATE training SET updated_at = at WHERE id = tid;
    PERFORM pg_temp.log_update('TRAINING', tid, at, b, pg_temp.snap_training(tid));
END $$ LANGUAGE plpgsql;

-- Parcours : insérer, ajouter sections et formations, puis created_path()
CREATE FUNCTION pg_temp.add_path(n text, descr text, at timestamptz) RETURNS bigint AS $$
    INSERT INTO learning_path (name, description, created_at, updated_at) VALUES (n, descr, at, at) RETURNING id;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.add_section(pid bigint, pos int, ttl text) RETURNS bigint AS $$
    INSERT INTO learning_path_section (learning_path_id, title, position) VALUES (pid, ttl, pos) RETURNING id;
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.add_section_training(sid bigint, tid bigint, pos int) RETURNS void AS $$
    INSERT INTO learning_path_section_training (learning_path_section_id, training_id, position) VALUES (sid, tid, pos);
$$ LANGUAGE sql;

CREATE FUNCTION pg_temp.created_path(pid bigint, at timestamptz) RETURNS void AS $$
BEGIN
    PERFORM pg_temp.log_create('LEARNING_PATH', pid, at, pg_temp.snap_path(pid));
    PERFORM pg_temp.st_path(pid, 'DRAFT', at);
END $$ LANGUAGE plpgsql;


-- ---------- Outils supplémentaires ----------

-- Décalage des dates : semaines entières entre le mardi 17 novembre 2026 (« aujourd'hui » du scénario)
-- et le jour où le script est lancé (chaque session garde son jour de la semaine)
CREATE FUNCTION pg_temp.shift() RETURNS int AS $$
    SELECT GREATEST(0, (CURRENT_DATE - DATE '2026-11-17') / 7 * 7);
$$ LANGUAGE sql;

-- Date et heure d'une action : d('2026-05-04') = 4 mai 2026 à 09:00, d('2026-05-04 14:30') = à 14:30
-- (+ le décalage pg_temp.shift())
CREATE FUNCTION pg_temp.d(txt text) RETURNS timestamptz AS $$
    SELECT CASE WHEN length(txt) = 10 THEN (txt || ' 09:00')::timestamptz ELSE txt::timestamptz END
           + pg_temp.shift() * interval '1 day';
$$ LANGUAGE sql;

-- Formateur interne actif n°n (0, 1, 2…) ; s'il y en a moins, on recommence au premier ; NULL s'il n'y en a aucun
CREATE FUNCTION pg_temp.internal_any(n int) RETURNS bigint AS $$
    SELECT id FROM v_trainer_list
    WHERE trainer_type_code = 'INTERNAL' AND is_active
    ORDER BY id
    OFFSET n % GREATEST((SELECT COUNT(*) FROM v_trainer_list
                         WHERE trainer_type_code = 'INTERNAL' AND is_active), 1)
    LIMIT 1;
$$ LANGUAGE sql;

-- Id d'un formateur externe à partir de son email
CREATE FUNCTION pg_temp.ext(mail text) RETURNS bigint AS $$
    SELECT id FROM trainer WHERE email = lower(mail);
$$ LANGUAGE sql;

-- Plusieurs leçons d'un coup, dans l'ordre : 'Titre|TYPE|minutes'
CREATE FUNCTION pg_temp.add_lessons(mid bigint, items text[]) RETURNS void AS $$
DECLARE i int;
BEGIN
    FOR i IN 1 .. array_length(items, 1) LOOP
        PERFORM pg_temp.add_lesson(mid, i, split_part(items[i], '|', 1), split_part(items[i], '|', 2),
                                   split_part(items[i], '|', 3)::int);
    END LOOP;
END $$ LANGUAGE plpgsql;

-- Entreprise complète : création, 2 identifiants fiscaux, historique, statut ACTIVE
CREATE FUNCTION pg_temp.new_company(n text, e text, ph text, addr text, abbr text, brief text, at timestamptz,
                                    t1 text, v1 text, t2 text, v2 text) RETURNS bigint AS $$
DECLARE cid bigint;
BEGIN
    cid := pg_temp.add_company(n, e, ph, addr, abbr, brief, at);
    PERFORM pg_temp.add_tax_id(cid, t1, v1);
    PERFORM pg_temp.add_tax_id(cid, t2, v2);
    PERFORM pg_temp.created_company(cid, at);
    RETURN cid;
END $$ LANGUAGE plpgsql;

-- Publier une formation, puis lui affecter ses formateurs (le lendemain, une heure d'écart chacun)
CREATE FUNCTION pg_temp.publish(tid bigint, at timestamptz, trainers bigint[]) RETURNS void AS $$
DECLARE k int := 0; x bigint;
BEGIN
    PERFORM pg_temp.st_training(tid, 'PUBLISHED', at);
    FOREACH x IN ARRAY trainers LOOP
        k := k + 1;
        IF x IS NOT NULL AND NOT EXISTS (SELECT 1 FROM training_trainer WHERE training_id = tid AND trainer_id = x) THEN
            PERFORM pg_temp.assign_training(tid, x, at + interval '1 day' + k * interval '1 hour');
        END IF;
    END LOOP;
END $$ LANGUAGE plpgsql;

-- Modifier une formation : appliquer le changement (requête SQL), puis l'historique
CREATE FUNCTION pg_temp.upd_training(tid bigint, at timestamptz, change text) RETURNS void AS $$
DECLARE b text[];
BEGIN
    b := pg_temp.snap_training(tid);
    EXECUTE change USING tid;
    UPDATE training SET updated_at = at WHERE id = tid;
    PERFORM pg_temp.log_update('TRAINING', tid, at, b, pg_temp.snap_training(tid));
END $$ LANGUAGE plpgsql;

-- Session : créée avec ses formateurs, statut PLANNED
CREATE FUNCTION pg_temp.add_session(tid bigint, sd date, ed date, mode text, maxp int,
                                    link text, abbr text, room_name text, trainers bigint[], at timestamptz)
RETURNS bigint AS $$
DECLARE sid bigint; tr bigint;
BEGIN
    INSERT INTO training_session (training_id, start_date, end_date, delivery_mode_id, max_participants,
                                  meeting_link, country_id, room_id, created_at, updated_at)
    VALUES (tid, sd + pg_temp.shift(), ed + pg_temp.shift(), pg_temp.ref('delivery_mode', mode), maxp,
            link, CASE WHEN abbr IS NULL THEN NULL ELSE pg_temp.country(abbr) END,
            CASE WHEN room_name IS NULL THEN NULL ELSE pg_temp.room(room_name) END, at, at)
    RETURNING id INTO sid;
    FOREACH tr IN ARRAY trainers LOOP
        IF tr IS NOT NULL THEN
            INSERT INTO session_trainer (training_session_id, trainer_id) VALUES (sid, tr) ON CONFLICT DO NOTHING;
        END IF;
    END LOOP;
    PERFORM pg_temp.log_create('TRAINING_SESSION', sid, at, pg_temp.snap_session(sid));
    PERFORM pg_temp.st_session(sid, 'PLANNED', at, NULL);
    RETURN sid;
END $$ LANGUAGE plpgsql;

-- Modifier une session (dates, places…) : appliquer le changement, puis l'historique
CREATE FUNCTION pg_temp.upd_session(sid bigint, at timestamptz, change text) RETURNS void AS $$
DECLARE b text[];
BEGIN
    b := pg_temp.snap_session(sid);
    EXECUTE change USING sid;
    UPDATE training_session SET updated_at = at WHERE id = sid;
    PERFORM pg_temp.log_update('TRAINING_SESSION', sid, at, b, pg_temp.snap_session(sid));
END $$ LANGUAGE plpgsql;

-- Passages automatiques (comme la tâche planifiée du backend), selon le jour où le script est lancé :
-- en cours le jour du début à 00:05, terminée le lendemain de la fin à 00:05
CREATE FUNCTION pg_temp.auto(sid bigint) RETURNS void AS $$
DECLARE s date; e date;
BEGIN
    SELECT start_date, end_date INTO s, e FROM training_session WHERE id = sid;
    IF s <= CURRENT_DATE THEN
        INSERT INTO training_session_status_history (training_session_id, session_status_id, admin_id, changed_at, comment)
        VALUES (sid, pg_temp.ref('session_status', 'IN_PROGRESS'), NULL, s + time '00:05', 'Automatic update (dates)');
    END IF;
    IF e < CURRENT_DATE THEN
        INSERT INTO training_session_status_history (training_session_id, session_status_id, admin_id, changed_at, comment)
        VALUES (sid, pg_temp.ref('session_status', 'COMPLETED'), NULL, (e + 1) + time '00:05', 'Automatic update (dates)');
    END IF;
END $$ LANGUAGE plpgsql;


-- =====================================================================
-- 2. LES DONNÉES (dans l'ordre où l'admin les aurait saisies)
-- =====================================================================
DO $$
DECLARE
    -- formateurs internes existants (importés depuis Salesforce)
    i0 bigint := pg_temp.internal_any(0);
    i1 bigint := pg_temp.internal_any(1);
    i2 bigint := pg_temp.internal_any(2);
    i3 bigint := pg_temp.internal_any(3);
    i4 bigint := pg_temp.internal_any(4);
    i5 bigint := pg_temp.internal_any(5);
    i6 bigint := pg_temp.internal_any(6);
    i7 bigint := pg_temp.internal_any(7);
    i8 bigint := pg_temp.internal_any(8);
    i9 bigint := pg_temp.internal_any(9);
    nb_internal int := (SELECT COUNT(*) FROM v_trainer_list WHERE trainer_type_code = 'INTERNAL' AND is_active);
    -- entreprises
    c_tech bigint; c_ocean bigint; c_antsiva bigint; c_iotc bigint; c_ivandry bigint; c_nosy bigint;
    c_vaki bigint; c_toam bigint; c_moka bigint; c_qb bigint; c_cloud bigint; c_gbsc bigint;
    -- formateurs externes
    x_hery bigint; x_voahangy bigint; x_arvind bigint; x_nadia bigint; x_tiana bigint; x_sophie bigint;
    x_mialy bigint; x_fanja bigint; x_rivo bigint; x_lalaina bigint; x_mamy bigint; x_ando bigint;
    x_kevin bigint; x_priya bigint; x_yannick bigint; x_ashwin bigint; x_laura bigint; x_jm bigint;
    -- formations
    t_admin bigint; t_dev bigint; t_sales bigint; t_agile bigint; t_ai bigint; t_gdpr bigint; t_lead bigint;
    t_integ bigint; t_service bigint; t_expc bigint; t_mkt bigint; t_migr bigint; t_req bigint; t_shield bigint;
    t_tab bigint; t_comm bigint; t_change bigint; t_mule bigint; t_infosec bigint; t_nego bigint;
    p bigint; m bigint; sec bigint; s bigint; b text[];
BEGIN
    IF pg_temp.adm() IS NULL THEN
        RAISE EXCEPTION 'Aucun admin : démarre d''abord le backend (admin initial créé depuis secrets.yaml)';
    END IF;
    IF EXISTS (SELECT 1 FROM training) OR EXISTS (SELECT 1 FROM company) THEN
        RAISE EXCEPTION 'La base contient déjà des données : lance d''abord demo_reset.sql';
    END IF;

    -- =================== ENTREPRISES PARTENAIRES (avril - mai) ===================
    c_tech := pg_temp.new_company('Tech Madagascar SARL', 'contact@techmada.mg', '+261 20 22 345 67',
        'Lot II M 85, Antsakaviro, Antananarivo', 'MG',
        'Technology training partner in Madagascar, specialised in agile methods and data compliance.',
        pg_temp.d('2026-04-06'), 'NIF', '3001234567', 'STAT', '62011112015001234');
    c_ocean := pg_temp.new_company('Ocean Digital Ltd', 'hello@oceandigital.mu', '+230 404 1200',
        'Cybercity, Ebene', 'MU',
        'Mauritian consultancy delivering data and AI training for the Indian Ocean region.',
        pg_temp.d('2026-04-09'), 'BRN', 'C15123456', 'TAN', '27123456');
    c_antsiva := pg_temp.new_company('Antsiva Formation', 'contact@antsiva-formation.mg', '+261 34 20 456 78',
        'Analakely, Antananarivo', 'MG',
        'Malagasy training centre for digital marketing and CRM tools.',
        pg_temp.d('2026-04-14'), 'NIF', '4002345678', 'STAT', '85591112016002345');
    c_iotc := pg_temp.new_company('Indian Ocean Training Co', 'info@iotc-training.mu', '+230 211 5500',
        'Royal Street, Port Louis', 'MU',
        'Management and leadership training provider.',
        pg_temp.d('2026-04-22'), 'BRN', 'C18098765', 'TAN', '27654321');
    c_ivandry := pg_temp.new_company('Ivandry Business Academy', 'contact@ivandry-academy.mg', '+261 20 22 610 45',
        'Immeuble Fitaratra, Ivandry, Antananarivo', 'MG',
        'Business school offering communication, negotiation and soft-skills programmes for companies.',
        pg_temp.d('2026-05-04'), 'NIF', '5003456789', 'STAT', '85491112017003456');
    c_nosy := pg_temp.new_company('Nosy Data Solutions', 'info@nosydata.mg', '+261 20 23 455 10',
        'Rue Ravoninahitriniarivo, Ankorondrano, Antananarivo', 'MG',
        'Data consultancy specialised in business intelligence, dashboards and data migration.',
        pg_temp.d('2026-05-07'), 'NIF', '6004567890', 'STAT', '62021112018004567');
    c_vaki := pg_temp.new_company('Vakinankaratra Digital', 'hello@vakinankaratra-digital.mg', '+261 20 44 912 33',
        'Avenue de l''Indépendance, Antsirabe', 'MG',
        'Digital agency producing e-learning content and video tutorials.',
        pg_temp.d('2026-05-11'), 'NIF', '7005678901', 'STAT', '73111112019005678');
    c_toam := pg_temp.new_company('Toamasina Learning Hub', 'contact@tamatave-learning.mg', '+261 20 53 330 21',
        'Boulevard Joffre, Toamasina', 'MG',
        'Training centre for information security, compliance and quality standards.',
        pg_temp.d('2026-05-13'), 'NIF', '8006789012', 'STAT', '85591112020006789');
    c_moka := pg_temp.new_company('Moka Leadership Institute', 'info@mokaleadership.mu', '+230 433 7080',
        'Telfair, Moka', 'MU',
        'Executive coaching and change management institute for Mauritian and regional companies.',
        pg_temp.d('2026-05-18'), 'BRN', 'C17045678', 'TAN', '27345678');
    c_qb := pg_temp.new_company('Quatre Bornes Tech Academy', 'academy@qbtech.mu', '+230 464 2210',
        'Avenue Victoria, Quatre Bornes', 'MU',
        'Coding academy delivering web development, JavaScript and DevOps courses.',
        pg_temp.d('2026-05-20'), 'BRN', 'C19056789', 'TAN', '27456789');
    c_cloud := pg_temp.new_company('CloudIsle Consulting Ltd', 'contact@cloudisle.mu', '+230 403 5500',
        'NeXTeracom Tower II, Ebene', 'MU',
        'Integration specialists: MuleSoft, APIs and cloud architecture.',
        pg_temp.d('2026-05-25'), 'BRN', 'C20067890', 'TAN', '27567890');
    c_gbsc := pg_temp.new_company('Grand Baie Skills Centre', 'skills@gbsc.mu', '+230 263 8800',
        'Royal Road, Grand Baie', 'MU',
        'Customer service and sales training for the hospitality and retail sectors.',
        pg_temp.d('2026-05-27'), 'BRN', 'C16078901', 'TAN', '27678901');

    -- =================== FORMATEURS EXTERNES (avril - mai) ===================
    x_hery := pg_temp.add_external('Hery', 'Andriamanana', 'hery.andriamanana@techmada.mg', '+261 34 05 123 45',
        'MG', 'Agile & Scrum Coaching', c_tech, pg_temp.d('2026-04-08'));
    x_voahangy := pg_temp.add_external('Voahangy', 'Rasoanaivo', 'voahangy.rasoanaivo@techmada.mg', '+261 33 11 456 78',
        'MG', 'Data Privacy & Compliance', c_tech, pg_temp.d('2026-04-08 11:00'));
    x_arvind := pg_temp.add_external('Arvind', 'Ramgoolam', 'arvind.ramgoolam@oceandigital.mu', '+230 5744 1122',
        'MU', 'Data Cloud & AI', c_ocean, pg_temp.d('2026-04-10'));
    x_nadia := pg_temp.add_external('Nadia', 'Jhurry', 'nadia.jhurry@oceandigital.mu', '+230 5791 2233',
        'MU', 'Analytics & Dashboards', c_ocean, pg_temp.d('2026-04-10 11:00'));
    x_tiana := pg_temp.add_external('Tiana', 'Rakotondrabe', 'tiana.rakotondrabe@antsiva-formation.mg', '+261 32 07 654 32',
        'MG', 'Digital Marketing & CRM', c_antsiva, pg_temp.d('2026-04-15'));
    x_sophie := pg_temp.add_external('Sophie', 'Lagesse', 'sophie.lagesse@iotc-training.mu', '+230 5789 3344',
        'MU', 'Leadership & Team Management', c_iotc, pg_temp.d('2026-04-23'));
    x_mialy := pg_temp.add_external('Mialy', 'Randriamampianina', 'mialy.randriamampianina@ivandry-academy.mg', '+261 34 12 345 67',
        'MG', 'Communication & Soft Skills', c_ivandry, pg_temp.d('2026-05-05'));
    x_fanja := pg_temp.add_external('Fanja', 'Rakotomalala', 'fanja.rakotomalala@ivandry-academy.mg', '+261 32 45 678 90',
        'MG', 'Negotiation & Sales Techniques', c_ivandry, pg_temp.d('2026-05-05 11:00'));
    x_rivo := pg_temp.add_external('Rivo', 'Andrianjafy', 'rivo.andrianjafy@nosydata.mg', '+261 34 22 110 05',
        'MG', 'Tableau & CRM Analytics', c_nosy, pg_temp.d('2026-05-08'));
    x_lalaina := pg_temp.add_external('Lalaina', 'Ravelomanana', 'lalaina.ravelomanana@nosydata.mg', '+261 33 08 765 43',
        'MG', 'Data Quality & Migration', c_nosy, pg_temp.d('2026-05-08 11:00'));
    x_mamy := pg_temp.add_external('Mamy', 'Razafindrakoto', 'mamy.razafindrakoto@vakinankaratra-digital.mg', '+261 34 77 202 11',
        'MG', 'E-learning Design', c_vaki, pg_temp.d('2026-05-12'));
    x_ando := pg_temp.add_external('Ando', 'Rabearivelo', 'ando.rabearivelo@tamatave-learning.mg', '+261 32 11 908 76',
        'MG', 'Information Security & Compliance', c_toam, pg_temp.d('2026-05-14'));
    x_kevin := pg_temp.add_external('Kevin', 'Ramsamy', 'kevin.ramsamy@mokaleadership.mu', '+230 5728 4410',
        'MU', 'Executive Coaching', c_moka, pg_temp.d('2026-05-19'));
    x_priya := pg_temp.add_external('Priya', 'Seetaram', 'priya.seetaram@mokaleadership.mu', '+230 5763 9021',
        'MU', 'Change Management', c_moka, pg_temp.d('2026-05-19 11:00'));
    x_yannick := pg_temp.add_external('Yannick', 'Begue', 'yannick.begue@qbtech.mu', '+230 5911 3045',
        'MU', 'JavaScript & Web Development', c_qb, pg_temp.d('2026-05-21'));
    x_ashwin := pg_temp.add_external('Ashwin', 'Doorgakant', 'ashwin.doorgakant@qbtech.mu', '+230 5850 7712',
        'MU', 'DevOps & CI/CD', c_qb, pg_temp.d('2026-05-21 11:00'));
    x_laura := pg_temp.add_external('Laura', 'Li Kam Wa', 'laura.likamwa@cloudisle.mu', '+230 5932 6608',
        'MU', 'MuleSoft & API Integration', c_cloud, pg_temp.d('2026-05-26'));
    x_jm := pg_temp.add_external('Jean-Marc', 'Perrine', 'jeanmarc.perrine@gbsc.mu', '+230 5704 1189',
        'MU', 'Customer Service Excellence', c_gbsc, pg_temp.d('2026-05-28'));

    -- =================== FORMATIONS (avril - août, brouillons en novembre) ===================

    -- GDPR & Data Privacy Essentials : publiée en avril, archivée fin octobre
    t_gdpr := pg_temp.add_training('GDPR & Data Privacy Essentials',
        'Understand GDPR obligations when handling customer data in CRM projects.',
        'COMPLIANCE', 0.5, 'ELEARNING', 'BEGINNER', 'EXTERNAL', NULL,
        E'Short e-learning on personal data protection.\n- GDPR principles\n- Data subject rights',
        'Apply the main GDPR principles in a Salesforce project.',
        ARRAY['ALL'], ARRAY['Business Acumen:BASIC'], pg_temp.d('2026-04-28'));
    m := pg_temp.add_module(t_gdpr, 1, 'GDPR Basics');
    PERFORM pg_temp.add_lessons(m, ARRAY['GDPR principles and legal bases|THEORY|60',
                                         'Data subject rights in Salesforce|VIDEO|30']);
    PERFORM pg_temp.created_training(t_gdpr, pg_temp.d('2026-04-28'));
    PERFORM pg_temp.publish(t_gdpr, pg_temp.d('2026-04-30'), ARRAY[x_voahangy]);

    -- Salesforce Administrator Essentials : un module ajouté avant publication
    t_admin := pg_temp.add_training('Salesforce Administrator Essentials',
        'Configure and manage a Salesforce org: users, security, data model and automation.',
        'TECHNICAL', 2, 'FACE_TO_FACE', 'BEGINNER', 'INTERNAL', 20,
        E'Two days to become autonomous on the daily administration of a Salesforce org.\n- Org setup and users\n- Security and sharing model\n- Objects, fields and relationships',
        'Configure an org, manage users and security, build a data model and automate processes with Flow.',
        ARRAY['F0', 'G0', 'G1'], ARRAY['Technical Expertise:BASIC', 'Business Acumen:BASIC'], pg_temp.d('2026-05-11'));
    m := pg_temp.add_module(t_admin, 1, 'Org Setup and Users');
    PERFORM pg_temp.add_lessons(m, ARRAY['Navigating Setup and company settings|THEORY|60',
                                         'Creating users, profiles and roles|PRACTICE|90']);
    PERFORM pg_temp.add_link(m, 1, 'Trailhead - Admin Beginner', 'https://trailhead.salesforce.com/content/learn/trails/force_com_admin_beginner');
    m := pg_temp.add_module(t_admin, 2, 'Security and Data Model');
    PERFORM pg_temp.add_lessons(m, ARRAY['Sharing model: OWD, roles and sharing rules|THEORY|90',
                                         'Custom objects, fields and relationships|PRACTICE|120']);
    PERFORM pg_temp.created_training(t_admin, pg_temp.d('2026-05-11'));
    b := pg_temp.snap_training(t_admin);
    m := pg_temp.add_module(t_admin, 3, 'Automation');
    PERFORM pg_temp.add_lessons(m, ARRAY['Validation rules and formulas|EXERCISE|60',
                                         'Building a record-triggered Flow|CASE_STUDY|120']);
    UPDATE training SET outline = E'Two days to become autonomous on the daily administration of a Salesforce org.\n- Org setup and users\n- Security and sharing model\n- Objects, fields and relationships\n- Flows and validation rules',
                        updated_at = pg_temp.d('2026-05-15') WHERE id = t_admin;
    PERFORM pg_temp.log_update('TRAINING', t_admin, pg_temp.d('2026-05-15'), b, pg_temp.snap_training(t_admin));
    PERFORM pg_temp.publish(t_admin, pg_temp.d('2026-05-18'), ARRAY[i0, i1]);

    -- Apex & Lightning Web Components : nombre de places modifié en juillet
    t_dev := pg_temp.add_training('Apex & Lightning Web Components',
        'Develop on the Salesforce platform with Apex, SOQL and Lightning Web Components.',
        'TECHNICAL', 3, 'HYBRID', 'INTERMEDIATE', 'INTERNAL', 15,
        E'Hands-on development training for consultants who already know Salesforce administration.\n- Apex classes, triggers and tests\n- SOQL and governor limits\n- Lightning Web Components',
        'Write tested Apex code, respect governor limits and build Lightning Web Components.',
        ARRAY['G1', 'G2', 'G3'], ARRAY['Technical Expertise:INTERMEDIATE'], pg_temp.d('2026-05-25'));
    m := pg_temp.add_module(t_dev, 1, 'Apex Fundamentals');
    PERFORM pg_temp.add_lessons(m, ARRAY['Apex syntax, classes and collections|THEORY|90',
                                         'SOQL, DML and governor limits|PRACTICE|120',
                                         'Triggers and the trigger handler pattern|PRACTICE|120']);
    m := pg_temp.add_module(t_dev, 2, 'Testing and Deployment');
    PERFORM pg_temp.add_lessons(m, ARRAY['Writing unit tests and test data|EXERCISE|90',
                                         'Deploying with the Salesforce CLI|THEORY|60']);
    m := pg_temp.add_module(t_dev, 3, 'Lightning Web Components');
    PERFORM pg_temp.add_lessons(m, ARRAY['LWC structure, data binding and events|THEORY|90',
                                         'Building a component with Apex data|CASE_STUDY|150']);
    PERFORM pg_temp.created_training(t_dev, pg_temp.d('2026-05-25'));
    PERFORM pg_temp.publish(t_dev, pg_temp.d('2026-05-27'), ARRAY[i0, i2]);
    PERFORM pg_temp.upd_training(t_dev, pg_temp.d('2026-07-10'),
        'UPDATE training SET max_participants = 16 WHERE id = $1');

    -- Sales Cloud for Consultants : description revue avant publication
    t_sales := pg_temp.add_training('Sales Cloud for Consultants',
        'Configure the Sales Cloud lead-to-cash process.',
        'SALES', 1.5, 'VIRTUAL', 'INTERMEDIATE', 'INTERNAL', 25,
        E'The Sales Cloud features most often requested by customers, seen from a consultant point of view.\n- Leads, accounts and opportunities\n- Forecasts and reports\n- Running a discovery workshop',
        'Map a customer sales process to Sales Cloud and lead a discovery workshop.',
        ARRAY['G0', 'G1', 'G2'], ARRAY['Business Acumen:INTERMEDIATE'], pg_temp.d('2026-06-01'));
    m := pg_temp.add_module(t_sales, 1, 'Lead to Opportunity');
    PERFORM pg_temp.add_lessons(m, ARRAY['Leads, conversion and assignment rules|THEORY|60',
                                         'Opportunities, stages and products|PRACTICE|90']);
    m := pg_temp.add_module(t_sales, 2, 'Forecasting and Reporting');
    PERFORM pg_temp.add_lessons(m, ARRAY['Collaborative forecasts|THEORY|60',
                                         'Reports and dashboards for sales managers|EXERCISE|90']);
    m := pg_temp.add_module(t_sales, 3, 'Customer Discovery');
    PERFORM pg_temp.add_lessons(m, ARRAY['Running a discovery workshop|CASE_STUDY|120']);
    PERFORM pg_temp.created_training(t_sales, pg_temp.d('2026-06-01'));
    PERFORM pg_temp.upd_training(t_sales, pg_temp.d('2026-06-02'),
        'UPDATE training SET description = ''Understand and configure the Sales Cloud lead-to-cash process for customer projects.'' WHERE id = $1');
    PERFORM pg_temp.publish(t_sales, pg_temp.d('2026-06-03'), ARRAY[i3, i4]);

    -- Agile Project Management with Scrum (externe)
    t_agile := pg_temp.add_training('Agile Project Management with Scrum',
        'Run Salesforce projects with Scrum: roles, ceremonies, backlog and estimation.',
        'PROJECT_MANAGEMENT', 2, 'FACE_TO_FACE', 'BEGINNER', 'EXTERNAL', 20,
        E'A practical introduction to Scrum applied to CRM implementation projects.\n- Scrum roles and ceremonies\n- User stories and backlog\n- Estimation and sprint planning',
        'Organise a project in sprints, write user stories and facilitate Scrum ceremonies.',
        ARRAY['G2', 'G3', 'G4', 'G5'], ARRAY['Project Management:BASIC', 'Leadership:BASIC'], pg_temp.d('2026-06-08'));
    m := pg_temp.add_module(t_agile, 1, 'Scrum Framework');
    PERFORM pg_temp.add_lessons(m, ARRAY['Agile values and the Scrum framework|THEORY|90',
                                         'Roles: Product Owner, Scrum Master, team|THEORY|60']);
    m := pg_temp.add_module(t_agile, 2, 'Backlog and Planning');
    PERFORM pg_temp.add_lessons(m, ARRAY['Writing good user stories|EXERCISE|90',
                                         'Estimation with planning poker|PRACTICE|60',
                                         'Sprint simulation|CASE_STUDY|150']);
    PERFORM pg_temp.created_training(t_agile, pg_temp.d('2026-06-08'));
    PERFORM pg_temp.publish(t_agile, pg_temp.d('2026-06-10'), ARRAY[x_hery, x_sophie]);

    -- Einstein AI & Data Cloud Fundamentals (externe)
    t_ai := pg_temp.add_training('Einstein AI & Data Cloud Fundamentals',
        'Discover Salesforce AI and Data Cloud use cases and how to position them with customers.',
        'AI_DATA', 1, 'VIRTUAL', 'INTERMEDIATE', 'EXTERNAL', 30,
        E'An overview of the Salesforce AI offer for consultants and pre-sales.\n- Data Cloud concepts\n- Einstein and generative AI\n- Responsible AI',
        'Explain Data Cloud and Einstein AI use cases and identify AI opportunities in a project.',
        ARRAY['G3', 'G4', 'G5', 'G6'], ARRAY['AI Driven:INTERMEDIATE', 'AI Solution Architect:BASIC'], pg_temp.d('2026-06-15'));
    m := pg_temp.add_module(t_ai, 1, 'Data Cloud');
    PERFORM pg_temp.add_lessons(m, ARRAY['Data Cloud concepts: ingestion, harmonisation, segments|THEORY|90',
                                         'Demo: unifying customer profiles|VIDEO|45']);
    m := pg_temp.add_module(t_ai, 2, 'Einstein and Generative AI');
    PERFORM pg_temp.add_lessons(m, ARRAY['Predictive and generative AI in Salesforce|THEORY|60',
                                         'Responsible AI and the trust layer|CASE_STUDY|60']);
    PERFORM pg_temp.created_training(t_ai, pg_temp.d('2026-06-15'));
    PERFORM pg_temp.publish(t_ai, pg_temp.d('2026-06-17'), ARRAY[x_arvind, x_nadia]);

    -- Service Cloud Implementation (interne)
    t_service := pg_temp.add_training('Service Cloud Implementation',
        'Set up a customer service solution with cases, queues, entitlements and the service console.',
        'TECHNICAL', 2, 'HYBRID', 'INTERMEDIATE', 'INTERNAL', 16,
        E'Implement Service Cloud for a support team, from case management to service metrics.\n- Cases, queues and assignment\n- Entitlements and milestones\n- Service console and knowledge',
        'Configure case management, entitlements and a service console for a support team.',
        ARRAY['G1', 'G2', 'G3'], ARRAY['Technical Expertise:INTERMEDIATE', 'Business Acumen:BASIC'], pg_temp.d('2026-06-22'));
    m := pg_temp.add_module(t_service, 1, 'Case Management');
    PERFORM pg_temp.add_lessons(m, ARRAY['Case lifecycle, record types and page layouts|THEORY|60',
                                         'Queues, assignment and escalation rules|PRACTICE|90']);
    PERFORM pg_temp.add_link(m, 1, 'Trailhead - Service Cloud Basics', 'https://trailhead.salesforce.com/content/learn/modules/service_basics');
    m := pg_temp.add_module(t_service, 2, 'Service Levels');
    PERFORM pg_temp.add_lessons(m, ARRAY['Entitlements and milestones|THEORY|60',
                                         'Configuring an SLA for a support centre|EXERCISE|90']);
    m := pg_temp.add_module(t_service, 3, 'Agent Productivity');
    PERFORM pg_temp.add_lessons(m, ARRAY['Service console and macros|PRACTICE|90',
                                         'Knowledge base and case deflection|CASE_STUDY|120']);
    PERFORM pg_temp.created_training(t_service, pg_temp.d('2026-06-22'));
    PERFORM pg_temp.publish(t_service, pg_temp.d('2026-06-24'), ARRAY[i5, i6]);

    -- CRM Analytics & Dashboards for Business Users (externe)
    t_tab := pg_temp.add_training('CRM Analytics & Dashboards for Business Users',
        'Turn CRM data into clear dashboards for managers and customers.',
        'AI_DATA', 1, 'VIRTUAL', 'BEGINNER', 'EXTERNAL', 25,
        E'Build useful dashboards from Salesforce data, without code.\n- Reports and report types\n- Dashboards and filters\n- Introduction to CRM Analytics',
        'Build reports and dashboards that answer business questions.',
        ARRAY['ALL'], ARRAY['AI Driven:BASIC', 'Business Acumen:BASIC'], pg_temp.d('2026-06-26'));
    m := pg_temp.add_module(t_tab, 1, 'Reports');
    PERFORM pg_temp.add_lessons(m, ARRAY['Report types, filters and groupings|THEORY|60',
                                         'Building summary and matrix reports|EXERCISE|60']);
    m := pg_temp.add_module(t_tab, 2, 'Dashboards');
    PERFORM pg_temp.add_lessons(m, ARRAY['Designing a manager dashboard|PRACTICE|90',
                                         'CRM Analytics overview|VIDEO|30']);
    PERFORM pg_temp.created_training(t_tab, pg_temp.d('2026-06-26'));
    PERFORM pg_temp.publish(t_tab, pg_temp.d('2026-06-29'), ARRAY[x_rivo, x_nadia]);

    -- Experience Cloud Portals (interne)
    t_expc := pg_temp.add_training('Experience Cloud Portals',
        'Build partner and customer portals with Experience Cloud.',
        'TECHNICAL', 1.5, 'VIRTUAL', 'INTERMEDIATE', 'INTERNAL', 20,
        E'Design and secure a customer or partner portal.\n- Templates and Experience Builder\n- External users and sharing\n- Branding and navigation',
        'Create a secure portal for customers or partners and manage external user access.',
        ARRAY['G2', 'G3', 'G4'], ARRAY['Technical Expertise:INTERMEDIATE'], pg_temp.d('2026-07-01'));
    m := pg_temp.add_module(t_expc, 1, 'Building a Site');
    PERFORM pg_temp.add_lessons(m, ARRAY['Templates and Experience Builder|THEORY|60',
                                         'Branding, pages and navigation|PRACTICE|90']);
    m := pg_temp.add_module(t_expc, 2, 'External Users');
    PERFORM pg_temp.add_lessons(m, ARRAY['Licences, profiles and sharing sets|THEORY|90',
                                         'Self-registration and login flows|EXERCISE|60']);
    PERFORM pg_temp.created_training(t_expc, pg_temp.d('2026-07-01'));
    PERFORM pg_temp.publish(t_expc, pg_temp.d('2026-07-03'), ARRAY[i7]);

    -- Effective Communication for Consultants (externe) : objectifs revus en septembre
    t_comm := pg_temp.add_training('Effective Communication for Consultants',
        'Communicate clearly with customers and teams, in writing and in meetings.',
        'LEADERSHIP', 1, 'FACE_TO_FACE', 'BEGINNER', 'EXTERNAL', 16,
        E'Practical communication skills for daily consulting work.\n- Active listening\n- Clear emails and status reports\n- Presenting to a customer',
        'Write clear status reports, listen actively and present confidently to a customer.',
        ARRAY['F0', 'G0', 'G1', 'G2'], ARRAY['Leadership:BASIC', 'Business Acumen:BASIC'], pg_temp.d('2026-07-06'));
    m := pg_temp.add_module(t_comm, 1, 'Listening and Writing');
    PERFORM pg_temp.add_lessons(m, ARRAY['Active listening|THEORY|45',
                                         'Writing clear emails and status reports|EXERCISE|60']);
    m := pg_temp.add_module(t_comm, 2, 'Speaking');
    PERFORM pg_temp.add_lessons(m, ARRAY['Structuring a presentation|THEORY|45',
                                         'Presenting a demo to a customer|PRACTICE|90']);
    PERFORM pg_temp.created_training(t_comm, pg_temp.d('2026-07-06'));
    PERFORM pg_temp.publish(t_comm, pg_temp.d('2026-07-08'), ARRAY[x_mialy, x_fanja]);
    PERFORM pg_temp.upd_training(t_comm, pg_temp.d('2026-09-01'),
        'UPDATE training SET outcomes = ''Write clear status reports, listen actively, handle objections and present confidently to a customer.'' WHERE id = $1');

    -- Marketing Cloud Account Engagement Basics (interne)
    t_mkt := pg_temp.add_training('Marketing Cloud Account Engagement Basics',
        'Generate and nurture B2B leads with Account Engagement (Pardot).',
        'SALES', 1, 'VIRTUAL', 'BEGINNER', 'INTERNAL', 25,
        E'The essentials of B2B marketing automation connected to Sales Cloud.\n- Prospects, forms and landing pages\n- Engagement Studio\n- Scoring and grading',
        'Set up forms, nurturing programmes and lead scoring connected to Sales Cloud.',
        ARRAY['F0', 'G0', 'G1', 'G2'], ARRAY['Business Acumen:BASIC', 'Technical Expertise:BASIC'], pg_temp.d('2026-07-13'));
    m := pg_temp.add_module(t_mkt, 1, 'Capturing Leads');
    PERFORM pg_temp.add_lessons(m, ARRAY['Prospects, forms and landing pages|THEORY|60',
                                         'Connecting Account Engagement to Sales Cloud|PRACTICE|60']);
    m := pg_temp.add_module(t_mkt, 2, 'Nurturing');
    PERFORM pg_temp.add_lessons(m, ARRAY['Engagement Studio programmes|PRACTICE|90',
                                         'Scoring and grading|EXERCISE|45',
                                         'Campaign reporting|VIDEO|30']);
    PERFORM pg_temp.created_training(t_mkt, pg_temp.d('2026-07-13'));
    PERFORM pg_temp.publish(t_mkt, pg_temp.d('2026-07-15'), ARRAY[i8]);

    -- Change Management for CRM Projects (externe)
    t_change := pg_temp.add_training('Change Management for CRM Projects',
        'Help users adopt a new CRM: communication, training plan and adoption metrics.',
        'PROJECT_MANAGEMENT', 1, 'FACE_TO_FACE', 'INTERMEDIATE', 'EXTERNAL', 15,
        E'Why CRM projects fail without change management, and how to avoid it.\n- Impact analysis\n- Communication and training plan\n- Measuring adoption',
        'Build a change management plan and follow user adoption after go-live.',
        ARRAY['G3', 'G4', 'G5', 'G6'], ARRAY['Project Management:INTERMEDIATE', 'Leadership:INTERMEDIATE'], pg_temp.d('2026-07-17'));
    m := pg_temp.add_module(t_change, 1, 'Planning the Change');
    PERFORM pg_temp.add_lessons(m, ARRAY['Change curve and resistance|THEORY|60',
                                         'Impact analysis by user group|CASE_STUDY|90']);
    m := pg_temp.add_module(t_change, 2, 'Driving Adoption');
    PERFORM pg_temp.add_lessons(m, ARRAY['Communication and training plan|EXERCISE|60',
                                         'Adoption dashboards and feedback loops|PRACTICE|60']);
    PERFORM pg_temp.created_training(t_change, pg_temp.d('2026-07-17'));
    PERFORM pg_temp.publish(t_change, pg_temp.d('2026-07-20'), ARRAY[x_priya, x_kevin]);

    -- MuleSoft Integration Fundamentals (externe)
    t_mule := pg_temp.add_training('MuleSoft Integration Fundamentals',
        'Design and build APIs with MuleSoft Anypoint Platform.',
        'TECHNICAL', 2, 'VIRTUAL', 'INTERMEDIATE', 'EXTERNAL', 15,
        E'API-led connectivity with MuleSoft for Salesforce projects.\n- API-led architecture\n- Designing an API specification\n- Building and deploying a Mule application',
        'Design an API, build a Mule application and connect it to Salesforce.',
        ARRAY['G3', 'G4', 'G5'], ARRAY['Technical Expertise:ADVANCED', 'AI Solution Architect:BASIC'], pg_temp.d('2026-07-22'));
    m := pg_temp.add_module(t_mule, 1, 'API-led Connectivity');
    PERFORM pg_temp.add_lessons(m, ARRAY['System, process and experience APIs|THEORY|60',
                                         'Designing an API specification|PRACTICE|90']);
    PERFORM pg_temp.add_link(m, 1, 'MuleSoft documentation', 'https://docs.mulesoft.com/general/');
    m := pg_temp.add_module(t_mule, 2, 'Building Integrations');
    PERFORM pg_temp.add_lessons(m, ARRAY['Anypoint Studio and the Salesforce connector|PRACTICE|120',
                                         'Error handling and deployment|EXERCISE|90']);
    PERFORM pg_temp.created_training(t_mule, pg_temp.d('2026-07-22'));
    PERFORM pg_temp.publish(t_mule, pg_temp.d('2026-07-24'), ARRAY[x_laura, x_ashwin]);

    -- Salesforce Data Migration Best Practices (interne) : une leçon ajoutée en octobre
    t_migr := pg_temp.add_training('Salesforce Data Migration Best Practices',
        'Plan and run a reliable data migration into Salesforce.',
        'AI_DATA', 1, 'FACE_TO_FACE', 'INTERMEDIATE', 'INTERNAL', 15,
        E'A structured method to migrate legacy data into Salesforce.\n- Data mapping and cleansing\n- Load order and external ids\n- Data Loader and validation',
        'Prepare a migration plan, cleanse data and load it with Data Loader without duplicates.',
        ARRAY['G1', 'G2', 'G3', 'G4'], ARRAY['Technical Expertise:INTERMEDIATE', 'AI Driven:BASIC'], pg_temp.d('2026-07-27'));
    m := pg_temp.add_module(t_migr, 1, 'Preparing the Data');
    PERFORM pg_temp.add_lessons(m, ARRAY['Data mapping workshop|CASE_STUDY|90',
                                         'Cleansing and deduplication|PRACTICE|60']);
    m := pg_temp.add_module(t_migr, 2, 'Loading the Data');
    PERFORM pg_temp.add_lessons(m, ARRAY['Load order, external ids and relationships|THEORY|60',
                                         'Data Loader in practice|EXERCISE|90']);
    PERFORM pg_temp.created_training(t_migr, pg_temp.d('2026-07-27'));
    PERFORM pg_temp.publish(t_migr, pg_temp.d('2026-07-29'), ARRAY[i9]);
    b := pg_temp.snap_training(t_migr);
    PERFORM pg_temp.add_lesson(m, 3, 'Post-migration checks and reconciliation', 'PRACTICE', 45);
    UPDATE training SET updated_at = pg_temp.d('2026-10-15') WHERE id = t_migr;
    PERFORM pg_temp.log_update('TRAINING', t_migr, pg_temp.d('2026-10-15'), b, pg_temp.snap_training(t_migr));

    -- Consulting Skills: Requirements Workshops (interne)
    t_req := pg_temp.add_training('Consulting Skills: Requirements Workshops',
        'Prepare and facilitate requirements workshops with customers.',
        'PROJECT_MANAGEMENT', 1, 'FACE_TO_FACE', 'BEGINNER', 'INTERNAL', 18,
        E'How to collect clear requirements during the discovery phase of a project.\n- Preparing a workshop\n- Facilitation techniques\n- Writing the requirements document',
        'Prepare, facilitate and document a requirements workshop with a customer.',
        ARRAY['F0', 'F_MINUS_1', 'G0', 'G1'], ARRAY['Business Acumen:INTERMEDIATE', 'Project Management:BASIC'], pg_temp.d('2026-08-03'));
    m := pg_temp.add_module(t_req, 1, 'Before the Workshop');
    PERFORM pg_temp.add_lessons(m, ARRAY['Stakeholder analysis and agenda|THEORY|45',
                                         'Preparing questions and materials|EXERCISE|45']);
    m := pg_temp.add_module(t_req, 2, 'During and After');
    PERFORM pg_temp.add_lessons(m, ARRAY['Facilitation techniques|PRACTICE|90',
                                         'Workshop role-play with a customer|CASE_STUDY|120',
                                         'Writing user stories from the notes|EXERCISE|60']);
    PERFORM pg_temp.created_training(t_req, pg_temp.d('2026-08-03'));
    PERFORM pg_temp.publish(t_req, pg_temp.d('2026-08-05'), ARRAY[i6, i1]);

    -- Information Security Awareness (externe, e-learning, sans session)
    t_infosec := pg_temp.add_training('Information Security Awareness',
        'Recognise phishing, protect passwords and handle customer data safely.',
        'COMPLIANCE', 0.5, 'ELEARNING', 'BEGINNER', 'EXTERNAL', NULL,
        E'Mandatory e-learning for every employee.\n- Phishing and social engineering\n- Passwords and multi-factor authentication\n- Handling customer data',
        'Recognise common attacks and apply good security habits every day.',
        ARRAY['ALL'], ARRAY['Business Acumen:BASIC'], pg_temp.d('2026-08-10'));
    m := pg_temp.add_module(t_infosec, 1, 'Security Basics');
    PERFORM pg_temp.add_lessons(m, ARRAY['Phishing and social engineering|VIDEO|20',
                                         'Passwords and multi-factor authentication|THEORY|20',
                                         'Quiz: spot the phishing email|EXERCISE|15']);
    PERFORM pg_temp.created_training(t_infosec, pg_temp.d('2026-08-10'));
    PERFORM pg_temp.publish(t_infosec, pg_temp.d('2026-08-12'), ARRAY[x_ando]);

    -- Brouillons récents (novembre)
    t_lead := pg_temp.add_training('Leading High-Performing Teams',
        'Develop the leadership skills needed to manage consulting teams.',
        'LEADERSHIP', 1, 'FACE_TO_FACE', 'ADVANCED', 'EXTERNAL', 12,
        E'For senior consultants and managers who lead project teams.\n- Leadership styles\n- Feedback and difficult conversations',
        'Adapt a leadership style, give constructive feedback and manage conflicts.',
        ARRAY['G6', 'G7', 'G8'], ARRAY['Leadership:ADVANCED'], pg_temp.d('2026-11-09'));
    m := pg_temp.add_module(t_lead, 1, 'Leadership Styles');
    PERFORM pg_temp.add_lesson(m, 1, 'Situational leadership', 'THEORY', 90);
    PERFORM pg_temp.created_training(t_lead, pg_temp.d('2026-11-09'));
    b := pg_temp.snap_training(t_lead);
    PERFORM pg_temp.add_lesson(m, 2, 'Feedback role-play', 'PRACTICE', 90);
    UPDATE training SET updated_at = pg_temp.d('2026-11-10') WHERE id = t_lead;
    PERFORM pg_temp.log_update('TRAINING', t_lead, pg_temp.d('2026-11-10'), b, pg_temp.snap_training(t_lead));

    t_shield := pg_temp.add_training('Salesforce Security & Shield',
        'Protect sensitive data with Shield: encryption, event monitoring and field audit trail.',
        'COMPLIANCE', 1, 'VIRTUAL', 'ADVANCED', 'INTERNAL', 20,
        E'Advanced security features for regulated customers.\n- Platform Encryption\n- Event Monitoring\n- Field Audit Trail',
        'Choose and configure Shield features to meet a customer''s compliance requirements.',
        ARRAY['G4', 'G5', 'G6'], ARRAY['Technical Expertise:ADVANCED'], pg_temp.d('2026-11-12'));
    m := pg_temp.add_module(t_shield, 1, 'Shield Features');
    PERFORM pg_temp.add_lessons(m, ARRAY['Platform Encryption|THEORY|60',
                                         'Event Monitoring and Transaction Security|THEORY|60']);
    PERFORM pg_temp.created_training(t_shield, pg_temp.d('2026-11-12'));

    t_integ := pg_temp.add_training('Salesforce Integration Patterns',
        'Design integrations between Salesforce and external systems with REST APIs and events.',
        'TECHNICAL', 2, 'VIRTUAL', 'ADVANCED', 'INTERNAL', 15,
        E'Integration architecture for experienced developers.\n- REST and Bulk APIs\n- OAuth 2.0 flows\n- Platform Events',
        'Choose the right integration pattern and secure it with OAuth 2.0.',
        ARRAY['G3', 'G4', 'G5'], ARRAY['Technical Expertise:ADVANCED', 'AI Solution Architect:INTERMEDIATE'], pg_temp.d('2026-11-13'));
    m := pg_temp.add_module(t_integ, 1, 'APIs and Security');
    PERFORM pg_temp.add_lessons(m, ARRAY['REST API and SOQL queries|THEORY|90',
                                         'OAuth 2.0: authorization code and client credentials|PRACTICE|120']);
    m := pg_temp.add_module(t_integ, 2, 'Event-Driven Integration');
    PERFORM pg_temp.add_lessons(m, ARRAY['Platform Events and Change Data Capture|THEORY|90']);
    PERFORM pg_temp.created_training(t_integ, pg_temp.d('2026-11-13'));

    t_nego := pg_temp.add_training('Negotiation & Customer Relationship',
        'Negotiate scope, budget and deadlines while keeping a good customer relationship.',
        'SALES', 1, 'FACE_TO_FACE', 'INTERMEDIATE', 'EXTERNAL', 16,
        E'Negotiation techniques adapted to consulting projects.\n- Preparing a negotiation\n- Handling objections\n- Win-win agreements',
        'Prepare a negotiation, handle objections and reach a win-win agreement.',
        ARRAY['G4', 'G5', 'G6', 'G7'], ARRAY['Business Acumen:ADVANCED'], pg_temp.d('2026-11-14'));
    m := pg_temp.add_module(t_nego, 1, 'Negotiation Basics');
    PERFORM pg_temp.add_lessons(m, ARRAY['Preparing a negotiation|THEORY|60',
                                         'Handling objections role-play|PRACTICE|90']);
    PERFORM pg_temp.created_training(t_nego, pg_temp.d('2026-11-14'));

    -- =================== LEARNING PATHS ===================

    -- Salesforce Consultant Onboarding : publié, description revue ensuite
    p := pg_temp.add_path('Salesforce Consultant Onboarding',
        'The first path for every new consultant.', pg_temp.d('2026-06-10'));
    sec := pg_temp.add_section(p, 1, 'Foundations');
    PERFORM pg_temp.add_section_training(sec, t_admin, 1);
    PERFORM pg_temp.add_section_training(sec, t_sales, 2);
    sec := pg_temp.add_section(p, 2, 'Going Technical');
    PERFORM pg_temp.add_section_training(sec, t_dev, 1);
    PERFORM pg_temp.created_path(p, pg_temp.d('2026-06-10'));
    PERFORM pg_temp.st_path(p, 'PUBLISHED', pg_temp.d('2026-06-11'));
    b := pg_temp.snap_path(p);
    UPDATE learning_path SET description = 'The first path for every new consultant: administration, sales process, then development.',
                             updated_at = pg_temp.d('2026-07-22') WHERE id = p;
    PERFORM pg_temp.log_update('LEARNING_PATH', p, pg_temp.d('2026-07-22'), b, pg_temp.snap_path(p));

    -- Project Leadership Path : publié, archivé, puis republié
    p := pg_temp.add_path('Project Leadership Path',
        'Agile methods and AI awareness for future project leads.', pg_temp.d('2026-06-22'));
    sec := pg_temp.add_section(p, 1, 'Agile Delivery');
    PERFORM pg_temp.add_section_training(sec, t_agile, 1);
    sec := pg_temp.add_section(p, 2, 'Innovation');
    PERFORM pg_temp.add_section_training(sec, t_ai, 1);
    PERFORM pg_temp.created_path(p, pg_temp.d('2026-06-22'));
    PERFORM pg_temp.st_path(p, 'PUBLISHED', pg_temp.d('2026-06-23'));
    PERFORM pg_temp.st_path(p, 'ARCHIVED', pg_temp.d('2026-09-15'));
    PERFORM pg_temp.st_path(p, 'PUBLISHED', pg_temp.d('2026-09-21'));

    -- Technical Consultant Track : publié
    p := pg_temp.add_path('Technical Consultant Track',
        'From administration to integration: the technical path for developers and architects.', pg_temp.d('2026-08-06'));
    sec := pg_temp.add_section(p, 1, 'Platform Basics');
    PERFORM pg_temp.add_section_training(sec, t_admin, 1);
    PERFORM pg_temp.add_section_training(sec, t_migr, 2);
    sec := pg_temp.add_section(p, 2, 'Development');
    PERFORM pg_temp.add_section_training(sec, t_dev, 1);
    sec := pg_temp.add_section(p, 3, 'Integration');
    PERFORM pg_temp.add_section_training(sec, t_mule, 1);
    PERFORM pg_temp.created_path(p, pg_temp.d('2026-08-06'));
    PERFORM pg_temp.st_path(p, 'PUBLISHED', pg_temp.d('2026-08-07'));

    -- Customer Experience Path : publié, section Marketing ajoutée en septembre
    p := pg_temp.add_path('Customer Experience Path',
        'Service, portals and marketing: everything around the customer journey.', pg_temp.d('2026-08-10'));
    sec := pg_temp.add_section(p, 1, 'Customer Service');
    PERFORM pg_temp.add_section_training(sec, t_service, 1);
    PERFORM pg_temp.add_section_training(sec, t_expc, 2);
    PERFORM pg_temp.created_path(p, pg_temp.d('2026-08-10'));
    PERFORM pg_temp.st_path(p, 'PUBLISHED', pg_temp.d('2026-08-11'));
    b := pg_temp.snap_path(p);
    sec := pg_temp.add_section(p, 2, 'Marketing');
    PERFORM pg_temp.add_section_training(sec, t_mkt, 1);
    UPDATE learning_path SET updated_at = pg_temp.d('2026-09-09') WHERE id = p;
    PERFORM pg_temp.log_update('LEARNING_PATH', p, pg_temp.d('2026-09-09'), b, pg_temp.snap_path(p));

    -- Soft Skills for Consultants : publié
    p := pg_temp.add_path('Soft Skills for Consultants',
        'Communication, workshops and change management for customer-facing consultants.', pg_temp.d('2026-08-13'));
    sec := pg_temp.add_section(p, 1, 'Working with Customers');
    PERFORM pg_temp.add_section_training(sec, t_comm, 1);
    PERFORM pg_temp.add_section_training(sec, t_req, 2);
    sec := pg_temp.add_section(p, 2, 'Leading Change');
    PERFORM pg_temp.add_section_training(sec, t_change, 1);
    PERFORM pg_temp.created_path(p, pg_temp.d('2026-08-13'));
    PERFORM pg_temp.st_path(p, 'PUBLISHED', pg_temp.d('2026-08-14'));

    -- AI & Data Track : brouillon, une section ajoutée le lendemain
    p := pg_temp.add_path('AI & Data Track',
        'For consultants who want to position Salesforce AI and Data Cloud with customers.', pg_temp.d('2026-11-03'));
    sec := pg_temp.add_section(p, 1, 'Discover AI');
    PERFORM pg_temp.add_section_training(sec, t_ai, 1);
    PERFORM pg_temp.add_section_training(sec, t_tab, 2);
    PERFORM pg_temp.created_path(p, pg_temp.d('2026-11-03'));
    b := pg_temp.snap_path(p);
    sec := pg_temp.add_section(p, 2, 'Business Context');
    PERFORM pg_temp.add_section_training(sec, t_sales, 1);
    UPDATE learning_path SET updated_at = pg_temp.d('2026-11-04') WHERE id = p;
    PERFORM pg_temp.log_update('LEARNING_PATH', p, pg_temp.d('2026-11-04'), b, pg_temp.snap_path(p));

    -- Compliance Essentials : brouillon
    p := pg_temp.add_path('Compliance Essentials',
        'Mandatory security and data protection training for every employee.', pg_temp.d('2026-11-06'));
    sec := pg_temp.add_section(p, 1, 'Security');
    PERFORM pg_temp.add_section_training(sec, t_infosec, 1);
    PERFORM pg_temp.created_path(p, pg_temp.d('2026-11-06'));

    -- =================== MODIFICATIONS DES ENTREPRISES ET FORMATEURS ===================
    b := pg_temp.snap_company(c_nosy);
    UPDATE company SET address = 'Galaxy Andraharo, Antananarivo', phone = '+261 20 23 455 88',
                       updated_at = pg_temp.d('2026-07-02') WHERE id = c_nosy;
    PERFORM pg_temp.log_update('COMPANY', c_nosy, pg_temp.d('2026-07-02'), b, pg_temp.snap_company(c_nosy));

    b := pg_temp.snap_company(c_tech);
    UPDATE company SET phone = '+261 20 22 345 99', updated_at = pg_temp.d('2026-07-15') WHERE id = c_tech;
    PERFORM pg_temp.log_update('COMPANY', c_tech, pg_temp.d('2026-07-15'), b, pg_temp.snap_company(c_tech));

    b := pg_temp.snap_company(c_iotc);
    UPDATE company SET brief = 'Management, leadership and soft-skills training provider for Mauritian companies.',
                       updated_at = pg_temp.d('2026-08-26') WHERE id = c_iotc;
    PERFORM pg_temp.log_update('COMPANY', c_iotc, pg_temp.d('2026-08-26'), b, pg_temp.snap_company(c_iotc));

    b := pg_temp.snap_company(c_cloud);
    UPDATE company SET email = 'partners@cloudisle.mu', updated_at = pg_temp.d('2026-09-14') WHERE id = c_cloud;
    PERFORM pg_temp.log_update('COMPANY', c_cloud, pg_temp.d('2026-09-14'), b, pg_temp.snap_company(c_cloud));

    b := pg_temp.snap_trainer(x_voahangy);
    UPDATE trainer SET specialty = 'Data Privacy & GDPR Compliance', updated_at = pg_temp.d('2026-07-20') WHERE id = x_voahangy;
    PERFORM pg_temp.log_update('TRAINER', x_voahangy, pg_temp.d('2026-07-20'), b, pg_temp.snap_trainer(x_voahangy));

    b := pg_temp.snap_trainer(x_rivo);
    UPDATE trainer SET phone = '+261 34 22 110 99', updated_at = pg_temp.d('2026-08-03') WHERE id = x_rivo;
    PERFORM pg_temp.log_update('TRAINER', x_rivo, pg_temp.d('2026-08-03'), b, pg_temp.snap_trainer(x_rivo));

    b := pg_temp.snap_trainer(x_ashwin);
    UPDATE trainer SET specialty = 'DevOps, CI/CD & Salesforce DX', updated_at = pg_temp.d('2026-08-31') WHERE id = x_ashwin;
    PERFORM pg_temp.log_update('TRAINER', x_ashwin, pg_temp.d('2026-08-31'), b, pg_temp.snap_trainer(x_ashwin));

    -- =================== SESSIONS (août - décembre 2026) ===================
    -- Salles : Antananarivo Training Room (MG), Ebene Training Room et Port Louis Conference Room (MU)

    -- ----- Août -----
    s := pg_temp.add_session(t_admin, '2026-08-04', '2026-08-05', 'FACE_TO_FACE', 18, NULL, 'MU', 'Ebene Training Room',
        ARRAY[i1], pg_temp.d('2026-07-06'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_agile, '2026-08-11', '2026-08-12', 'FACE_TO_FACE', 20, NULL, 'MG', 'Antananarivo Training Room',
        ARRAY[x_hery], pg_temp.d('2026-07-13'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_service, '2026-08-18', '2026-08-19', 'HYBRID', 16, 'https://teams.microsoft.com/l/meetup-join/spoon-service-cloud-aug',
        'MG', 'Antananarivo Training Room', ARRAY[i5, i6], pg_temp.d('2026-07-20'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_tab, '2026-08-25', '2026-08-25', 'VIRTUAL', 25, 'https://zoom.us/j/7731200456', NULL, NULL,
        ARRAY[x_rivo], pg_temp.d('2026-07-27'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_ai, '2026-08-27', '2026-08-27', 'VIRTUAL', 30, 'https://zoom.us/j/7700112233', NULL, NULL,
        ARRAY[x_arvind], pg_temp.d('2026-07-29'));
    PERFORM pg_temp.st_session(s, 'CANCELLED', pg_temp.d('2026-08-20 15:00'), 'Not enough participants registered');

    -- ----- Septembre -----
    s := pg_temp.add_session(t_dev, '2026-09-01', '2026-09-03', 'HYBRID', 15, 'https://meet.google.com/spoon-apex-lwc-sep',
        'MG', 'Antananarivo Training Room', ARRAY[i0], pg_temp.d('2026-08-03'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_comm, '2026-09-08', '2026-09-08', 'FACE_TO_FACE', 16, NULL, 'MU', 'Ebene Training Room',
        ARRAY[x_mialy], pg_temp.d('2026-08-10'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_sales, '2026-09-15', '2026-09-16', 'VIRTUAL', 25, 'https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud-sep',
        NULL, NULL, ARRAY[i3], pg_temp.d('2026-08-17'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_change, '2026-09-22', '2026-09-22', 'FACE_TO_FACE', 15, NULL, 'MU', 'Port Louis Conference Room',
        ARRAY[x_priya, x_kevin], pg_temp.d('2026-08-24'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_expc, '2026-09-24', '2026-09-25', 'VIRTUAL', 20, 'https://teams.microsoft.com/l/meetup-join/spoon-experience-cloud-sep',
        NULL, NULL, ARRAY[i7], pg_temp.d('2026-08-26'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_agile, '2026-09-29', '2026-09-30', 'FACE_TO_FACE', 20, NULL, 'MU', 'Port Louis Conference Room',
        ARRAY[x_hery, x_sophie], pg_temp.d('2026-08-31'));
    PERFORM pg_temp.auto(s);

    -- ----- Octobre -----
    s := pg_temp.add_session(t_mkt, '2026-10-06', '2026-10-06', 'VIRTUAL', 25, 'https://zoom.us/j/7745600123', NULL, NULL,
        ARRAY[i8], pg_temp.d('2026-09-07'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_mule, '2026-10-08', '2026-10-09', 'VIRTUAL', 15, 'https://zoom.us/j/7756700234', NULL, NULL,
        ARRAY[x_laura], pg_temp.d('2026-09-09'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_migr, '2026-10-13', '2026-10-13', 'FACE_TO_FACE', 15, NULL, 'MG', 'Antananarivo Training Room',
        ARRAY[i9], pg_temp.d('2026-09-14'));
    PERFORM pg_temp.auto(s);
    -- places réduites après la création
    s := pg_temp.add_session(t_admin, '2026-10-20', '2026-10-21', 'FACE_TO_FACE', 20, NULL, 'MU', 'Ebene Training Room',
        ARRAY[i1], pg_temp.d('2026-09-21'));
    PERFORM pg_temp.upd_session(s, pg_temp.d('2026-10-01'), 'UPDATE training_session SET max_participants = 18 WHERE id = $1');
    PERFORM pg_temp.auto(s);
    -- annulée (pas assez d'inscrits), replanifiée, puis dates modifiées
    s := pg_temp.add_session(t_ai, '2026-10-15', '2026-10-15', 'VIRTUAL', 30, 'https://zoom.us/j/7712345678', NULL, NULL,
        ARRAY[x_nadia], pg_temp.d('2026-09-16'));
    PERFORM pg_temp.st_session(s, 'CANCELLED', pg_temp.d('2026-10-05 10:00'), 'Not enough participants registered');
    PERFORM pg_temp.st_session(s, 'PLANNED', pg_temp.d('2026-10-07 14:00'), NULL);
    PERFORM pg_temp.upd_session(s, pg_temp.d('2026-10-07 14:05'),
        'UPDATE training_session SET start_date = DATE ''2026-10-22'' + pg_temp.shift(), end_date = DATE ''2026-10-22'' + pg_temp.shift() WHERE id = $1');
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_req, '2026-10-27', '2026-10-27', 'FACE_TO_FACE', 18, NULL, 'MG', 'Antananarivo Training Room',
        ARRAY[i6], pg_temp.d('2026-09-28'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_comm, '2026-10-29', '2026-10-29', 'FACE_TO_FACE', 16, NULL, 'MU', 'Ebene Training Room',
        ARRAY[x_fanja], pg_temp.d('2026-09-30'));
    PERFORM pg_temp.st_session(s, 'CANCELLED', pg_temp.d('2026-10-23 11:00'), 'Training room unavailable (maintenance work)');

    -- ----- Novembre -----
    s := pg_temp.add_session(t_dev, '2026-11-03', '2026-11-05', 'HYBRID', 15, 'https://meet.google.com/spoon-apex-lwc-nov',
        'MG', 'Antananarivo Training Room', ARRAY[i0, i2], pg_temp.d('2026-10-05'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_tab, '2026-11-10', '2026-11-10', 'VIRTUAL', 25, 'https://zoom.us/j/7731200789', NULL, NULL,
        ARRAY[x_nadia], pg_temp.d('2026-10-12'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_sales, '2026-11-12', '2026-11-13', 'VIRTUAL', 25, 'https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud-nov',
        NULL, NULL, ARRAY[i4], pg_temp.d('2026-10-14'));
    PERFORM pg_temp.auto(s);
    -- places réduites après la création
    s := pg_temp.add_session(t_service, '2026-11-16', '2026-11-17', 'HYBRID', 16, 'https://teams.microsoft.com/l/meetup-join/spoon-service-cloud-nov',
        'MG', 'Antananarivo Training Room', ARRAY[i5], pg_temp.d('2026-10-19'));
    PERFORM pg_temp.upd_session(s, pg_temp.d('2026-11-09'), 'UPDATE training_session SET max_participants = 12 WHERE id = $1');
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_mule, '2026-11-18', '2026-11-19', 'VIRTUAL', 15, 'https://zoom.us/j/7756700567', NULL, NULL,
        ARRAY[x_ashwin], pg_temp.d('2026-10-20'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_change, '2026-11-20', '2026-11-20', 'FACE_TO_FACE', 15, NULL, 'MU', 'Ebene Training Room',
        ARRAY[x_kevin], pg_temp.d('2026-10-21'));
    PERFORM pg_temp.auto(s);
    -- dates décalées après la création
    s := pg_temp.add_session(t_expc, '2026-11-19', '2026-11-20', 'VIRTUAL', 20, 'https://teams.microsoft.com/l/meetup-join/spoon-experience-cloud-nov',
        NULL, NULL, ARRAY[i7], pg_temp.d('2026-10-22'));
    PERFORM pg_temp.upd_session(s, pg_temp.d('2026-11-02'),
        'UPDATE training_session SET start_date = DATE ''2026-11-23'' + pg_temp.shift(), end_date = DATE ''2026-11-24'' + pg_temp.shift() WHERE id = $1');
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_ai, '2026-11-25', '2026-11-25', 'VIRTUAL', 30, 'https://zoom.us/j/7712349999', NULL, NULL,
        ARRAY[x_arvind], pg_temp.d('2026-10-26'));
    PERFORM pg_temp.st_session(s, 'CANCELLED', pg_temp.d('2026-11-09 16:00'),
        'Trainer unavailable on this date, to be rescheduled next month');
    s := pg_temp.add_session(t_req, '2026-11-26', '2026-11-26', 'FACE_TO_FACE', 18, NULL, 'MU', 'Port Louis Conference Room',
        ARRAY[i6], pg_temp.d('2026-10-27'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_agile, '2026-11-26', '2026-11-27', 'FACE_TO_FACE', 20, NULL, 'MG', 'Antananarivo Training Room',
        ARRAY[x_hery], pg_temp.d('2026-10-28'));
    PERFORM pg_temp.auto(s);

    -- ----- Décembre -----
    s := pg_temp.add_session(t_migr, '2026-12-01', '2026-12-01', 'HYBRID', 15, 'https://meet.google.com/spoon-data-migration-dec',
        'MG', 'Antananarivo Training Room', ARRAY[i9], pg_temp.d('2026-10-30'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_comm, '2026-12-03', '2026-12-03', 'FACE_TO_FACE', 16, NULL, 'MU', 'Ebene Training Room',
        ARRAY[x_mialy], pg_temp.d('2026-11-02'));
    PERFORM pg_temp.auto(s);
    -- dates décalées après la création
    s := pg_temp.add_session(t_admin, '2026-12-02', '2026-12-03', 'FACE_TO_FACE', 20, NULL, 'MG', 'Antananarivo Training Room',
        ARRAY[i1], pg_temp.d('2026-11-03'));
    PERFORM pg_temp.upd_session(s, pg_temp.d('2026-11-04'),
        'UPDATE training_session SET start_date = DATE ''2026-12-07'' + pg_temp.shift(), end_date = DATE ''2026-12-08'' + pg_temp.shift() WHERE id = $1');
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_mkt, '2026-12-09', '2026-12-09', 'VIRTUAL', 25, 'https://zoom.us/j/7745600888', NULL, NULL,
        ARRAY[i8], pg_temp.d('2026-11-05'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_mule, '2026-12-10', '2026-12-11', 'VIRTUAL', 15, 'https://zoom.us/j/7756700890', NULL, NULL,
        ARRAY[x_laura], pg_temp.d('2026-11-06'));
    PERFORM pg_temp.st_session(s, 'CANCELLED', pg_temp.d('2026-11-13 10:30'),
        'Low registrations: participants moved to the November session');
    -- pas encore de formateur
    s := pg_temp.add_session(t_sales, '2026-12-14', '2026-12-15', 'VIRTUAL', 25, 'https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud-dec',
        NULL, NULL, ARRAY[]::bigint[], pg_temp.d('2026-11-10'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_tab, '2026-12-16', '2026-12-16', 'VIRTUAL', 25, 'https://zoom.us/j/7731200999', NULL, NULL,
        ARRAY[x_rivo], pg_temp.d('2026-11-11'));
    PERFORM pg_temp.auto(s);
    s := pg_temp.add_session(t_dev, '2026-12-16', '2026-12-18', 'HYBRID', 15, 'https://meet.google.com/spoon-apex-lwc-dec',
        'MG', 'Antananarivo Training Room', ARRAY[i0, i2], pg_temp.d('2026-11-12'));
    PERFORM pg_temp.auto(s);

    -- =================== ARCHIVAGE ET DÉSACTIVATIONS ===================
    -- GDPR remplacée par Information Security Awareness (aucune session, dans aucun parcours publié)
    PERFORM pg_temp.st_training(t_gdpr, 'ARCHIVED', pg_temp.d('2026-10-26'));
    -- Partenariat avec Vakinankaratra Digital terminé : le formateur, puis l'entreprise
    PERFORM pg_temp.st_trainer(x_mamy, 'INACTIVE', pg_temp.d('2026-10-12 10:00'));
    PERFORM pg_temp.st_company(c_vaki, 'INACTIVE', pg_temp.d('2026-10-12 10:05'));
    -- Partenariat avec Antsiva suspendu
    PERFORM pg_temp.st_trainer(x_tiana, 'INACTIVE', pg_temp.d('2026-10-30 10:00'));
    PERFORM pg_temp.st_company(c_antsiva, 'INACTIVE', pg_temp.d('2026-10-30 10:05'));

    -- =================== CONTRÔLES ===================
    IF EXISTS (SELECT 1 FROM training_session s JOIN room r ON r.id = s.room_id
               WHERE s.max_participants > r.capacity) THEN
        RAISE EXCEPTION 'Une session dépasse la capacité de sa salle : rien n''a été enregistré';
    END IF;

    RAISE NOTICE 'Données créées : % entreprises, % formateurs externes, % formations, % parcours, % sessions.',
        (SELECT COUNT(*) FROM company),
        (SELECT COUNT(*) FROM trainer WHERE salesforce_employee_id IS NULL),
        (SELECT COUNT(*) FROM training),
        (SELECT COUNT(*) FROM learning_path),
        (SELECT COUNT(*) FROM training_session);
    IF nb_internal = 0 THEN
        RAISE NOTICE 'Aucun formateur interne actif : leurs affectations ont été ignorées (importe-les depuis Salesforce, puis relance reset + data).';
    ELSIF nb_internal < 10 THEN
        RAISE NOTICE 'Seulement % formateurs internes actifs : certains sont affectés à plusieurs formations (10 conseillés).', nb_internal;
    END IF;
END $$;

COMMIT;