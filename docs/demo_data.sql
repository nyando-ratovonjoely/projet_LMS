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
-- Toutes les dates sont RELATIVES à aujourd'hui.
-- Formateurs créés : EXTERNES uniquement. Les formateurs INTERNES (importés depuis Salesforce
-- par l'application) sont affectés s'ils existent ; sinon, ces affectations sont ignorées.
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

-- n-ième formateur interne actif (0, 1, 2…), ou NULL s'il n'y en a pas assez
CREATE FUNCTION pg_temp.internal_trainer(n int) RETURNS bigint AS $$
    SELECT id FROM v_trainer_list
    WHERE trainer_type_code = 'INTERNAL' AND is_active
    ORDER BY id OFFSET n LIMIT 1;
$$ LANGUAGE sql;

-- Une heure précise d'un jour relatif à aujourd'hui, ex : at_day(-20, '00:05')
CREATE FUNCTION pg_temp.at_day(offset_days int, hhmm text) RETURNS timestamptz AS $$
    SELECT (CURRENT_DATE + offset_days)::timestamp + hhmm::time;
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

-- Changement automatique d'une session (le système, sans admin), à 00:05 le jour donné
CREATE FUNCTION pg_temp.st_session_auto(eid bigint, c text, offset_days int) RETURNS void AS $$
    INSERT INTO training_session_status_history (training_session_id, session_status_id, admin_id, changed_at, comment)
    VALUES (eid, pg_temp.ref('session_status', c), NULL, pg_temp.at_day(offset_days, '00:05'),
            'Automatic update (dates)');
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

-- Session : créée avec ses formateurs (dates relatives à aujourd'hui), statut PLANNED
CREATE FUNCTION pg_temp.add_session(tid bigint, start_offset int, end_offset int, mode text, maxp int,
                                    link text, abbr text, room_name text, trainers bigint[], at timestamptz)
RETURNS bigint AS $$
DECLARE sid bigint; tr bigint;
BEGIN
    INSERT INTO training_session (training_id, start_date, end_date, delivery_mode_id, max_participants,
                                  meeting_link, country_id, room_id, created_at, updated_at)
    VALUES (tid, CURRENT_DATE + start_offset, CURRENT_DATE + end_offset, pg_temp.ref('delivery_mode', mode), maxp,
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


-- =====================================================================
-- 2. LES DONNÉES (dans l'ordre où l'admin les aurait saisies)
-- =====================================================================
DO $$
DECLARE
    c_tech bigint; c_antsiva bigint; c_ocean bigint; c_iotc bigint;
    x_hery bigint; x_voahangy bigint; x_tiana bigint; x_arvind bigint; x_nadia bigint; x_sophie bigint;
    -- formateurs internes existants (importés depuis Salesforce), ou NULL
    i1 bigint := pg_temp.internal_trainer(0);
    i2 bigint := pg_temp.internal_trainer(1);
    i3 bigint := pg_temp.internal_trainer(2);
    i4 bigint := pg_temp.internal_trainer(3);
    i5 bigint := pg_temp.internal_trainer(4);
    t_admin bigint; t_dev bigint; t_sales bigint; t_agile bigint; t_ai bigint; t_lead bigint; t_gdpr bigint; t_integ bigint;
    p_onboard bigint; p_ai bigint; p_pm bigint;
    s1 bigint; s2 bigint; s3 bigint; s4 bigint; s5 bigint; s6 bigint; s7 bigint; s8 bigint; s9 bigint;
    m bigint; sec bigint; b text[];
BEGIN
    IF pg_temp.adm() IS NULL THEN
        RAISE EXCEPTION 'Aucun admin : démarre d''abord le backend (admin initial créé depuis secrets.yaml)';
    END IF;
    IF EXISTS (SELECT 1 FROM training) OR EXISTS (SELECT 1 FROM company) THEN
        RAISE EXCEPTION 'La base contient déjà des données : lance d''abord demo_reset.sql';
    END IF;

    -- =================== ENTREPRISES PARTENAIRES ===================
    c_tech := pg_temp.add_company('Tech Madagascar SARL', 'contact@techmada.mg', '+261 20 22 345 67',
        'Lot II M 85, Antsakaviro, Antananarivo', 'MG',
        'Technology training partner in Madagascar, specialised in agile methods and data compliance.',
        now() - interval '120 days');
    PERFORM pg_temp.add_tax_id(c_tech, 'NIF', '3001234567');
    PERFORM pg_temp.add_tax_id(c_tech, 'STAT', '62011112015001234');
    PERFORM pg_temp.created_company(c_tech, now() - interval '120 days');

    c_ocean := pg_temp.add_company('Ocean Digital Ltd', 'hello@oceandigital.mu', '+230 404 1200',
        'Cybercity, Ebene', 'MU',
        'Mauritian consultancy delivering data and AI training for the Indian Ocean region.',
        now() - interval '115 days');
    PERFORM pg_temp.add_tax_id(c_ocean, 'BRN', 'C15123456');
    PERFORM pg_temp.add_tax_id(c_ocean, 'TAN', '27123456');
    PERFORM pg_temp.created_company(c_ocean, now() - interval '115 days');

    c_antsiva := pg_temp.add_company('Antsiva Formation', 'contact@antsiva-formation.mg', '+261 34 20 456 78',
        'Analakely, Antananarivo', 'MG',
        'Malagasy training centre for digital marketing and CRM tools.',
        now() - interval '110 days');
    PERFORM pg_temp.add_tax_id(c_antsiva, 'NIF', '4002345678');
    PERFORM pg_temp.add_tax_id(c_antsiva, 'STAT', '85591112016002345');
    PERFORM pg_temp.created_company(c_antsiva, now() - interval '110 days');

    c_iotc := pg_temp.add_company('Indian Ocean Training Co', 'info@iotc-training.mu', '+230 211 5500',
        'Royal Street, Port Louis', 'MU',
        'Management and leadership training provider.',
        now() - interval '100 days');
    PERFORM pg_temp.add_tax_id(c_iotc, 'BRN', 'C18098765');
    PERFORM pg_temp.add_tax_id(c_iotc, 'TAN', '27654321');
    PERFORM pg_temp.created_company(c_iotc, now() - interval '100 days');

    -- Modifications ultérieures
    b := pg_temp.snap_company(c_tech);
    UPDATE company SET phone = '+261 20 22 345 99', updated_at = now() - interval '60 days' WHERE id = c_tech;
    PERFORM pg_temp.log_update('COMPANY', c_tech, now() - interval '60 days', b, pg_temp.snap_company(c_tech));

    b := pg_temp.snap_company(c_iotc);
    UPDATE company SET brief = 'Management, leadership and soft-skills training provider for Mauritian companies.',
                       updated_at = now() - interval '40 days' WHERE id = c_iotc;
    PERFORM pg_temp.log_update('COMPANY', c_iotc, now() - interval '40 days', b, pg_temp.snap_company(c_iotc));

    -- =================== FORMATEURS EXTERNES ===================
    x_hery := pg_temp.add_external('Hery', 'Andriamanana', 'hery.andriamanana@techmada.mg', '+261 34 05 123 45',
        'MG', 'Agile & Scrum Coaching', c_tech, now() - interval '118 days');
    x_voahangy := pg_temp.add_external('Voahangy', 'Rasoanaivo', 'voahangy.rasoanaivo@techmada.mg', '+261 33 11 456 78',
        'MG', 'Data Privacy & Compliance', c_tech, now() - interval '117 days');
    x_arvind := pg_temp.add_external('Arvind', 'Ramgoolam', 'arvind.ramgoolam@oceandigital.mu', '+230 5744 1122',
        'MU', 'Data Cloud & AI', c_ocean, now() - interval '113 days');
    x_nadia := pg_temp.add_external('Nadia', 'Jhurry', 'nadia.jhurry@oceandigital.mu', '+230 5791 2233',
        'MU', 'Analytics & Dashboards', c_ocean, now() - interval '112 days');
    x_tiana := pg_temp.add_external('Tiana', 'Rakotondrabe', 'tiana.rakotondrabe@antsiva-formation.mg', '+261 32 07 654 32',
        'MG', 'Digital Marketing & CRM', c_antsiva, now() - interval '108 days');
    x_sophie := pg_temp.add_external('Sophie', 'Lagesse', 'sophie.lagesse@iotc-training.mu', '+230 5789 3344',
        'MU', 'Leadership & Team Management', c_iotc, now() - interval '98 days');

    -- Spécialité précisée plus tard
    b := pg_temp.snap_trainer(x_voahangy);
    UPDATE trainer SET specialty = 'Data Privacy & GDPR Compliance', updated_at = now() - interval '50 days' WHERE id = x_voahangy;
    PERFORM pg_temp.log_update('TRAINER', x_voahangy, now() - interval '50 days', b, pg_temp.snap_trainer(x_voahangy));

    -- =================== FORMATIONS ===================

    -- 1. Salesforce Administrator Essentials : créée, programme complété, publiée, 2 formateurs internes
    t_admin := pg_temp.add_training('Salesforce Administrator Essentials',
        'Configure and manage a Salesforce org: users, security, data model and automation.',
        'TECHNICAL', 2, 'FACE_TO_FACE', 'BEGINNER', 'INTERNAL', 20,
        E'Two days to become autonomous on the daily administration of a Salesforce org.\n- Org setup and users\n- Security and sharing model\n- Objects, fields and relationships',
        'Configure an org, manage users and security, build a data model and automate processes with Flow.',
        ARRAY['F0', 'G0', 'G1'], ARRAY['Technical Expertise:BASIC', 'Business Acumen:BASIC'],
        now() - interval '100 days');
    m := pg_temp.add_module(t_admin, 1, 'Org Setup and Users');
    PERFORM pg_temp.add_lesson(m, 1, 'Navigating Setup and company settings', 'THEORY', 60);
    PERFORM pg_temp.add_lesson(m, 2, 'Creating users, profiles and roles', 'PRACTICE', 90);
    PERFORM pg_temp.add_link(m, 1, 'Trailhead - Admin Beginner', 'https://trailhead.salesforce.com/content/learn/trails/force_com_admin_beginner');
    m := pg_temp.add_module(t_admin, 2, 'Security and Data Model');
    PERFORM pg_temp.add_lesson(m, 1, 'Sharing model: OWD, roles and sharing rules', 'THEORY', 90);
    PERFORM pg_temp.add_lesson(m, 2, 'Custom objects, fields and relationships', 'PRACTICE', 120);
    PERFORM pg_temp.created_training(t_admin, now() - interval '100 days');
    -- Mise à jour : un module "Automation" ajouté et le programme complété
    b := pg_temp.snap_training(t_admin);
    m := pg_temp.add_module(t_admin, 3, 'Automation');
    PERFORM pg_temp.add_lesson(m, 1, 'Validation rules and formulas', 'EXERCISE', 60);
    PERFORM pg_temp.add_lesson(m, 2, 'Building a record-triggered Flow', 'CASE_STUDY', 120);
    UPDATE training SET outline = E'Two days to become autonomous on the daily administration of a Salesforce org.\n- Org setup and users\n- Security and sharing model\n- Objects, fields and relationships\n- Flows and validation rules',
                        updated_at = now() - interval '96 days' WHERE id = t_admin;
    PERFORM pg_temp.log_update('TRAINING', t_admin, now() - interval '96 days', b, pg_temp.snap_training(t_admin));
    PERFORM pg_temp.st_training(t_admin, 'PUBLISHED', now() - interval '95 days');
    PERFORM pg_temp.assign_training(t_admin, i1, now() - interval '94 days');
    PERFORM pg_temp.assign_training(t_admin, i2, now() - interval '93 days');

    -- 2. Apex & Lightning Web Components : publiée, 2 internes, nombre de places modifié ensuite
    t_dev := pg_temp.add_training('Apex & Lightning Web Components',
        'Develop on the Salesforce platform with Apex, SOQL and Lightning Web Components.',
        'TECHNICAL', 3, 'HYBRID', 'INTERMEDIATE', 'INTERNAL', 15,
        E'Hands-on development training for consultants who already know Salesforce administration.\n- Apex classes, triggers and tests\n- SOQL and governor limits\n- Lightning Web Components',
        'Write tested Apex code, respect governor limits and build Lightning Web Components.',
        ARRAY['G1', 'G2', 'G3'], ARRAY['Technical Expertise:INTERMEDIATE'],
        now() - interval '90 days');
    m := pg_temp.add_module(t_dev, 1, 'Apex Fundamentals');
    PERFORM pg_temp.add_lesson(m, 1, 'Apex syntax, classes and collections', 'THEORY', 90);
    PERFORM pg_temp.add_lesson(m, 2, 'SOQL, DML and governor limits', 'PRACTICE', 120);
    PERFORM pg_temp.add_lesson(m, 3, 'Triggers and the trigger handler pattern', 'PRACTICE', 120);
    m := pg_temp.add_module(t_dev, 2, 'Testing and Deployment');
    PERFORM pg_temp.add_lesson(m, 1, 'Writing unit tests and test data', 'EXERCISE', 90);
    PERFORM pg_temp.add_lesson(m, 2, 'Deploying with the Salesforce CLI', 'THEORY', 60);
    m := pg_temp.add_module(t_dev, 3, 'Lightning Web Components');
    PERFORM pg_temp.add_lesson(m, 1, 'LWC structure, data binding and events', 'THEORY', 90);
    PERFORM pg_temp.add_lesson(m, 2, 'Building a component with Apex data', 'CASE_STUDY', 150);
    PERFORM pg_temp.created_training(t_dev, now() - interval '90 days');
    PERFORM pg_temp.st_training(t_dev, 'PUBLISHED', now() - interval '88 days');
    PERFORM pg_temp.assign_training(t_dev, i1, now() - interval '87 days');
    PERFORM pg_temp.assign_training(t_dev, i3, now() - interval '86 days');
    b := pg_temp.snap_training(t_dev);
    UPDATE training SET max_participants = 16, updated_at = now() - interval '60 days' WHERE id = t_dev;
    PERFORM pg_temp.log_update('TRAINING', t_dev, now() - interval '60 days', b, pg_temp.snap_training(t_dev));

    -- 3. Sales Cloud for Consultants : description revue avant publication, 1 interne
    t_sales := pg_temp.add_training('Sales Cloud for Consultants',
        'Configure the Sales Cloud lead-to-cash process.',
        'SALES', 1.5, 'VIRTUAL', 'INTERMEDIATE', 'INTERNAL', 25,
        E'The Sales Cloud features most often requested by customers, seen from a consultant point of view.\n- Leads, accounts and opportunities\n- Forecasts and reports\n- Running a discovery workshop',
        'Map a customer sales process to Sales Cloud and lead a discovery workshop.',
        ARRAY['G0', 'G1', 'G2'], ARRAY['Business Acumen:INTERMEDIATE'],
        now() - interval '85 days');
    m := pg_temp.add_module(t_sales, 1, 'Lead to Opportunity');
    PERFORM pg_temp.add_lesson(m, 1, 'Leads, conversion and assignment rules', 'THEORY', 60);
    PERFORM pg_temp.add_lesson(m, 2, 'Opportunities, stages and products', 'PRACTICE', 90);
    m := pg_temp.add_module(t_sales, 2, 'Forecasting and Reporting');
    PERFORM pg_temp.add_lesson(m, 1, 'Collaborative forecasts', 'THEORY', 60);
    PERFORM pg_temp.add_lesson(m, 2, 'Reports and dashboards for sales managers', 'EXERCISE', 90);
    m := pg_temp.add_module(t_sales, 3, 'Customer Discovery');
    PERFORM pg_temp.add_lesson(m, 1, 'Running a discovery workshop', 'CASE_STUDY', 120);
    PERFORM pg_temp.created_training(t_sales, now() - interval '85 days');
    b := pg_temp.snap_training(t_sales);
    UPDATE training SET description = 'Understand and configure the Sales Cloud lead-to-cash process for customer projects.',
                        updated_at = now() - interval '84 days' WHERE id = t_sales;
    PERFORM pg_temp.log_update('TRAINING', t_sales, now() - interval '84 days', b, pg_temp.snap_training(t_sales));
    PERFORM pg_temp.st_training(t_sales, 'PUBLISHED', now() - interval '83 days');
    PERFORM pg_temp.assign_training(t_sales, i4, now() - interval '82 days');

    -- 4. Agile Project Management with Scrum : fournisseur externe, 2 externes
    t_agile := pg_temp.add_training('Agile Project Management with Scrum',
        'Run Salesforce projects with Scrum: roles, ceremonies, backlog and estimation.',
        'PROJECT_MANAGEMENT', 2, 'FACE_TO_FACE', 'BEGINNER', 'EXTERNAL', 20,
        E'A practical introduction to Scrum applied to CRM implementation projects.\n- Scrum roles and ceremonies\n- User stories and backlog\n- Estimation and sprint planning',
        'Organise a project in sprints, write user stories and facilitate Scrum ceremonies.',
        ARRAY['G2', 'G3', 'G4', 'G5'], ARRAY['Project Management:BASIC', 'Leadership:BASIC'],
        now() - interval '80 days');
    m := pg_temp.add_module(t_agile, 1, 'Scrum Framework');
    PERFORM pg_temp.add_lesson(m, 1, 'Agile values and the Scrum framework', 'THEORY', 90);
    PERFORM pg_temp.add_lesson(m, 2, 'Roles: Product Owner, Scrum Master, team', 'THEORY', 60);
    m := pg_temp.add_module(t_agile, 2, 'Backlog and Planning');
    PERFORM pg_temp.add_lesson(m, 1, 'Writing good user stories', 'EXERCISE', 90);
    PERFORM pg_temp.add_lesson(m, 2, 'Estimation with planning poker', 'PRACTICE', 60);
    PERFORM pg_temp.add_lesson(m, 3, 'Sprint simulation', 'CASE_STUDY', 150);
    PERFORM pg_temp.created_training(t_agile, now() - interval '80 days');
    PERFORM pg_temp.st_training(t_agile, 'PUBLISHED', now() - interval '78 days');
    PERFORM pg_temp.assign_training(t_agile, x_hery, now() - interval '77 days');
    PERFORM pg_temp.assign_training(t_agile, x_sophie, now() - interval '76 days');

    -- 5. Einstein AI & Data Cloud Fundamentals : fournisseur externe, 2 externes
    t_ai := pg_temp.add_training('Einstein AI & Data Cloud Fundamentals',
        'Discover Salesforce AI and Data Cloud use cases and how to position them with customers.',
        'AI_DATA', 1, 'VIRTUAL', 'INTERMEDIATE', 'EXTERNAL', 30,
        E'An overview of the Salesforce AI offer for consultants and pre-sales.\n- Data Cloud concepts\n- Einstein and generative AI\n- Responsible AI',
        'Explain Data Cloud and Einstein AI use cases and identify AI opportunities in a project.',
        ARRAY['G3', 'G4', 'G5', 'G6'], ARRAY['AI Driven:INTERMEDIATE', 'AI Solution Architect:BASIC'],
        now() - interval '75 days');
    m := pg_temp.add_module(t_ai, 1, 'Data Cloud');
    PERFORM pg_temp.add_lesson(m, 1, 'Data Cloud concepts: ingestion, harmonisation, segments', 'THEORY', 90);
    PERFORM pg_temp.add_lesson(m, 2, 'Demo: unifying customer profiles', 'VIDEO', 45);
    m := pg_temp.add_module(t_ai, 2, 'Einstein and Generative AI');
    PERFORM pg_temp.add_lesson(m, 1, 'Predictive and generative AI in Salesforce', 'THEORY', 60);
    PERFORM pg_temp.add_lesson(m, 2, 'Responsible AI and the trust layer', 'CASE_STUDY', 60);
    PERFORM pg_temp.created_training(t_ai, now() - interval '75 days');
    PERFORM pg_temp.st_training(t_ai, 'PUBLISHED', now() - interval '73 days');
    PERFORM pg_temp.assign_training(t_ai, x_arvind, now() - interval '72 days');
    PERFORM pg_temp.assign_training(t_ai, x_nadia, now() - interval '71 days');

    -- 6. GDPR & Data Privacy Essentials : publiée, puis archivée
    t_gdpr := pg_temp.add_training('GDPR & Data Privacy Essentials',
        'Understand GDPR obligations when handling customer data in CRM projects.',
        'COMPLIANCE', 0.5, 'ELEARNING', 'BEGINNER', 'EXTERNAL', NULL,
        E'Short e-learning on personal data protection.\n- GDPR principles\n- Data subject rights',
        'Apply the main GDPR principles in a Salesforce project.',
        ARRAY['ALL'], ARRAY['Business Acumen:BASIC'],
        now() - interval '110 days');
    m := pg_temp.add_module(t_gdpr, 1, 'GDPR Basics');
    PERFORM pg_temp.add_lesson(m, 1, 'GDPR principles and legal bases', 'THEORY', 60);
    PERFORM pg_temp.add_lesson(m, 2, 'Data subject rights in Salesforce', 'VIDEO', 30);
    PERFORM pg_temp.created_training(t_gdpr, now() - interval '110 days');
    PERFORM pg_temp.st_training(t_gdpr, 'PUBLISHED', now() - interval '108 days');
    PERFORM pg_temp.assign_training(t_gdpr, x_voahangy, now() - interval '107 days');
    PERFORM pg_temp.st_training(t_gdpr, 'ARCHIVED', now() - interval '20 days');

    -- 7. Leading High-Performing Teams : brouillon, structure complétée
    t_lead := pg_temp.add_training('Leading High-Performing Teams',
        'Develop the leadership skills needed to manage consulting teams.',
        'LEADERSHIP', 1, 'FACE_TO_FACE', 'ADVANCED', 'EXTERNAL', 12,
        E'For senior consultants and managers who lead project teams.\n- Leadership styles\n- Feedback and difficult conversations',
        'Adapt a leadership style, give constructive feedback and manage conflicts.',
        ARRAY['G6', 'G7', 'G8'], ARRAY['Leadership:ADVANCED'],
        now() - interval '6 days');
    m := pg_temp.add_module(t_lead, 1, 'Leadership Styles');
    PERFORM pg_temp.add_lesson(m, 1, 'Situational leadership', 'THEORY', 90);
    PERFORM pg_temp.created_training(t_lead, now() - interval '6 days');
    b := pg_temp.snap_training(t_lead);
    PERFORM pg_temp.add_lesson(m, 2, 'Feedback role-play', 'PRACTICE', 90);
    UPDATE training SET updated_at = now() - interval '5 days' WHERE id = t_lead;
    PERFORM pg_temp.log_update('TRAINING', t_lead, now() - interval '5 days', b, pg_temp.snap_training(t_lead));

    -- 8. Salesforce Integration Patterns : brouillon récent
    t_integ := pg_temp.add_training('Salesforce Integration Patterns',
        'Design integrations between Salesforce and external systems with REST APIs and events.',
        'TECHNICAL', 2, 'VIRTUAL', 'ADVANCED', 'INTERNAL', 15,
        E'Integration architecture for experienced developers.\n- REST and Bulk APIs\n- OAuth 2.0 flows\n- Platform Events',
        'Choose the right integration pattern and secure it with OAuth 2.0.',
        ARRAY['G3', 'G4', 'G5'], ARRAY['Technical Expertise:ADVANCED', 'AI Solution Architect:INTERMEDIATE'],
        now() - interval '2 days');
    m := pg_temp.add_module(t_integ, 1, 'APIs and Security');
    PERFORM pg_temp.add_lesson(m, 1, 'REST API and SOQL queries', 'THEORY', 90);
    PERFORM pg_temp.add_lesson(m, 2, 'OAuth 2.0: authorization code and client credentials', 'PRACTICE', 120);
    m := pg_temp.add_module(t_integ, 2, 'Event-Driven Integration');
    PERFORM pg_temp.add_lesson(m, 1, 'Platform Events and Change Data Capture', 'THEORY', 90);
    PERFORM pg_temp.created_training(t_integ, now() - interval '2 days');

    -- =================== LEARNING PATHS ===================

    -- Parcours 1 : publié, description revue ensuite
    p_onboard := pg_temp.add_path('Salesforce Consultant Onboarding',
        'The first path for every new consultant.', now() - interval '80 days');
    sec := pg_temp.add_section(p_onboard, 1, 'Foundations');
    PERFORM pg_temp.add_section_training(sec, t_admin, 1);
    PERFORM pg_temp.add_section_training(sec, t_sales, 2);
    sec := pg_temp.add_section(p_onboard, 2, 'Going Technical');
    PERFORM pg_temp.add_section_training(sec, t_dev, 1);
    PERFORM pg_temp.created_path(p_onboard, now() - interval '80 days');
    PERFORM pg_temp.st_path(p_onboard, 'PUBLISHED', now() - interval '79 days');
    b := pg_temp.snap_path(p_onboard);
    UPDATE learning_path SET description = 'The first path for every new consultant: administration, sales process, then development.',
                             updated_at = now() - interval '50 days' WHERE id = p_onboard;
    PERFORM pg_temp.log_update('LEARNING_PATH', p_onboard, now() - interval '50 days', b, pg_temp.snap_path(p_onboard));

    -- Parcours 2 : publié, archivé, puis republié
    p_pm := pg_temp.add_path('Project Leadership Path',
        'Agile methods and AI awareness for future project leads.', now() - interval '65 days');
    sec := pg_temp.add_section(p_pm, 1, 'Agile Delivery');
    PERFORM pg_temp.add_section_training(sec, t_agile, 1);
    sec := pg_temp.add_section(p_pm, 2, 'Innovation');
    PERFORM pg_temp.add_section_training(sec, t_ai, 1);
    PERFORM pg_temp.created_path(p_pm, now() - interval '65 days');
    PERFORM pg_temp.st_path(p_pm, 'PUBLISHED', now() - interval '64 days');
    PERFORM pg_temp.st_path(p_pm, 'ARCHIVED', now() - interval '30 days');
    PERFORM pg_temp.st_path(p_pm, 'PUBLISHED', now() - interval '25 days');

    -- Parcours 3 : brouillon, une section ajoutée le lendemain
    p_ai := pg_temp.add_path('AI & Data Track',
        'For consultants who want to position Salesforce AI and Data Cloud with customers.', now() - interval '10 days');
    sec := pg_temp.add_section(p_ai, 1, 'Discover AI');
    PERFORM pg_temp.add_section_training(sec, t_ai, 1);
    PERFORM pg_temp.created_path(p_ai, now() - interval '10 days');
    b := pg_temp.snap_path(p_ai);
    sec := pg_temp.add_section(p_ai, 2, 'Business Context');
    PERFORM pg_temp.add_section_training(sec, t_sales, 1);
    UPDATE learning_path SET updated_at = now() - interval '9 days' WHERE id = p_ai;
    PERFORM pg_temp.log_update('LEARNING_PATH', p_ai, now() - interval '9 days', b, pg_temp.snap_path(p_ai));

    -- =================== SESSIONS (Madagascar et Maurice) ===================

    -- S8 : il y a 40 jours, terminée (passages automatiques)
    s8 := pg_temp.add_session(t_agile, -40, -39, 'FACE_TO_FACE', 20, NULL, 'MU', 'Ebene Training Room',
        ARRAY[x_hery], now() - interval '55 days');
    PERFORM pg_temp.st_session_auto(s8, 'IN_PROGRESS', -40);
    PERFORM pg_temp.st_session_auto(s8, 'COMPLETED', -38);

    -- S1 : il y a 20 jours, terminée (passages automatiques)
    s1 := pg_temp.add_session(t_admin, -20, -19, 'FACE_TO_FACE', 18, NULL, 'MU', 'Ebene Training Room',
        ARRAY[i2], now() - interval '40 days');
    PERFORM pg_temp.st_session_auto(s1, 'IN_PROGRESS', -20);
    PERFORM pg_temp.st_session_auto(s1, 'COMPLETED', -18);

    -- S9 : annulée (pas assez d'inscrits), replanifiée, puis dates modifiées
    s9 := pg_temp.add_session(t_ai, -5, -5, 'VIRTUAL', 30, 'https://zoom.us/j/7700112233', NULL, NULL,
        ARRAY[x_nadia], now() - interval '35 days');
    PERFORM pg_temp.st_session(s9, 'CANCELLED', now() - interval '28 days', 'Not enough participants registered');
    PERFORM pg_temp.st_session(s9, 'PLANNED', now() - interval '27 days', NULL);
    b := pg_temp.snap_session(s9);
    UPDATE training_session SET start_date = CURRENT_DATE + 3, end_date = CURRENT_DATE + 3,
                                updated_at = now() - interval '27 days' WHERE id = s9;
    PERFORM pg_temp.log_update('TRAINING_SESSION', s9, now() - interval '27 days', b, pg_temp.snap_session(s9));

    -- S2 : en cours aujourd'hui (passage automatique hier)
    s2 := pg_temp.add_session(t_dev, -1, 1, 'HYBRID', 15, 'https://meet.google.com/spoon-apex-lwc', 'MG',
        'Antananarivo Training Room', ARRAY[i1, i3], now() - interval '30 days');
    b := pg_temp.snap_session(s2);
    UPDATE training_session SET max_participants = 14, updated_at = now() - interval '25 days' WHERE id = s2;
    PERFORM pg_temp.log_update('TRAINING_SESSION', s2, now() - interval '25 days', b, pg_temp.snap_session(s2));
    PERFORM pg_temp.st_session_auto(s2, 'IN_PROGRESS', -1);

    -- S3 : dans 7 jours (virtuelle)
    s3 := pg_temp.add_session(t_sales, 7, 8, 'VIRTUAL', 25, 'https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud',
        NULL, NULL, ARRAY[i4, i5], now() - interval '20 days');

    -- S6 : prévue dans 10 jours, annulée (formateur indisponible)
    s6 := pg_temp.add_session(t_ai, 10, 10, 'VIRTUAL', 30, 'https://zoom.us/j/7712345678', NULL, NULL,
        ARRAY[x_arvind], now() - interval '18 days');
    PERFORM pg_temp.st_session(s6, 'CANCELLED', now() - interval '6 days',
        'Trainer unavailable on this date, to be rescheduled next month');

    -- S4 : dans 14 jours à Antananarivo (dates décalées de 2 jours après la création)
    s4 := pg_temp.add_session(t_admin, 12, 13, 'FACE_TO_FACE', 20, NULL, 'MG', 'Antananarivo Training Room',
        ARRAY[i2], now() - interval '15 days');
    b := pg_temp.snap_session(s4);
    UPDATE training_session SET start_date = CURRENT_DATE + 14, end_date = CURRENT_DATE + 15,
                                updated_at = now() - interval '14 days' WHERE id = s4;
    PERFORM pg_temp.log_update('TRAINING_SESSION', s4, now() - interval '14 days', b, pg_temp.snap_session(s4));

    -- S5 : dans 21 jours à Port Louis (formateurs externes)
    s5 := pg_temp.add_session(t_agile, 21, 22, 'FACE_TO_FACE', 20, NULL, 'MU', 'Port Louis Conference Room',
        ARRAY[x_hery, x_sophie], now() - interval '12 days');

    -- S7 : dans 30 jours, pas encore de formateur
    s7 := pg_temp.add_session(t_sales, 30, 31, 'VIRTUAL', 25, 'https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud-2',
        NULL, NULL, ARRAY[]::bigint[], now() - interval '3 days');

    -- =================== DÉSACTIVATIONS ===================
    -- Partenariat avec Antsiva suspendu : l'entreprise et son formateur sont désactivés
    PERFORM pg_temp.st_trainer(x_tiana, 'INACTIVE', now() - interval '15 days');
    PERFORM pg_temp.st_company(c_antsiva, 'INACTIVE', now() - interval '15 days');

    RAISE NOTICE 'Données créées : 4 entreprises, 6 formateurs externes, 8 formations, 3 parcours, 9 sessions.';
    IF i1 IS NULL THEN
        RAISE NOTICE 'Aucun formateur interne actif : leurs affectations ont été ignorées (importe-les depuis Salesforce, puis relance reset + data).';
    ELSIF i5 IS NULL THEN
        RAISE NOTICE 'Moins de 5 formateurs internes actifs : certaines affectations internes ont été ignorées.';
    END IF;
END $$;

COMMIT;
