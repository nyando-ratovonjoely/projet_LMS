--
-- PostgreSQL database dump
--

\restrict FxI5EuuuUo8aZhmBVt6UI3FdFvnYyO2wfVqmblofK7HwkXlPtcNfShBbfiYoLaN

-- Dumped from database version 18.6
-- Dumped by pg_dump version 18.6

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: action_type; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.action_type (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.action_type OWNER TO postgres;

--
-- Name: action_type_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.action_type_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.action_type_id_seq OWNER TO postgres;

--
-- Name: action_type_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.action_type_id_seq OWNED BY public.action_type.id;


--
-- Name: activation_status; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.activation_status (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.activation_status OWNER TO postgres;

--
-- Name: activation_status_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.activation_status_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.activation_status_id_seq OWNER TO postgres;

--
-- Name: activation_status_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.activation_status_id_seq OWNED BY public.activation_status.id;


--
-- Name: admin; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.admin (
    id bigint NOT NULL,
    first_name character varying(100) NOT NULL,
    last_name character varying(100) NOT NULL,
    email character varying(150) NOT NULL,
    password character varying(255),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.admin OWNER TO postgres;

--
-- Name: admin_action_field_change; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.admin_action_field_change (
    id bigint NOT NULL,
    admin_action_history_id bigint NOT NULL,
    field_name character varying(100) NOT NULL,
    old_value text,
    new_value text
);


ALTER TABLE public.admin_action_field_change OWNER TO postgres;

--
-- Name: admin_action_field_change_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.admin_action_field_change_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.admin_action_field_change_id_seq OWNER TO postgres;

--
-- Name: admin_action_field_change_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.admin_action_field_change_id_seq OWNED BY public.admin_action_field_change.id;


--
-- Name: admin_action_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.admin_action_history (
    id bigint NOT NULL,
    admin_id bigint,
    action_type_id smallint NOT NULL,
    entity_name character varying(50) NOT NULL,
    entity_id bigint NOT NULL,
    action_date timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.admin_action_history OWNER TO postgres;

--
-- Name: admin_action_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.admin_action_history_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.admin_action_history_id_seq OWNER TO postgres;

--
-- Name: admin_action_history_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.admin_action_history_id_seq OWNED BY public.admin_action_history.id;


--
-- Name: admin_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.admin_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.admin_id_seq OWNER TO postgres;

--
-- Name: admin_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.admin_id_seq OWNED BY public.admin.id;


--
-- Name: answer; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.answer (
    id bigint NOT NULL,
    question_id bigint NOT NULL,
    text character varying(500) NOT NULL,
    is_correct boolean DEFAULT false NOT NULL,
    "position" integer NOT NULL
);


ALTER TABLE public.answer OWNER TO postgres;

--
-- Name: answer_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.answer_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.answer_id_seq OWNER TO postgres;

--
-- Name: answer_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.answer_id_seq OWNED BY public.answer.id;


--
-- Name: attachment_type; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.attachment_type (
    id smallint NOT NULL,
    code character varying(10) NOT NULL,
    label character varying(50) NOT NULL
);


ALTER TABLE public.attachment_type OWNER TO postgres;

--
-- Name: attachment_type_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.attachment_type_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.attachment_type_id_seq OWNER TO postgres;

--
-- Name: attachment_type_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.attachment_type_id_seq OWNED BY public.attachment_type.id;


--
-- Name: company; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.company (
    id bigint NOT NULL,
    name character varying(200) NOT NULL,
    email character varying(150) NOT NULL,
    phone character varying(30),
    address character varying(255),
    country_id bigint NOT NULL,
    brief text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.company OWNER TO postgres;

--
-- Name: company_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.company_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.company_id_seq OWNER TO postgres;

--
-- Name: company_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.company_id_seq OWNED BY public.company.id;


--
-- Name: company_status_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.company_status_history (
    id bigint NOT NULL,
    company_id bigint NOT NULL,
    activation_status_id smallint NOT NULL,
    admin_id bigint,
    changed_at timestamp with time zone DEFAULT now() NOT NULL,
    comment character varying(255)
);


ALTER TABLE public.company_status_history OWNER TO postgres;

--
-- Name: company_status_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.company_status_history_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.company_status_history_id_seq OWNER TO postgres;

--
-- Name: company_status_history_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.company_status_history_id_seq OWNED BY public.company_status_history.id;


--
-- Name: company_tax_id; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.company_tax_id (
    id bigint NOT NULL,
    company_id bigint NOT NULL,
    tax_id_type_id bigint NOT NULL,
    value character varying(50) NOT NULL
);


ALTER TABLE public.company_tax_id OWNER TO postgres;

--
-- Name: company_tax_id_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.company_tax_id_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.company_tax_id_id_seq OWNER TO postgres;

--
-- Name: company_tax_id_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.company_tax_id_id_seq OWNED BY public.company_tax_id.id;


--
-- Name: competency; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.competency (
    id bigint CONSTRAINT competence_id_not_null NOT NULL,
    name character varying(150) CONSTRAINT competence_name_not_null NOT NULL
);


ALTER TABLE public.competency OWNER TO postgres;

--
-- Name: competency_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.competency_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.competency_id_seq OWNER TO postgres;

--
-- Name: competency_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.competency_id_seq OWNED BY public.competency.id;


--
-- Name: competency_level; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.competency_level (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.competency_level OWNER TO postgres;

--
-- Name: competency_level_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.competency_level_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.competency_level_id_seq OWNER TO postgres;

--
-- Name: competency_level_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.competency_level_id_seq OWNED BY public.competency_level.id;


--
-- Name: country; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.country (
    id bigint NOT NULL,
    name character varying(100) NOT NULL,
    abbreviation character varying(5) NOT NULL,
    phone_code character varying(5) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.country OWNER TO postgres;

--
-- Name: country_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.country_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.country_id_seq OWNER TO postgres;

--
-- Name: country_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.country_id_seq OWNED BY public.country.id;


--
-- Name: delivery_mode; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.delivery_mode (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.delivery_mode OWNER TO postgres;

--
-- Name: delivery_mode_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.delivery_mode_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.delivery_mode_id_seq OWNER TO postgres;

--
-- Name: delivery_mode_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.delivery_mode_id_seq OWNED BY public.delivery_mode.id;


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


ALTER TABLE public.flyway_schema_history OWNER TO postgres;

--
-- Name: learning_path; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.learning_path (
    id bigint NOT NULL,
    name character varying(200) NOT NULL,
    description text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.learning_path OWNER TO postgres;

--
-- Name: learning_path_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.learning_path_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.learning_path_id_seq OWNER TO postgres;

--
-- Name: learning_path_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.learning_path_id_seq OWNED BY public.learning_path.id;


--
-- Name: learning_path_section; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.learning_path_section (
    id bigint NOT NULL,
    learning_path_id bigint NOT NULL,
    title character varying(200) NOT NULL,
    "position" integer NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.learning_path_section OWNER TO postgres;

--
-- Name: learning_path_section_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.learning_path_section_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.learning_path_section_id_seq OWNER TO postgres;

--
-- Name: learning_path_section_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.learning_path_section_id_seq OWNED BY public.learning_path_section.id;


--
-- Name: learning_path_section_training; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.learning_path_section_training (
    learning_path_section_id bigint CONSTRAINT learning_path_section_trainin_learning_path_section_id_not_null NOT NULL,
    training_id bigint NOT NULL,
    "position" integer NOT NULL
);


ALTER TABLE public.learning_path_section_training OWNER TO postgres;

--
-- Name: learning_path_status; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.learning_path_status (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.learning_path_status OWNER TO postgres;

--
-- Name: learning_path_status_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.learning_path_status_history (
    id bigint NOT NULL,
    learning_path_id bigint NOT NULL,
    learning_path_status_id smallint NOT NULL,
    admin_id bigint,
    changed_at timestamp with time zone DEFAULT now() NOT NULL,
    comment character varying(255)
);


ALTER TABLE public.learning_path_status_history OWNER TO postgres;

--
-- Name: learning_path_status_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.learning_path_status_history_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.learning_path_status_history_id_seq OWNER TO postgres;

--
-- Name: learning_path_status_history_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.learning_path_status_history_id_seq OWNED BY public.learning_path_status_history.id;


--
-- Name: learning_path_status_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.learning_path_status_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.learning_path_status_id_seq OWNER TO postgres;

--
-- Name: learning_path_status_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.learning_path_status_id_seq OWNED BY public.learning_path_status.id;


--
-- Name: lesson; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.lesson (
    id bigint NOT NULL,
    module_id bigint NOT NULL,
    title character varying(200) NOT NULL,
    "position" integer NOT NULL,
    lesson_type_id smallint NOT NULL,
    duration_minutes integer NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.lesson OWNER TO postgres;

--
-- Name: lesson_attachment; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.lesson_attachment (
    id bigint NOT NULL,
    lesson_id bigint NOT NULL,
    attachment_type_id smallint NOT NULL,
    file_url character varying(500),
    file_extension character varying(10),
    external_link character varying(500),
    name character varying(255) NOT NULL,
    "position" integer NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.lesson_attachment OWNER TO postgres;

--
-- Name: lesson_attachment_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.lesson_attachment_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.lesson_attachment_id_seq OWNER TO postgres;

--
-- Name: lesson_attachment_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.lesson_attachment_id_seq OWNED BY public.lesson_attachment.id;


--
-- Name: lesson_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.lesson_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.lesson_id_seq OWNER TO postgres;

--
-- Name: lesson_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.lesson_id_seq OWNED BY public.lesson.id;


--
-- Name: lesson_type; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.lesson_type (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.lesson_type OWNER TO postgres;

--
-- Name: lesson_type_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.lesson_type_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.lesson_type_id_seq OWNER TO postgres;

--
-- Name: lesson_type_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.lesson_type_id_seq OWNED BY public.lesson_type.id;


--
-- Name: module; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.module (
    id bigint NOT NULL,
    training_id bigint NOT NULL,
    title character varying(200) NOT NULL,
    "position" integer NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.module OWNER TO postgres;

--
-- Name: module_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.module_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.module_id_seq OWNER TO postgres;

--
-- Name: module_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.module_id_seq OWNED BY public.module.id;


--
-- Name: question; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.question (
    id bigint NOT NULL,
    quiz_id bigint NOT NULL,
    statement text NOT NULL,
    "position" integer NOT NULL
);


ALTER TABLE public.question OWNER TO postgres;

--
-- Name: question_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.question_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.question_id_seq OWNER TO postgres;

--
-- Name: question_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.question_id_seq OWNED BY public.question.id;


--
-- Name: quiz; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.quiz (
    id bigint NOT NULL,
    training_id bigint NOT NULL,
    number_of_questions integer,
    duration_minutes integer,
    generated_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.quiz OWNER TO postgres;

--
-- Name: quiz_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.quiz_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.quiz_id_seq OWNER TO postgres;

--
-- Name: quiz_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.quiz_id_seq OWNED BY public.quiz.id;


--
-- Name: quiz_status; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.quiz_status (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.quiz_status OWNER TO postgres;

--
-- Name: quiz_status_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.quiz_status_history (
    id bigint NOT NULL,
    quiz_id bigint NOT NULL,
    quiz_status_id smallint NOT NULL,
    admin_id bigint,
    changed_at timestamp with time zone DEFAULT now() NOT NULL,
    comment character varying(255)
);


ALTER TABLE public.quiz_status_history OWNER TO postgres;

--
-- Name: quiz_status_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.quiz_status_history_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.quiz_status_history_id_seq OWNER TO postgres;

--
-- Name: quiz_status_history_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.quiz_status_history_id_seq OWNED BY public.quiz_status_history.id;


--
-- Name: quiz_status_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.quiz_status_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.quiz_status_id_seq OWNER TO postgres;

--
-- Name: quiz_status_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.quiz_status_id_seq OWNED BY public.quiz_status.id;


--
-- Name: room; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.room (
    id bigint NOT NULL,
    country_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    capacity integer,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_room_capacity CHECK (((capacity IS NULL) OR (capacity > 0)))
);


ALTER TABLE public.room OWNER TO postgres;

--
-- Name: room_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.room_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.room_id_seq OWNER TO postgres;

--
-- Name: room_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.room_id_seq OWNED BY public.room.id;


--
-- Name: session_status; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.session_status (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.session_status OWNER TO postgres;

--
-- Name: session_status_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.session_status_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.session_status_id_seq OWNER TO postgres;

--
-- Name: session_status_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.session_status_id_seq OWNED BY public.session_status.id;


--
-- Name: session_trainer; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.session_trainer (
    training_session_id bigint NOT NULL,
    trainer_id bigint NOT NULL
);


ALTER TABLE public.session_trainer OWNER TO postgres;

--
-- Name: target_role; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.target_role (
    id smallint NOT NULL,
    code character varying(50) NOT NULL,
    label character varying(150) NOT NULL
);


ALTER TABLE public.target_role OWNER TO postgres;

--
-- Name: target_role_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.target_role_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.target_role_id_seq OWNER TO postgres;

--
-- Name: target_role_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.target_role_id_seq OWNED BY public.target_role.id;


--
-- Name: tax_id_type; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.tax_id_type (
    id bigint NOT NULL,
    country_id bigint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.tax_id_type OWNER TO postgres;

--
-- Name: tax_id_type_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.tax_id_type_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.tax_id_type_id_seq OWNER TO postgres;

--
-- Name: tax_id_type_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.tax_id_type_id_seq OWNED BY public.tax_id_type.id;


--
-- Name: trainer; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.trainer (
    id bigint NOT NULL,
    trainer_type_id smallint NOT NULL,
    first_name character varying(100) NOT NULL,
    last_name character varying(100) NOT NULL,
    email character varying(150) NOT NULL,
    phone character varying(30),
    country_id bigint NOT NULL,
    specialty character varying(200) NOT NULL,
    company_id bigint,
    salesforce_employee_id character varying(100),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.trainer OWNER TO postgres;

--
-- Name: trainer_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.trainer_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.trainer_id_seq OWNER TO postgres;

--
-- Name: trainer_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.trainer_id_seq OWNED BY public.trainer.id;


--
-- Name: trainer_status_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.trainer_status_history (
    id bigint NOT NULL,
    trainer_id bigint NOT NULL,
    activation_status_id smallint NOT NULL,
    admin_id bigint,
    changed_at timestamp with time zone DEFAULT now() NOT NULL,
    comment character varying(255)
);


ALTER TABLE public.trainer_status_history OWNER TO postgres;

--
-- Name: trainer_status_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.trainer_status_history_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.trainer_status_history_id_seq OWNER TO postgres;

--
-- Name: trainer_status_history_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.trainer_status_history_id_seq OWNED BY public.trainer_status_history.id;


--
-- Name: trainer_type; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.trainer_type (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.trainer_type OWNER TO postgres;

--
-- Name: trainer_type_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.trainer_type_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.trainer_type_id_seq OWNER TO postgres;

--
-- Name: trainer_type_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.trainer_type_id_seq OWNED BY public.trainer_type.id;


--
-- Name: training; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training (
    id bigint NOT NULL,
    title character varying(200) NOT NULL,
    description text,
    category_id smallint CONSTRAINT training_category_id_not_null1 NOT NULL,
    number_of_days numeric(4,1) NOT NULL,
    delivery_mode_id smallint NOT NULL,
    level_id smallint CONSTRAINT training_level_id_not_null1 NOT NULL,
    provider_type_id smallint NOT NULL,
    max_participants integer,
    outline character varying(131072),
    outcomes character varying(255),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE public.training OWNER TO postgres;

--
-- Name: training_category; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_category (
    id smallint NOT NULL,
    code character varying(50) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.training_category OWNER TO postgres;

--
-- Name: training_category_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.training_category_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.training_category_id_seq OWNER TO postgres;

--
-- Name: training_category_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.training_category_id_seq OWNED BY public.training_category.id;


--
-- Name: training_competency; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_competency (
    training_id bigint NOT NULL,
    competency_id bigint NOT NULL,
    competency_level_id smallint NOT NULL
);


ALTER TABLE public.training_competency OWNER TO postgres;

--
-- Name: training_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.training_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.training_id_seq OWNER TO postgres;

--
-- Name: training_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.training_id_seq OWNED BY public.training.id;


--
-- Name: training_level; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_level (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.training_level OWNER TO postgres;

--
-- Name: training_level_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.training_level_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.training_level_id_seq OWNER TO postgres;

--
-- Name: training_level_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.training_level_id_seq OWNED BY public.training_level.id;


--
-- Name: training_session; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_session (
    id bigint NOT NULL,
    training_id bigint NOT NULL,
    start_date date NOT NULL,
    end_date date NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    delivery_mode_id smallint NOT NULL,
    max_participants integer,
    meeting_link character varying(500),
    country_id bigint,
    room_id bigint,
    CONSTRAINT chk_session_dates CHECK ((end_date >= start_date)),
    CONSTRAINT chk_session_max_participants CHECK (((max_participants IS NULL) OR (max_participants > 0)))
);


ALTER TABLE public.training_session OWNER TO postgres;

--
-- Name: training_session_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.training_session_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.training_session_id_seq OWNER TO postgres;

--
-- Name: training_session_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.training_session_id_seq OWNED BY public.training_session.id;


--
-- Name: training_session_status_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_session_status_history (
    id bigint NOT NULL,
    training_session_id bigint NOT NULL,
    session_status_id smallint NOT NULL,
    admin_id bigint,
    changed_at timestamp with time zone DEFAULT now() NOT NULL,
    comment character varying(255)
);


ALTER TABLE public.training_session_status_history OWNER TO postgres;

--
-- Name: training_session_status_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.training_session_status_history_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.training_session_status_history_id_seq OWNER TO postgres;

--
-- Name: training_session_status_history_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.training_session_status_history_id_seq OWNED BY public.training_session_status_history.id;


--
-- Name: training_status; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_status (
    id smallint NOT NULL,
    code character varying(20) NOT NULL,
    label character varying(100) NOT NULL
);


ALTER TABLE public.training_status OWNER TO postgres;

--
-- Name: training_status_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_status_history (
    id bigint NOT NULL,
    training_id bigint NOT NULL,
    training_status_id smallint NOT NULL,
    admin_id bigint,
    changed_at timestamp with time zone DEFAULT now() NOT NULL,
    comment character varying(255)
);


ALTER TABLE public.training_status_history OWNER TO postgres;

--
-- Name: training_status_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.training_status_history_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.training_status_history_id_seq OWNER TO postgres;

--
-- Name: training_status_history_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.training_status_history_id_seq OWNED BY public.training_status_history.id;


--
-- Name: training_status_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.training_status_id_seq
    AS smallint
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.training_status_id_seq OWNER TO postgres;

--
-- Name: training_status_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.training_status_id_seq OWNED BY public.training_status.id;


--
-- Name: training_target_role; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_target_role (
    training_id bigint NOT NULL,
    target_role_id smallint NOT NULL
);


ALTER TABLE public.training_target_role OWNER TO postgres;

--
-- Name: training_trainer; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.training_trainer (
    training_id bigint NOT NULL,
    trainer_id bigint NOT NULL
);


ALTER TABLE public.training_trainer OWNER TO postgres;

--
-- Name: v_admin_action_history; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_admin_action_history AS
 SELECT fc.id,
    h.id AS action_id,
    h.action_date,
    act.code AS action_code,
    act.label AS action_label,
    h.entity_name,
    h.entity_id,
    h.admin_id,
    (((a.first_name)::text || ' '::text) || (a.last_name)::text) AS admin_name,
    fc.field_name,
    fc.old_value,
    fc.new_value
   FROM (((public.admin_action_history h
     JOIN public.action_type act ON ((act.id = h.action_type_id)))
     LEFT JOIN public.admin a ON ((a.id = h.admin_id)))
     JOIN public.admin_action_field_change fc ON ((fc.admin_action_history_id = h.id)));


ALTER VIEW public.v_admin_action_history OWNER TO postgres;

--
-- Name: v_company_current_status; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_company_current_status AS
 SELECT DISTINCT ON (h.company_id) h.company_id,
    s.id AS status_id,
    s.code AS status_code,
    s.label AS status_label,
    h.changed_at
   FROM (public.company_status_history h
     JOIN public.activation_status s ON ((s.id = h.activation_status_id)))
  ORDER BY h.company_id, h.changed_at DESC, h.id DESC;


ALTER VIEW public.v_company_current_status OWNER TO postgres;

--
-- Name: v_company_list; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_company_list AS
 SELECT c.id,
    c.name,
    c.email,
    c.phone,
    c.country_id,
    co.name AS country_name,
    ((cs.status_code)::text = 'ACTIVE'::text) AS is_active,
    ( SELECT count(*) AS count
           FROM public.trainer t
          WHERE (t.company_id = c.id)) AS trainer_count,
    c.created_at,
    c.address
   FROM ((public.company c
     JOIN public.country co ON ((co.id = c.country_id)))
     JOIN public.v_company_current_status cs ON ((cs.company_id = c.id)));


ALTER VIEW public.v_company_list OWNER TO postgres;

--
-- Name: v_learning_path_current_status; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_learning_path_current_status AS
 SELECT DISTINCT ON (h.learning_path_id) h.learning_path_id,
    s.id AS status_id,
    s.code AS status_code,
    s.label AS status_label,
    h.changed_at
   FROM (public.learning_path_status_history h
     JOIN public.learning_path_status s ON ((s.id = h.learning_path_status_id)))
  ORDER BY h.learning_path_id, h.changed_at DESC, h.id DESC;


ALTER VIEW public.v_learning_path_current_status OWNER TO postgres;

--
-- Name: v_session_current_status; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_session_current_status AS
 SELECT DISTINCT ON (h.training_session_id) h.training_session_id,
    s.id AS status_id,
    s.code AS status_code,
    s.label AS status_label,
    h.changed_at
   FROM (public.training_session_status_history h
     JOIN public.session_status s ON ((s.id = h.session_status_id)))
  ORDER BY h.training_session_id, h.changed_at DESC, h.id DESC;


ALTER VIEW public.v_session_current_status OWNER TO postgres;

--
-- Name: v_trainer_current_status; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_trainer_current_status AS
 SELECT DISTINCT ON (h.trainer_id) h.trainer_id,
    s.id AS status_id,
    s.code AS status_code,
    s.label AS status_label,
    h.changed_at
   FROM (public.trainer_status_history h
     JOIN public.activation_status s ON ((s.id = h.activation_status_id)))
  ORDER BY h.trainer_id, h.changed_at DESC, h.id DESC;


ALTER VIEW public.v_trainer_current_status OWNER TO postgres;

--
-- Name: v_training_current_status; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_training_current_status AS
 SELECT DISTINCT ON (h.training_id) h.training_id,
    s.id AS status_id,
    s.code AS status_code,
    s.label AS status_label,
    h.changed_at
   FROM (public.training_status_history h
     JOIN public.training_status s ON ((s.id = h.training_status_id)))
  ORDER BY h.training_id, h.changed_at DESC, h.id DESC;


ALTER VIEW public.v_training_current_status OWNER TO postgres;

--
-- Name: v_dashboard_kpi; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_dashboard_kpi AS
 SELECT 1 AS id,
    ( SELECT count(*) AS count
           FROM public.v_training_current_status
          WHERE ((v_training_current_status.status_code)::text = 'PUBLISHED'::text)) AS published_trainings,
    ( SELECT count(*) AS count
           FROM public.v_training_current_status
          WHERE ((v_training_current_status.status_code)::text = 'DRAFT'::text)) AS draft_trainings,
    ( SELECT count(*) AS count
           FROM public.v_training_current_status
          WHERE ((v_training_current_status.status_code)::text = 'ARCHIVED'::text)) AS archived_trainings,
    ( SELECT count(*) AS count
           FROM ((public.trainer t
             JOIN public.v_trainer_current_status s ON ((s.trainer_id = t.id)))
             JOIN public.trainer_type tt ON ((tt.id = t.trainer_type_id)))
          WHERE (((s.status_code)::text = 'ACTIVE'::text) AND ((tt.code)::text = 'INTERNAL'::text))) AS active_internal_trainers,
    ( SELECT count(*) AS count
           FROM ((public.trainer t
             JOIN public.v_trainer_current_status s ON ((s.trainer_id = t.id)))
             JOIN public.trainer_type tt ON ((tt.id = t.trainer_type_id)))
          WHERE (((s.status_code)::text = 'ACTIVE'::text) AND ((tt.code)::text = 'EXTERNAL'::text))) AS active_external_trainers,
    ( SELECT count(*) AS count
           FROM public.company) AS total_companies,
    ( SELECT count(*) AS count
           FROM public.v_company_current_status
          WHERE ((v_company_current_status.status_code)::text = 'ACTIVE'::text)) AS active_companies,
    ( SELECT count(*) AS count
           FROM public.v_session_current_status
          WHERE ((v_session_current_status.status_code)::text <> 'CANCELLED'::text)) AS active_sessions,
    ( SELECT count(*) AS count
           FROM (public.training_session ts
             JOIN public.v_session_current_status cs ON ((cs.training_session_id = ts.id)))
          WHERE (((cs.status_code)::text = ANY ((ARRAY['PLANNED'::character varying, 'IN_PROGRESS'::character varying])::text[])) AND (NOT (EXISTS ( SELECT 1
                   FROM public.session_trainer st
                  WHERE (st.training_session_id = ts.id)))))) AS sessions_without_trainer,
    ( SELECT count(*) AS count
           FROM public.v_learning_path_current_status
          WHERE ((v_learning_path_current_status.status_code)::text <> 'ARCHIVED'::text)) AS active_learning_paths,
    ( SELECT count(DISTINCT st.training_id) AS count
           FROM ((public.learning_path_section_training st
             JOIN public.learning_path_section s ON ((s.id = st.learning_path_section_id)))
             JOIN public.v_learning_path_current_status lp ON ((lp.learning_path_id = s.learning_path_id)))
          WHERE ((lp.status_code)::text <> 'ARCHIVED'::text)) AS covered_trainings;


ALTER VIEW public.v_dashboard_kpi OWNER TO postgres;

--
-- Name: v_dashboard_trainer_workload; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_dashboard_trainer_workload AS
 SELECT trainer_id,
    first_name,
    last_name,
    training_count,
    session_count,
    (training_count + session_count) AS total_count
   FROM ( SELECT t.id AS trainer_id,
            t.first_name,
            t.last_name,
            ( SELECT count(*) AS count
                   FROM public.training_trainer tt
                  WHERE (tt.trainer_id = t.id)) AS training_count,
            ( SELECT count(*) AS count
                   FROM (public.session_trainer st
                     JOIN public.v_session_current_status cs ON ((cs.training_session_id = st.training_session_id)))
                  WHERE ((st.trainer_id = t.id) AND ((cs.status_code)::text <> 'CANCELLED'::text))) AS session_count
           FROM (public.trainer t
             JOIN public.v_trainer_current_status ts ON ((ts.trainer_id = t.id)))
          WHERE ((ts.status_code)::text = 'ACTIVE'::text)) w;


ALTER VIEW public.v_dashboard_trainer_workload OWNER TO postgres;

--
-- Name: v_dashboard_training_by_category; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_dashboard_training_by_category AS
 SELECT tc.id AS category_id,
    tc.label AS category_label,
    count(cs.training_id) FILTER (WHERE ((cs.status_code)::text <> 'ARCHIVED'::text)) AS training_count
   FROM ((public.training_category tc
     LEFT JOIN public.training t ON ((t.category_id = tc.id)))
     LEFT JOIN public.v_training_current_status cs ON ((cs.training_id = t.id)))
  GROUP BY tc.id, tc.label;


ALTER VIEW public.v_dashboard_training_by_category OWNER TO postgres;

--
-- Name: v_learning_path_list; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_learning_path_list AS
 SELECT lp.id,
    lp.name,
    lp.description,
    cs.status_id AS learning_path_status_id,
    cs.status_code,
    cs.status_label,
    ( SELECT count(*) AS count
           FROM public.learning_path_section s
          WHERE (s.learning_path_id = lp.id)) AS section_count,
    ( SELECT count(*) AS count
           FROM (public.learning_path_section s
             JOIN public.learning_path_section_training st ON ((st.learning_path_section_id = s.id)))
          WHERE (s.learning_path_id = lp.id)) AS training_count,
    ( SELECT COALESCE(sum(t.number_of_days), (0)::numeric) AS "coalesce"
           FROM ((public.learning_path_section s
             JOIN public.learning_path_section_training st ON ((st.learning_path_section_id = s.id)))
             JOIN public.training t ON ((t.id = st.training_id)))
          WHERE (s.learning_path_id = lp.id)) AS total_days,
    lp.created_at,
    lp.updated_at,
    ( SELECT string_agg((st.training_id)::text, ','::text) AS string_agg
           FROM (public.learning_path_section s
             JOIN public.learning_path_section_training st ON ((st.learning_path_section_id = s.id)))
          WHERE (s.learning_path_id = lp.id)) AS training_ids
   FROM (public.learning_path lp
     JOIN public.v_learning_path_current_status cs ON ((cs.learning_path_id = lp.id)));


ALTER VIEW public.v_learning_path_list OWNER TO postgres;

--
-- Name: v_quiz_current_status; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_quiz_current_status AS
 SELECT DISTINCT ON (h.quiz_id) h.quiz_id,
    s.id AS status_id,
    s.code AS status_code,
    s.label AS status_label,
    h.changed_at
   FROM (public.quiz_status_history h
     JOIN public.quiz_status s ON ((s.id = h.quiz_status_id)))
  ORDER BY h.quiz_id, h.changed_at DESC, h.id DESC;


ALTER VIEW public.v_quiz_current_status OWNER TO postgres;

--
-- Name: v_reference_data; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_reference_data AS
 SELECT ((ref_type || '-'::text) || ref_id) AS row_key,
    ref_type,
    ref_id,
    code,
    label
   FROM ( SELECT 'trainerTypes'::text AS ref_type,
            trainer_type.id AS ref_id,
            trainer_type.code,
            trainer_type.label
           FROM public.trainer_type
        UNION ALL
         SELECT 'trainingCategories'::text,
            training_category.id,
            training_category.code,
            training_category.label
           FROM public.training_category
        UNION ALL
         SELECT 'deliveryModes'::text,
            delivery_mode.id,
            delivery_mode.code,
            delivery_mode.label
           FROM public.delivery_mode
        UNION ALL
         SELECT 'trainingLevels'::text,
            training_level.id,
            training_level.code,
            training_level.label
           FROM public.training_level
        UNION ALL
         SELECT 'trainingStatuses'::text,
            training_status.id,
            training_status.code,
            training_status.label
           FROM public.training_status
        UNION ALL
         SELECT 'targetRoles'::text,
            target_role.id,
            target_role.code,
            target_role.label
           FROM public.target_role
        UNION ALL
         SELECT 'competencyLevels'::text,
            competency_level.id,
            competency_level.code,
            competency_level.label
           FROM public.competency_level
        UNION ALL
         SELECT 'lessonTypes'::text,
            lesson_type.id,
            lesson_type.code,
            lesson_type.label
           FROM public.lesson_type
        UNION ALL
         SELECT 'attachmentTypes'::text,
            attachment_type.id,
            attachment_type.code,
            attachment_type.label
           FROM public.attachment_type
        UNION ALL
         SELECT 'sessionStatuses'::text,
            session_status.id,
            session_status.code,
            session_status.label
           FROM public.session_status
        UNION ALL
         SELECT 'quizStatuses'::text,
            quiz_status.id,
            quiz_status.code,
            quiz_status.label
           FROM public.quiz_status
        UNION ALL
         SELECT 'actionTypes'::text,
            action_type.id,
            action_type.code,
            action_type.label
           FROM public.action_type
        UNION ALL
         SELECT 'activationStatuses'::text,
            activation_status.id,
            activation_status.code,
            activation_status.label
           FROM public.activation_status
        UNION ALL
         SELECT 'learningPathStatuses'::text,
            learning_path_status.id,
            learning_path_status.code,
            learning_path_status.label
           FROM public.learning_path_status) t;


ALTER VIEW public.v_reference_data OWNER TO postgres;

--
-- Name: v_session_list; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_session_list AS
 SELECT s.id,
    s.training_id,
    t.title AS training_title,
    s.start_date,
    s.end_date,
    s.delivery_mode_id,
    dm.code AS delivery_mode_code,
    dm.label AS delivery_mode_label,
    s.max_participants,
    s.meeting_link,
    s.country_id,
    co.name AS country_name,
    s.room_id,
    r.name AS room_name,
    cs.status_id AS session_status_id,
    cs.status_code,
    cs.status_label,
    ( SELECT count(*) AS count
           FROM public.session_trainer st
          WHERE (st.training_session_id = s.id)) AS trainer_count,
    ( SELECT string_agg((((tr.first_name)::text || ' '::text) || (tr.last_name)::text), '|'::text ORDER BY tr.last_name, tr.first_name) AS string_agg
           FROM (public.session_trainer st
             JOIN public.trainer tr ON ((tr.id = st.trainer_id)))
          WHERE (st.training_session_id = s.id)) AS trainer_names,
    s.created_at,
    s.updated_at,
    ( SELECT h.comment
           FROM public.training_session_status_history h
          WHERE (h.training_session_id = s.id)
          ORDER BY h.changed_at DESC, h.id DESC
         LIMIT 1) AS status_comment
   FROM (((((public.training_session s
     JOIN public.training t ON ((t.id = s.training_id)))
     JOIN public.delivery_mode dm ON ((dm.id = s.delivery_mode_id)))
     JOIN public.v_session_current_status cs ON ((cs.training_session_id = s.id)))
     LEFT JOIN public.country co ON ((co.id = s.country_id)))
     LEFT JOIN public.room r ON ((r.id = s.room_id)));


ALTER VIEW public.v_session_list OWNER TO postgres;

--
-- Name: v_trainer_list; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_trainer_list AS
 SELECT t.id,
    t.first_name,
    t.last_name,
    t.email,
    t.phone,
    t.specialty,
    ((ts.status_code)::text = 'ACTIVE'::text) AS is_active,
    tt.code AS trainer_type_code,
    tt.label AS trainer_type_label,
    t.country_id,
    co.name AS country_name,
    co.abbreviation AS country_code,
    t.company_id,
    c.name AS company_name,
    c.email AS company_email,
    t.salesforce_employee_id,
    t.created_at
   FROM ((((public.trainer t
     JOIN public.trainer_type tt ON ((tt.id = t.trainer_type_id)))
     JOIN public.country co ON ((co.id = t.country_id)))
     JOIN public.v_trainer_current_status ts ON ((ts.trainer_id = t.id)))
     LEFT JOIN public.company c ON ((c.id = t.company_id)));


ALTER VIEW public.v_trainer_list OWNER TO postgres;

--
-- Name: v_training_list; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.v_training_list AS
 SELECT t.id,
    t.title,
    t.description,
    t.number_of_days,
    t.category_id,
    tc.label AS category_label,
    cs.status_id AS training_status_id,
    cs.status_code,
    cs.status_label,
    tl.label AS level_label,
    dm.label AS delivery_mode_label,
    ( SELECT string_agg((tr.label)::text, '|'::text ORDER BY tr.id) AS string_agg
           FROM (public.training_target_role ttr
             JOIN public.target_role tr ON ((tr.id = ttr.target_role_id)))
          WHERE (ttr.training_id = t.id)) AS target_roles,
    ( SELECT count(*) AS count
           FROM public.module m
          WHERE (m.training_id = t.id)) AS module_count,
    t.created_at,
    t.updated_at
   FROM ((((public.training t
     JOIN public.training_category tc ON ((tc.id = t.category_id)))
     JOIN public.training_level tl ON ((tl.id = t.level_id)))
     JOIN public.delivery_mode dm ON ((dm.id = t.delivery_mode_id)))
     JOIN public.v_training_current_status cs ON ((cs.training_id = t.id)));


ALTER VIEW public.v_training_list OWNER TO postgres;

--
-- Name: action_type id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.action_type ALTER COLUMN id SET DEFAULT nextval('public.action_type_id_seq'::regclass);


--
-- Name: activation_status id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.activation_status ALTER COLUMN id SET DEFAULT nextval('public.activation_status_id_seq'::regclass);


--
-- Name: admin id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin ALTER COLUMN id SET DEFAULT nextval('public.admin_id_seq'::regclass);


--
-- Name: admin_action_field_change id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_action_field_change ALTER COLUMN id SET DEFAULT nextval('public.admin_action_field_change_id_seq'::regclass);


--
-- Name: admin_action_history id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_action_history ALTER COLUMN id SET DEFAULT nextval('public.admin_action_history_id_seq'::regclass);


--
-- Name: answer id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.answer ALTER COLUMN id SET DEFAULT nextval('public.answer_id_seq'::regclass);


--
-- Name: attachment_type id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.attachment_type ALTER COLUMN id SET DEFAULT nextval('public.attachment_type_id_seq'::regclass);


--
-- Name: company id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company ALTER COLUMN id SET DEFAULT nextval('public.company_id_seq'::regclass);


--
-- Name: company_status_history id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_status_history ALTER COLUMN id SET DEFAULT nextval('public.company_status_history_id_seq'::regclass);


--
-- Name: company_tax_id id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_tax_id ALTER COLUMN id SET DEFAULT nextval('public.company_tax_id_id_seq'::regclass);


--
-- Name: competency id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.competency ALTER COLUMN id SET DEFAULT nextval('public.competency_id_seq'::regclass);


--
-- Name: competency_level id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.competency_level ALTER COLUMN id SET DEFAULT nextval('public.competency_level_id_seq'::regclass);


--
-- Name: country id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.country ALTER COLUMN id SET DEFAULT nextval('public.country_id_seq'::regclass);


--
-- Name: delivery_mode id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.delivery_mode ALTER COLUMN id SET DEFAULT nextval('public.delivery_mode_id_seq'::regclass);


--
-- Name: learning_path id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path ALTER COLUMN id SET DEFAULT nextval('public.learning_path_id_seq'::regclass);


--
-- Name: learning_path_section id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_section ALTER COLUMN id SET DEFAULT nextval('public.learning_path_section_id_seq'::regclass);


--
-- Name: learning_path_status id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_status ALTER COLUMN id SET DEFAULT nextval('public.learning_path_status_id_seq'::regclass);


--
-- Name: learning_path_status_history id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_status_history ALTER COLUMN id SET DEFAULT nextval('public.learning_path_status_history_id_seq'::regclass);


--
-- Name: lesson id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson ALTER COLUMN id SET DEFAULT nextval('public.lesson_id_seq'::regclass);


--
-- Name: lesson_attachment id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_attachment ALTER COLUMN id SET DEFAULT nextval('public.lesson_attachment_id_seq'::regclass);


--
-- Name: lesson_type id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_type ALTER COLUMN id SET DEFAULT nextval('public.lesson_type_id_seq'::regclass);


--
-- Name: module id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.module ALTER COLUMN id SET DEFAULT nextval('public.module_id_seq'::regclass);


--
-- Name: question id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.question ALTER COLUMN id SET DEFAULT nextval('public.question_id_seq'::regclass);


--
-- Name: quiz id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz ALTER COLUMN id SET DEFAULT nextval('public.quiz_id_seq'::regclass);


--
-- Name: quiz_status id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz_status ALTER COLUMN id SET DEFAULT nextval('public.quiz_status_id_seq'::regclass);


--
-- Name: quiz_status_history id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz_status_history ALTER COLUMN id SET DEFAULT nextval('public.quiz_status_history_id_seq'::regclass);


--
-- Name: room id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.room ALTER COLUMN id SET DEFAULT nextval('public.room_id_seq'::regclass);


--
-- Name: session_status id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.session_status ALTER COLUMN id SET DEFAULT nextval('public.session_status_id_seq'::regclass);


--
-- Name: target_role id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.target_role ALTER COLUMN id SET DEFAULT nextval('public.target_role_id_seq'::regclass);


--
-- Name: tax_id_type id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.tax_id_type ALTER COLUMN id SET DEFAULT nextval('public.tax_id_type_id_seq'::regclass);


--
-- Name: trainer id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer ALTER COLUMN id SET DEFAULT nextval('public.trainer_id_seq'::regclass);


--
-- Name: trainer_status_history id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer_status_history ALTER COLUMN id SET DEFAULT nextval('public.trainer_status_history_id_seq'::regclass);


--
-- Name: trainer_type id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer_type ALTER COLUMN id SET DEFAULT nextval('public.trainer_type_id_seq'::regclass);


--
-- Name: training id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training ALTER COLUMN id SET DEFAULT nextval('public.training_id_seq'::regclass);


--
-- Name: training_category id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_category ALTER COLUMN id SET DEFAULT nextval('public.training_category_id_seq'::regclass);


--
-- Name: training_level id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_level ALTER COLUMN id SET DEFAULT nextval('public.training_level_id_seq'::regclass);


--
-- Name: training_session id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session ALTER COLUMN id SET DEFAULT nextval('public.training_session_id_seq'::regclass);


--
-- Name: training_session_status_history id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session_status_history ALTER COLUMN id SET DEFAULT nextval('public.training_session_status_history_id_seq'::regclass);


--
-- Name: training_status id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_status ALTER COLUMN id SET DEFAULT nextval('public.training_status_id_seq'::regclass);


--
-- Name: training_status_history id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_status_history ALTER COLUMN id SET DEFAULT nextval('public.training_status_history_id_seq'::regclass);


--
-- Data for Name: action_type; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.action_type (id, code, label) FROM stdin;
1	CREATE	Create
2	UPDATE	Update
3	DELETE	Delete
\.


--
-- Data for Name: activation_status; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.activation_status (id, code, label) FROM stdin;
1	ACTIVE	Active
2	INACTIVE	Inactive
\.


--
-- Data for Name: admin; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.admin (id, first_name, last_name, email, password, created_at, updated_at) FROM stdin;
1	nyando	ratovonjoely	nyando.ratovonjoely@spoonconsulting.com	\N	2026-10-21 14:51:17.121116+03	2026-10-21 14:51:17.121116+03
\.


--
-- Data for Name: admin_action_field_change; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.admin_action_field_change (id, admin_action_history_id, field_name, old_value, new_value) FROM stdin;
1	1	name	\N	Tech Madagascar SARL
2	1	email	\N	contact@techmada.mg
3	1	phone	\N	+261 34 00 000 00
4	1	address	\N	Antananarivo
5	1	countryId	\N	1
6	1	brief	\N	Partenaire de formation technique
7	1	active	\N	true
8	1	taxId_1	\N	3001234567
9	1	taxId_2	\N	12345678901234
10	2	email	contact@techmada.mg	direction@techmada.mg
11	2	phone	+261 34 00 000 00	+261 34 11 111 11
12	2	taxId_1	3001234567	3009999999
13	3	taxId_2	12345678901234	\N
14	4	active	true	false
15	5	active	false	true
16	6	name	\N	test
17	6	email	\N	test@gmail.com
18	6	phone	\N	+230 53146
19	6	address	\N	jdklaj
20	6	countryId	\N	2
21	6	brief	\N	dha
22	6	active	\N	true
23	6	taxId_3	\N	23
24	6	taxId_4	\N	324
25	7	email	direction@techmada.mg	direction@techmada.m
26	8	active	true	false
27	9	name	test	tes
28	10	email	direction@techmada.m	direction@techmada.mg
29	10	taxId_2	\N	12345678901234
30	11	taxId_2	12345678901234	\N
31	12	active	false	true
32	13	firstName	\N	Lova
33	13	lastName	\N	Randria
34	13	email	\N	lova.randria@techmada.mg
35	13	phone	\N	+261 34 55 666 77
36	13	countryId	\N	1
37	13	companyId	\N	3
38	13	specialty	\N	Data Engineering
39	13	active	\N	true
40	14	specialty	Data Engineering	Data Engineering & AI
41	15	firstName	\N	ando
42	15	lastName	\N	ratovo
43	15	email	\N	ando@gmail.com
44	15	phone	\N	+254 234567
45	15	countryId	\N	4
46	15	companyId	\N	3
47	15	specialty	\N	salesforce
48	15	active	\N	true
49	16	active	true	false
50	17	title	\N	Salesforce Fundamentals
51	17	description	\N	Introduction to the Salesforce platform
52	17	categoryId	\N	2
53	17	numberOfDays	\N	1.5
54	17	deliveryModeId	\N	1
55	17	levelId	\N	1
56	17	providerTypeId	\N	1
57	17	maxParticipants	\N	20
58	17	outline	\N	Introduction, Data model, Automation
59	17	outcomes	\N	Understand the Salesforce data model
60	17	statusId	\N	1
61	17	targetRoleIds	\N	3,4
62	17	competencies	\N	6:1
63	17	moduleCount	\N	1
64	17	lessonCount	\N	1
65	18	title	\N	je test
66	18	description	\N	test
67	18	categoryId	\N	1
68	18	numberOfDays	\N	0.1
69	18	deliveryModeId	\N	1
70	18	levelId	\N	1
71	18	providerTypeId	\N	2
72	18	maxParticipants	\N	7
73	18	outline	\N	test\ntest\ntest
74	18	outcomes	\N	test\ntest
75	18	statusId	\N	1
76	18	targetRoleIds	\N	2
77	18	competencies	\N	3:1
78	18	moduleCount	\N	1
79	18	lessonCount	\N	1
80	19	title	\N	Salesforce Fundamentals
81	19	description	\N	Introduction to the Salesforce platform
82	19	categoryId	\N	2
83	19	numberOfDays	\N	1.5
84	19	deliveryModeId	\N	1
85	19	levelId	\N	1
86	19	providerTypeId	\N	1
87	19	maxParticipants	\N	20
88	19	outline	\N	Introduction, Data model, Automation
89	19	outcomes	\N	Understand the Salesforce data model
90	19	statusId	\N	1
91	19	targetRoleIds	\N	3,4
92	19	competencies	\N	6:1
93	19	moduleCount	\N	1
94	19	lessonCount	\N	1
95	20	title	\N	ando
96	20	description	\N	gdq
97	20	categoryId	\N	1
98	20	numberOfDays	\N	7
99	20	deliveryModeId	\N	1
100	20	levelId	\N	1
101	20	providerTypeId	\N	2
102	20	maxParticipants	\N	56
103	20	outline	\N	dau
104	20	outcomes	\N	fdsu
105	20	statusId	\N	1
106	20	targetRoleIds	\N	16
107	20	competencies	\N	5:1
108	20	moduleCount	\N	1
109	20	lessonCount	\N	1
110	21	name	\N	test
111	21	email	\N	test@gmail.com
112	21	phone	\N	+230 2345
113	21	address	\N	fcg
114	21	countryId	\N	2
115	21	brief	\N	fy
116	21	active	\N	true
117	21	taxId_3	\N	2345
118	21	taxId_4	\N	234
119	22	statusId	1	2
120	23	title	\N	Salesforce Fundamentals (Copy)
121	23	description	\N	Introduction to the Salesforce platform
122	23	categoryId	\N	2
123	23	numberOfDays	\N	1.5
124	23	deliveryModeId	\N	1
125	23	levelId	\N	1
126	23	providerTypeId	\N	1
127	23	maxParticipants	\N	20
128	23	outline	\N	Introduction, Data model, Automation
129	23	outcomes	\N	Understand the Salesforce data model
130	23	statusId	\N	1
131	23	targetRoleIds	\N	3,4
132	23	competencies	\N	6:1
133	23	moduleCount	\N	1
134	23	lessonCount	\N	1
135	24	statusId	1	2
136	25	title	\N	ando (Copy)
137	25	description	\N	gdq
138	25	categoryId	\N	1
139	25	numberOfDays	\N	7.0
140	25	deliveryModeId	\N	1
141	25	levelId	\N	1
142	25	providerTypeId	\N	2
143	25	maxParticipants	\N	56
144	25	outline	\N	dau
145	25	outcomes	\N	fdsu
146	25	statusId	\N	1
147	25	targetRoleIds	\N	16
148	25	competencies	\N	5:1
149	25	moduleCount	\N	1
150	25	lessonCount	\N	1
151	26	statusId	1	2
152	27	title	\N	test final
153	27	description	\N	test final ok
154	27	categoryId	\N	2
155	27	numberOfDays	\N	2
156	27	deliveryModeId	\N	1
157	27	levelId	\N	2
158	27	providerTypeId	\N	2
159	27	maxParticipants	\N	32
160	27	outline	\N	test
161	27	outcomes	\N	test
162	27	statusId	\N	1
163	27	targetRoleIds	\N	14
164	27	competencies	\N	3:1
165	27	moduleCount	\N	1
166	27	lessonCount	\N	1
167	27	structure	\N	test module 1 (test module 1 30min)
168	28	description	test final ok	test final ok ok
169	28	numberOfDays	2.0	2
170	29	statusId	1	2
171	30	title	\N	test final (Copy)
172	30	description	\N	test final ok ok
173	30	categoryId	\N	2
174	30	numberOfDays	\N	2.0
175	30	deliveryModeId	\N	1
176	30	levelId	\N	2
177	30	providerTypeId	\N	2
178	30	maxParticipants	\N	32
179	30	outline	\N	test
180	30	outcomes	\N	test
181	30	statusId	\N	1
182	30	targetRoleIds	\N	14
183	30	competencies	\N	3:1
184	30	moduleCount	\N	1
185	30	lessonCount	\N	1
186	30	structure	\N	test module 1 (test module 1 30min)
187	31	trainerIds		3
188	32	trainerIds	3	
189	33	statusId	1	2
190	34	trainerIds		1
191	35	trainerIds	1	
192	36	trainerIds		1
193	37	trainerIds	1	
194	38	name	\N	star
195	38	email	\N	star@gmail.com
196	38	phone	\N	+230 2345
197	38	address	\N	dcf
198	38	countryId	\N	2
199	38	brief	\N	cf
200	38	taxId_3	\N	345
201	38	taxId_4	\N	3456
202	39	name	star	stare
203	40	firstName	\N	star
204	40	lastName	\N	star
205	40	email	\N	star@gmail.com
206	40	phone	\N	+230 344
207	40	countryId	\N	2
208	40	companyId	\N	6
209	40	specialty	\N	ia
210	41	firstName	star	stara
211	42	title	\N	test star
212	42	description	\N	test
213	42	categoryId	\N	1
214	42	numberOfDays	\N	6
215	42	deliveryModeId	\N	2
216	42	levelId	\N	1
217	42	providerTypeId	\N	2
218	42	maxParticipants	\N	56
219	42	outline	\N	test
220	42	outcomes	\N	test
221	42	targetRoleIds	\N	2
222	42	competencies	\N	
223	42	trainerIds	\N	
224	42	moduleCount	\N	2
225	42	lessonCount	\N	1
226	42	structure	\N	star1 (t [EXERCISE, 30min]) | star3 ()
227	43	title	test star	test stare
228	43	numberOfDays	6.0	6
229	44	title	\N	test stare (Copy)
230	44	description	\N	test
231	44	categoryId	\N	1
232	44	numberOfDays	\N	6.0
233	44	deliveryModeId	\N	2
234	44	levelId	\N	1
235	44	providerTypeId	\N	2
236	44	maxParticipants	\N	56
237	44	outline	\N	test
238	44	outcomes	\N	test
239	44	targetRoleIds	\N	2
240	44	competencies	\N	
241	44	trainerIds	\N	
242	44	moduleCount	\N	2
243	44	lessonCount	\N	1
244	44	structure	\N	star1 (t [EXERCISE, 30min]) | star3 ()
245	45	numberOfDays	6.0	6
246	46	numberOfDays	6.0	6
247	46	lessonCount	1	0
248	46	structure	star1 (t [EXERCISE, 30min]) | star3 ()	star1 () | star3 ()
249	47	name	\N	Non publiée
250	47	structure	\N	A (Salesforce Fundamentals)
251	48	name	\N	Straeeee
252	48	description	\N	atraee
253	48	structure	\N	strae 1 (test final, test final (Copy)) | straee 2 (ando (Copy))
254	49	numberOfDays	6.0	6
255	49	lessonCount	0	1
256	49	structure	star1 () | star3 ()	star1 (tret [THEORY, 30min]) | star3 ()
257	50	trainingId	\N	10
258	50	startDate	\N	2026-11-10
259	50	endDate	\N	2026-11-11
260	50	deliveryModeId	\N	1
261	50	maxParticipants	\N	15
262	50	countryId	\N	2
263	50	roomId	\N	1
264	50	trainerIds	\N	
265	51	trainingId	\N	10
266	51	startDate	\N	2026-10-06
267	51	endDate	\N	2026-10-08
268	51	deliveryModeId	\N	1
269	51	maxParticipants	\N	10
270	51	countryId	\N	1
271	51	roomId	\N	4
272	51	trainerIds	\N	
273	52	trainingId	\N	10
274	52	startDate	\N	2026-10-07
275	52	endDate	\N	2026-10-07
276	52	deliveryModeId	\N	2
277	52	maxParticipants	\N	56
278	52	meetingLink	\N	32
279	52	trainerIds	\N	2
280	53	trainingId	\N	3
281	53	startDate	\N	2026-11-10
282	53	endDate	\N	2026-11-10
283	53	deliveryModeId	\N	2
284	53	meetingLink	\N	https://teams.microsoft.com/l/meetup-join/abc
285	53	trainerIds	\N	
286	54	trainerIds		2
287	55	trainingId	\N	10
288	55	startDate	\N	2026-10-09
289	55	endDate	\N	2026-10-09
290	55	deliveryModeId	\N	2
291	55	maxParticipants	\N	56
292	55	meetingLink	\N	d
293	55	trainerIds	\N	
294	56	trainerIds		2
295	57	name	\N	ordis
296	57	email	\N	ordis@gmail.com
297	57	phone	\N	+261 543872
298	57	address	\N	analakely
299	57	countryId	\N	1
300	57	brief	\N	fournisseur d'ordis
301	57	taxId_1	\N	541365
302	57	taxId_2	\N	753671
303	58	title	\N	ordis
304	58	description	\N	utilisation d'ordinateur
305	58	categoryId	\N	1
306	58	numberOfDays	\N	5
307	58	deliveryModeId	\N	1
308	58	levelId	\N	1
309	58	providerTypeId	\N	2
310	58	maxParticipants	\N	50
311	58	outline	\N	intro\nexam
312	58	outcomes	\N	how to use
313	58	targetRoleIds	\N	1
314	58	competencies	\N	6:1
315	58	trainerIds	\N	
316	58	moduleCount	\N	1
317	58	lessonCount	\N	1
318	58	structure	\N	ordis base (les composants [THEORY, 30min, guide_utilisation_LMS.docx])
319	59	numberOfDays	5.0	5
320	60	firstName	Hery	Her
321	61	numberOfDays	5.0	5
322	61	lessonCount	1	0
323	61	structure	ordis base (les composants [THEORY, 30min, guide_utilisation_LMS.docx])	ordis base ()
324	62	trainerIds		2
325	63	trainerIds		1
326	64	trainerIds	1	
327	65	trainingId	\N	10
328	65	startDate	\N	2026-10-13
329	65	endDate	\N	2026-10-14
330	65	deliveryModeId	\N	2
331	65	maxParticipants	\N	56
332	65	meetingLink	\N	ujh
333	65	trainerIds	\N	
334	66	trainerIds		1
335	67	taxId_1	541365	541360
336	68	name	\N	im
337	68	description	\N	,k
338	68	structure	\N	Section 1 (test stare (Copy)) | Section 2 (Salesforce Fundamentals, ando (Copy))
339	69	numberOfQuestions	\N	5
340	69	durationMinutes	\N	8
341	69	questions	\N	1. Sample question 1 about this training? [Answer A* | Answer B | Answer C | Answer D]\n2. Sample question 2 about this training? [Answer A | Answer B* | Answer C | Answer D]\n3. Sample question 3 about this training? [Answer A | Answer B | Answer C* | Answer D]\n4. Sample question 4 about this training? [Answer A | Answer B | Answer C | Answer D*]\n5. Sample question 5 about this training? [Answer A* | Answer B | Answer C | Answer D]
342	70	numberOfQuestions	\N	5
343	70	durationMinutes	\N	8
344	70	questions	\N	1. Sample question 1 about this training? [Answer A* | Answer B | Answer C | Answer D]\n2. Sample question 2 about this training? [Answer A | Answer B* | Answer C | Answer D]\n3. Sample question 3 about this training? [Answer A | Answer B | Answer C* | Answer D]\n4. Sample question 4 about this training? [Answer A | Answer B | Answer C | Answer D*]\n5. Sample question 5 about this training? [Answer A* | Answer B | Answer C | Answer D]
345	71	numberOfQuestions	\N	5
346	71	durationMinutes	\N	8
347	71	questions	\N	1. Sample question 1 about this training? [Answer A* | Answer B | Answer C | Answer D]\n2. Sample question 2 about this training? [Answer A | Answer B* | Answer C | Answer D]\n3. Sample question 3 about this training? [Answer A | Answer B | Answer C* | Answer D]\n4. Sample question 4 about this training? [Answer A | Answer B | Answer C | Answer D*]\n5. Sample question 5 about this training? [Answer A* | Answer B | Answer C | Answer D]
348	72	numberOfQuestions	\N	5
349	72	durationMinutes	\N	8
350	72	questions	\N	1. Sample question 1 about this training? [Answer A* | Answer B | Answer C | Answer D]\n2. Sample question 2 about this training? [Answer A | Answer B* | Answer C | Answer D]\n3. Sample question 3 about this training? [Answer A | Answer B | Answer C* | Answer D]\n4. Sample question 4 about this training? [Answer A | Answer B | Answer C | Answer D*]\n5. Sample question 5 about this training? [Answer A* | Answer B | Answer C | Answer D]
351	73	questions	1. Sample question 1 about this training? [Answer A* | Answer B | Answer C | Answer D]\n2. Sample question 2 about this training? [Answer A | Answer B* | Answer C | Answer D]\n3. Sample question 3 about this training? [Answer A | Answer B | Answer C* | Answer D]\n4. Sample question 4 about this training? [Answer A | Answer B | Answer C | Answer D*]\n5. Sample question 5 about this training? [Answer A* | Answer B | Answer C | Answer D]	1. Sample question 1 about this training? [Answer A* | Answer B | Answer C | Answer D]\n2. Sample question 2 about this training? [Answer A | Answer B* | Answer C | Answer D]\n3. Sample question 3 about this training? [Answer A | Answer B | Answer C* | Answer D]\n4. Sample question 4 about this training? [Answer A | Answer B | Answer C | Answer D*]\n5. Sample question 5 about this training? [Answer A | Answer B | Answer C | Answer D*]
352	74	numberOfQuestions	\N	5
353	74	durationMinutes	\N	8
354	74	questions	\N	1. Sample question 1 about this training? [Answer A* | Answer B | Answer C | Answer D]\n2. Sample question 2 about this training? [Answer A | Answer B* | Answer C | Answer D]\n3. Sample question 3 about this training? [Answer A | Answer B | Answer C* | Answer D]\n4. Sample question 4 about this training? [Answer A | Answer B | Answer C | Answer D*]\n5. Sample question 5 about this training? [Answer A* | Answer B | Answer C | Answer D]
355	75	title	\N	histore geographie
356	75	description	\N	histoire geographie de base
357	75	categoryId	\N	3
358	75	numberOfDays	\N	1
359	75	deliveryModeId	\N	1
360	75	levelId	\N	1
361	75	providerTypeId	\N	2
362	75	maxParticipants	\N	20
363	75	outline	\N	plan \n
364	75	targetRoleIds	\N	1
365	75	competencies	\N	
366	75	trainerIds	\N	
367	75	moduleCount	\N	1
368	75	lessonCount	\N	1
369	75	structure	\N	base (base [THEORY, 180min, Extrait-de-cours-6eme-Histoire-Geographie.pdf])
370	76	numberOfQuestions	\N	6
371	76	durationMinutes	\N	9
372	76	questions	\N	1. What is the official title of the training course? [histore geographie* | mathematiques appliquees | sciences de la vie | histoire contemporaine]\n2. What is the stated description of the training? [geographie du monde | histoire geographie de base* | histoire moderne et ancienne | planification geographique]\n3. What type of lesson is 'base' designated as? [PRACTICE | WORKSHOP | THEORY* | ASSESSMENT]\n4. What is the planned duration for the lesson 'base'? [60 min | 90 min | 120 min | 180 min*]\n5. What is the outline provided for this training course? [sommaire | plan* | programme | agenda]\n6. What is the name of the module included in the training? [fondations | generalites | base* | introduction]
373	77	title	\N	PDF Import Test
374	77	description	\N	Training used to test the PDF import
375	77	categoryId	\N	2
376	77	numberOfDays	\N	0.5
377	77	deliveryModeId	\N	1
378	77	levelId	\N	1
379	77	providerTypeId	\N	1
380	77	targetRoleIds	\N	
381	77	competencies	\N	
382	77	trainerIds	\N	
383	77	moduleCount	\N	1
384	77	lessonCount	\N	1
385	77	structure	\N	Module 1 (Lesson 1 [THEORY, 30min, test.pdf])
386	78	title	\N	test
387	78	description	\N	cg
388	78	categoryId	\N	1
389	78	numberOfDays	\N	0.1
390	78	deliveryModeId	\N	1
391	78	levelId	\N	2
392	78	providerTypeId	\N	2
393	78	maxParticipants	\N	76
394	78	outline	\N	ygu
395	78	outcomes	\N	gv
396	78	targetRoleIds	\N	2
397	78	competencies	\N	
398	78	trainerIds	\N	
399	78	moduleCount	\N	1
400	78	lessonCount	\N	1
401	78	structure	\N	t (t [THEORY, 30min, Extrait-de-cours-6eme-Histoire-Geographie.pdf])
402	79	title	\N	robot
403	79	description	\N	robot
404	79	categoryId	\N	2
405	79	numberOfDays	\N	3
406	79	deliveryModeId	\N	1
407	79	levelId	\N	2
408	79	providerTypeId	\N	2
409	79	maxParticipants	\N	30
410	79	targetRoleIds	\N	1
411	79	competencies	\N	
412	79	trainerIds	\N	
413	79	moduleCount	\N	1
414	79	lessonCount	\N	1
415	79	structure	\N	robot 1 (lesson 1 [THEORY, 180min, robot.pdf])
416	80	numberOfQuestions	\N	6
417	80	durationMinutes	\N	9
418	80	questions	\N	1. How often does the Zorbix-7 cleaning robot need to be recharged? [Every 6 hours* | Every 12 hours | Every 14 hours | Every 24 hours]\n2. How often should the Zorbix-7's blue filter be changed? [Every 6 days | Every 14 days* | Every 21 days | Every 30 days]\n3. What color is the filter that must be replaced regularly on the Zorbix-7? [Orange | Green | Blue* | White]\n4. What should you do in the event of an orange alarm on the Zorbix-7? [Immediately recharge the robot for 6 hours | Replace the blue filter right away | Turn off the power switch completely | Press the Reset button for 3 seconds*]\n5. How long must the Reset button be held down in case of an orange alarm? [1 second | 3 seconds* | 6 seconds | 14 seconds]\n6. Under what condition or environment must the Zorbix-7 never be used? [On dusty floors | In dark rooms | On a wet surface* | On wooden surfaces]
419	81	firstName	\N	Kevin
420	81	lastName	\N	Lebon
421	81	email	\N	kevin.lebon@spoon-lms.com
422	81	phone	\N	+230 582345234567
423	81	countryId	\N	2
424	81	specialty	\N	QA Engineer
425	81	salesforceEmployeeId	\N	005WU00001Aa74kYAB
426	82	trainingId	\N	10
427	82	startDate	\N	2026-10-24
428	82	endDate	\N	2026-10-24
429	82	deliveryModeId	\N	2
430	82	maxParticipants	\N	56
431	82	meetingLink	\N	qw
432	82	trainerIds	\N	2
433	83	title	\N	Geographie
434	83	description	\N	geographie de base
435	83	categoryId	\N	1
436	83	numberOfDays	\N	2
437	83	deliveryModeId	\N	1
438	83	levelId	\N	1
439	83	providerTypeId	\N	1
440	83	maxParticipants	\N	33
441	83	targetRoleIds	\N	1
442	83	competencies	\N	
443	83	trainerIds	\N	
444	83	moduleCount	\N	1
445	83	lessonCount	\N	1
446	83	structure	\N	Base (lesson 1 [PRACTICE, 30min, Extrait-de-cours-6eme-Histoire-Geographie.pdf])
447	84	numberOfQuestions	\N	5
448	84	durationMinutes	\N	8
449	84	questions	\N	1. What tool, made from a carved reed, was used by Mesopotamian scribes to press cuneiform signs into soft clay tablets? [An araire | A calame* | A naos | A biface]\n2. Which artifact discovered in 1799 allowed Jean-François Champollion to decipher Egyptian hieroglyphs in 1822? [The Papyrus of Ani | The Stele of Hammurabi | The Rosetta Stone* | The Narmer Palette]\n3. In ancient Egypt, what was symbolized by the pharaoh wearing the 'pschent' crown? [Rule over both Upper Egypt (white crown) and Lower Egypt (red crown)* | The union between the pharaoh and the sun god Aton | The supreme military command over infantry and chariots | The succession of power from the deceased pharaoh to his eldest son]\n4. In the ancient Egyptian judgment before Osiris, what was the heart of the deceased weighed against on the balance? [An ankh cross held by the god Anubis | A gold amulet engraved with protective spells | A sacred scarab dedicated to Ra | The ostrich feather of the goddess Maat*]\n5. What type of Egyptian tomb, carved directly into the cliffs of the Nile valley (such as in the Valley of the Kings), replaced the pyramid during the New Kingdom? [A dolmen | A hypogeum* | A mastaba | A ziggurat]
450	85	questions	1. What tool, made from a carved reed, was used by Mesopotamian scribes to press cuneiform signs into soft clay tablets? [An araire | A calame* | A naos | A biface]\n2. Which artifact discovered in 1799 allowed Jean-François Champollion to decipher Egyptian hieroglyphs in 1822? [The Papyrus of Ani | The Stele of Hammurabi | The Rosetta Stone* | The Narmer Palette]\n3. In ancient Egypt, what was symbolized by the pharaoh wearing the 'pschent' crown? [Rule over both Upper Egypt (white crown) and Lower Egypt (red crown)* | The union between the pharaoh and the sun god Aton | The supreme military command over infantry and chariots | The succession of power from the deceased pharaoh to his eldest son]\n4. In the ancient Egyptian judgment before Osiris, what was the heart of the deceased weighed against on the balance? [An ankh cross held by the god Anubis | A gold amulet engraved with protective spells | A sacred scarab dedicated to Ra | The ostrich feather of the goddess Maat*]\n5. What type of Egyptian tomb, carved directly into the cliffs of the Nile valley (such as in the Valley of the Kings), replaced the pyramid during the New Kingdom? [A dolmen | A hypogeum* | A mastaba | A ziggurat]	1. What tool, made from a carved reed, was used by Mesopotamian scribes to press cuneiform signs into soft clay tablets? [An araire | A calame* | A naos | A biface]\n2. Which artifact discovered in 1799 allowed Jean-François Champollion to decipher Egyptian hieroglyphs in 1822? [The Papyrus of Ani | The Stele of Hammurabi | The Rosetta Stone* | The Narmer Palette]\n3. In ancient Egypt, what was symbolized by the pharaoh wearing the 'pschent' crown? [Rule over both Upper Egypt (white crown) and Lower Egypt (red crown)* | The union between the pharaoh and the sun god Aton | The supreme military command over infantry and chariots | The succession of power from the deceased pharaoh to his eldest son]\n4. In the ancient Egyptian judgment before Osiris, what was the heart of the deceased weighed against on the balance? [An ankh cross held by the god Anubis | A gold amulet engraved with protective spells | A sacred scarab dedicated to Ra | The ostrich feather of the goddess Maat*]\n5. What type of Egyptian tomb, carved directly into the cliffs of the Nile valley (such as in the Valley of the Kings), replaced the pyramid during the New Kingdom? [A dolmen | A hypogeum | A mastaba* | A ziggurat]
451	86	firstName	\N	jean
452	86	lastName	\N	claude
453	86	email	\N	jean.claude@spoon-lms.com
454	86	phone	\N	+261 341234567
455	86	countryId	\N	1
456	86	specialty	\N	senior salesforce developper
457	86	salesforceEmployeeId	\N	005WU00001AjYNRYA3
458	87	name	ordis	ordiso
459	88	title	\N	Geographie (Copy)
460	88	description	\N	geographie de base
461	88	categoryId	\N	1
462	88	numberOfDays	\N	2.0
463	88	deliveryModeId	\N	1
464	88	levelId	\N	1
465	88	providerTypeId	\N	1
466	88	maxParticipants	\N	33
467	88	targetRoleIds	\N	1
468	88	competencies	\N	
469	88	trainerIds	\N	
470	88	moduleCount	\N	1
471	88	lessonCount	\N	1
472	88	structure	\N	Base (lesson 1 [PRACTICE, 30min, Extrait-de-cours-6eme-Histoire-Geographie.pdf])
473	89	title	\N	Geographie (Copy) (Copy)
474	89	description	\N	geographie de base
475	89	categoryId	\N	1
476	89	numberOfDays	\N	2.0
477	89	deliveryModeId	\N	1
478	89	levelId	\N	1
479	89	providerTypeId	\N	1
480	89	maxParticipants	\N	33
481	89	targetRoleIds	\N	1
482	89	competencies	\N	
483	89	trainerIds	\N	
484	89	moduleCount	\N	1
485	89	lessonCount	\N	1
486	89	structure	\N	Base (lesson 1 [PRACTICE, 30min, Extrait-de-cours-6eme-Histoire-Geographie.pdf])
\.


--
-- Data for Name: admin_action_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.admin_action_history (id, admin_id, action_type_id, entity_name, entity_id, action_date) FROM stdin;
1	\N	1	COMPANY	3	2026-09-27 09:38:49.121195+03
2	\N	2	COMPANY	3	2026-09-27 09:51:58.879876+03
3	\N	2	COMPANY	3	2026-09-27 09:52:36.999909+03
4	\N	2	COMPANY	3	2026-09-27 09:58:10.686063+03
5	\N	2	COMPANY	3	2026-09-27 09:58:58.1232+03
6	\N	1	COMPANY	4	2026-09-27 10:45:49.865369+03
7	\N	2	COMPANY	3	2026-09-27 10:46:12.172077+03
8	\N	2	COMPANY	3	2026-09-27 10:46:15.743767+03
9	\N	2	COMPANY	4	2026-09-27 10:51:23.754541+03
10	\N	2	COMPANY	3	2026-09-27 11:48:42.876901+03
11	\N	2	COMPANY	3	2026-09-27 11:49:13.95721+03
12	\N	2	COMPANY	3	2026-09-28 22:09:51.341013+03
13	\N	1	TRAINER	3	2026-09-28 22:09:57.744544+03
14	\N	2	TRAINER	3	2026-09-28 22:10:29.699359+03
15	\N	1	TRAINER	4	2026-09-28 22:25:19.639291+03
16	\N	2	TRAINER	2	2026-09-28 22:58:05.823561+03
17	\N	1	TRAINING	1	2026-09-29 14:04:59.239116+03
18	\N	1	TRAINING	2	2026-09-29 14:35:49.305669+03
19	\N	1	TRAINING	3	2026-09-29 14:49:43.483193+03
20	\N	1	TRAINING	4	2026-09-29 14:52:08.321441+03
21	\N	1	COMPANY	5	2026-10-01 11:53:34.596216+03
22	\N	2	TRAINING	1	2026-10-01 16:01:24.638982+03
23	\N	1	TRAINING	5	2026-10-01 16:01:42.386606+03
24	\N	2	TRAINING	3	2026-10-01 16:05:13.567213+03
25	\N	1	TRAINING	6	2026-10-01 16:05:46.75315+03
26	\N	2	TRAINING	6	2026-10-01 16:05:50.074994+03
27	\N	1	TRAINING	7	2026-10-01 16:28:44.805351+03
28	\N	2	TRAINING	7	2026-10-01 16:41:44.641816+03
29	\N	2	TRAINING	7	2026-10-01 16:41:58.781969+03
30	\N	1	TRAINING	8	2026-10-01 16:42:05.116634+03
31	\N	2	TRAINING	1	2026-10-02 08:32:33.244972+03
32	\N	2	TRAINING	1	2026-10-02 08:32:48.351037+03
33	\N	2	TRAINING	8	2026-10-02 08:41:44.367023+03
34	\N	2	TRAINING	8	2026-10-02 08:41:49.279619+03
35	\N	2	TRAINING	8	2026-10-02 08:41:58.345317+03
36	\N	2	TRAINING	8	2026-10-02 08:45:08.609674+03
37	\N	2	TRAINING	8	2026-10-02 08:45:23.158463+03
38	\N	1	COMPANY	6	2026-10-06 11:50:48.54706+03
39	\N	2	COMPANY	6	2026-10-06 11:51:15.812765+03
40	\N	1	TRAINER	5	2026-10-06 11:53:22.030822+03
41	\N	2	TRAINER	5	2026-10-06 11:53:59.132916+03
42	\N	1	TRAINING	9	2026-10-06 12:04:14.461273+03
43	\N	2	TRAINING	9	2026-10-06 12:04:45.263182+03
44	\N	1	TRAINING	10	2026-10-06 12:04:53.996166+03
45	\N	2	TRAINING	9	2026-10-06 12:06:59.29433+03
46	\N	2	TRAINING	10	2026-10-06 12:07:19.277325+03
47	\N	1	LEARNING_PATH	1	2026-10-07 08:14:19.678255+03
48	\N	1	LEARNING_PATH	2	2026-10-07 08:20:05.854282+03
49	\N	2	TRAINING	10	2026-10-07 10:07:45.969793+03
50	\N	1	TRAINING_SESSION	1	2026-10-07 10:07:58.611345+03
51	\N	1	TRAINING_SESSION	2	2026-10-07 10:15:19.64285+03
52	\N	1	TRAINING_SESSION	3	2026-10-07 10:34:58.858461+03
53	\N	1	TRAINING_SESSION	4	2026-10-07 14:35:01.62868+03
54	\N	2	TRAINING_SESSION	4	2026-10-07 14:48:01.732379+03
55	\N	1	TRAINING_SESSION	5	2026-10-08 08:39:04.233211+03
56	\N	2	TRAINING_SESSION	5	2026-10-08 08:39:32.492624+03
57	\N	1	COMPANY	7	2026-10-13 15:19:50.524847+03
58	\N	1	TRAINING	11	2026-10-13 15:23:35.529668+03
59	\N	2	TRAINING	11	2026-10-13 15:24:39.298631+03
60	\N	2	TRAINER	2	2026-10-13 15:45:22.011849+03
61	\N	2	TRAINING	11	2026-10-13 15:50:28.222783+03
62	\N	2	TRAINING	8	2026-10-13 15:54:14.599408+03
63	\N	2	TRAINING	10	2026-10-13 15:57:11.651011+03
64	\N	2	TRAINING	10	2026-10-13 15:57:13.26872+03
65	\N	1	TRAINING_SESSION	6	2026-10-13 16:00:43.699264+03
66	\N	2	TRAINING_SESSION	6	2026-10-13 16:01:18.240526+03
67	\N	2	COMPANY	7	2026-10-13 16:10:09.693966+03
68	\N	1	LEARNING_PATH	3	2026-10-13 16:50:05.026822+03
69	\N	1	QUIZ	1	2026-10-14 11:23:08.774932+03
70	\N	1	QUIZ	2	2026-10-14 11:43:25.360385+03
71	\N	1	QUIZ	3	2026-10-14 11:48:34.797053+03
72	\N	1	QUIZ	4	2026-10-14 11:59:37.115583+03
73	\N	2	QUIZ	4	2026-10-14 11:59:46.559128+03
74	\N	1	QUIZ	5	2026-10-14 12:05:55.310528+03
75	\N	1	TRAINING	12	2026-10-14 16:04:21.467383+03
76	\N	1	QUIZ	6	2026-10-15 13:25:14.796223+03
77	\N	1	TRAINING	13	2026-10-16 08:33:45.4064+03
78	\N	1	TRAINING	14	2026-10-16 08:50:54.636455+03
79	\N	1	TRAINING	15	2026-10-16 15:44:58.463521+03
80	\N	1	QUIZ	7	2026-10-16 15:45:26.627357+03
81	1	1	TRAINER	6	2026-10-21 16:44:28.930974+03
82	1	1	TRAINING_SESSION	7	2026-10-23 14:58:56.594045+03
83	1	1	TRAINING	16	2026-10-27 14:10:35.391772+03
84	1	1	QUIZ	8	2026-10-29 10:05:53.09122+03
85	1	2	QUIZ	8	2026-10-29 10:06:44.122406+03
86	1	1	TRAINER	7	2026-10-29 10:07:19.559865+03
87	1	2	COMPANY	7	2026-11-03 14:48:35.279514+03
88	1	1	TRAINING	17	2026-11-03 14:57:48.66221+03
89	1	1	TRAINING	18	2026-11-04 09:32:21.27376+03
\.


--
-- Data for Name: answer; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.answer (id, question_id, text, is_correct, "position") FROM stdin;
1	1	Answer A	t	1
2	1	Answer B	f	2
3	1	Answer C	f	3
4	1	Answer D	f	4
5	2	Answer A	f	1
6	2	Answer B	t	2
7	2	Answer C	f	3
8	2	Answer D	f	4
9	3	Answer A	f	1
10	3	Answer B	f	2
11	3	Answer C	t	3
12	3	Answer D	f	4
13	4	Answer A	f	1
14	4	Answer B	f	2
15	4	Answer C	f	3
16	4	Answer D	t	4
17	5	Answer A	t	1
18	5	Answer B	f	2
19	5	Answer C	f	3
20	5	Answer D	f	4
21	6	Answer A	t	1
22	6	Answer B	f	2
23	6	Answer C	f	3
24	6	Answer D	f	4
25	7	Answer A	f	1
26	7	Answer B	t	2
27	7	Answer C	f	3
28	7	Answer D	f	4
29	8	Answer A	f	1
30	8	Answer B	f	2
31	8	Answer C	t	3
32	8	Answer D	f	4
33	9	Answer A	f	1
34	9	Answer B	f	2
35	9	Answer C	f	3
36	9	Answer D	t	4
37	10	Answer A	t	1
38	10	Answer B	f	2
39	10	Answer C	f	3
40	10	Answer D	f	4
41	11	Answer A	t	1
42	11	Answer B	f	2
43	11	Answer C	f	3
44	11	Answer D	f	4
45	12	Answer A	f	1
46	12	Answer B	t	2
47	12	Answer C	f	3
48	12	Answer D	f	4
49	13	Answer A	f	1
50	13	Answer B	f	2
51	13	Answer C	t	3
52	13	Answer D	f	4
53	14	Answer A	f	1
54	14	Answer B	f	2
55	14	Answer C	f	3
56	14	Answer D	t	4
57	15	Answer A	t	1
58	15	Answer B	f	2
59	15	Answer C	f	3
60	15	Answer D	f	4
81	21	Answer A	t	1
82	21	Answer B	f	2
83	21	Answer C	f	3
84	21	Answer D	f	4
85	22	Answer A	f	1
86	22	Answer B	t	2
87	22	Answer C	f	3
88	22	Answer D	f	4
89	23	Answer A	f	1
90	23	Answer B	f	2
91	23	Answer C	t	3
92	23	Answer D	f	4
93	24	Answer A	f	1
94	24	Answer B	f	2
95	24	Answer C	f	3
96	24	Answer D	t	4
97	25	Answer A	f	1
98	25	Answer B	f	2
99	25	Answer C	f	3
100	25	Answer D	t	4
101	26	Answer A	t	1
102	26	Answer B	f	2
103	26	Answer C	f	3
104	26	Answer D	f	4
105	27	Answer A	f	1
106	27	Answer B	t	2
107	27	Answer C	f	3
108	27	Answer D	f	4
109	28	Answer A	f	1
110	28	Answer B	f	2
111	28	Answer C	t	3
112	28	Answer D	f	4
113	29	Answer A	f	1
114	29	Answer B	f	2
115	29	Answer C	f	3
116	29	Answer D	t	4
117	30	Answer A	t	1
118	30	Answer B	f	2
119	30	Answer C	f	3
120	30	Answer D	f	4
121	31	histore geographie	t	1
122	31	mathematiques appliquees	f	2
123	31	sciences de la vie	f	3
124	31	histoire contemporaine	f	4
125	32	geographie du monde	f	1
126	32	histoire geographie de base	t	2
127	32	histoire moderne et ancienne	f	3
128	32	planification geographique	f	4
129	33	PRACTICE	f	1
130	33	WORKSHOP	f	2
131	33	THEORY	t	3
132	33	ASSESSMENT	f	4
133	34	60 min	f	1
134	34	90 min	f	2
135	34	120 min	f	3
136	34	180 min	t	4
137	35	sommaire	f	1
138	35	plan	t	2
139	35	programme	f	3
140	35	agenda	f	4
141	36	fondations	f	1
142	36	generalites	f	2
143	36	base	t	3
144	36	introduction	f	4
145	37	Every 6 hours	t	1
146	37	Every 12 hours	f	2
147	37	Every 14 hours	f	3
148	37	Every 24 hours	f	4
149	38	Every 6 days	f	1
150	38	Every 14 days	t	2
151	38	Every 21 days	f	3
152	38	Every 30 days	f	4
153	39	Orange	f	1
154	39	Green	f	2
155	39	Blue	t	3
156	39	White	f	4
157	40	Immediately recharge the robot for 6 hours	f	1
158	40	Replace the blue filter right away	f	2
159	40	Turn off the power switch completely	f	3
160	40	Press the Reset button for 3 seconds	t	4
161	41	1 second	f	1
162	41	3 seconds	t	2
163	41	6 seconds	f	3
164	41	14 seconds	f	4
165	42	On dusty floors	f	1
166	42	In dark rooms	f	2
167	42	On a wet surface	t	3
168	42	On wooden surfaces	f	4
189	48	An araire	f	1
190	48	A calame	t	2
191	48	A naos	f	3
192	48	A biface	f	4
193	49	The Papyrus of Ani	f	1
194	49	The Stele of Hammurabi	f	2
195	49	The Rosetta Stone	t	3
196	49	The Narmer Palette	f	4
197	50	Rule over both Upper Egypt (white crown) and Lower Egypt (red crown)	t	1
198	50	The union between the pharaoh and the sun god Aton	f	2
199	50	The supreme military command over infantry and chariots	f	3
200	50	The succession of power from the deceased pharaoh to his eldest son	f	4
201	51	An ankh cross held by the god Anubis	f	1
202	51	A gold amulet engraved with protective spells	f	2
203	51	A sacred scarab dedicated to Ra	f	3
204	51	The ostrich feather of the goddess Maat	t	4
205	52	A dolmen	f	1
206	52	A hypogeum	f	2
207	52	A mastaba	t	3
208	52	A ziggurat	f	4
\.


--
-- Data for Name: attachment_type; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.attachment_type (id, code, label) FROM stdin;
1	FILE	File
2	LINK	Link
\.


--
-- Data for Name: company; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.company (id, name, email, phone, address, country_id, brief, created_at, updated_at) FROM stdin;
4	tes	test@gmail.com	+230 53146	jdklaj	2	dha	2026-09-27 10:45:49.698066+03	2026-09-27 10:51:23.754541+03
3	Tech Madagascar SARL	direction@techmada.mg	+261 34 11 111 11	Antananarivo	1	Partenaire de formation technique	2026-09-27 09:38:48.989609+03	2026-09-28 22:09:51.438169+03
5	test	test@gmail.com	+230 2345	fcg	2	fy	2026-10-01 11:53:34.520469+03	2026-10-01 11:53:34.520469+03
6	stare	star@gmail.com	+230 2345	dcf	2	cf	2026-10-06 11:50:48.497169+03	2026-10-06 11:51:15.796649+03
7	ordiso	ordis@gmail.com	+261 543872	analakely	1	fournisseur d'ordis	2026-10-13 15:19:50.472614+03	2026-11-03 14:48:35.199818+03
\.


--
-- Data for Name: company_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.company_status_history (id, company_id, activation_status_id, admin_id, changed_at, comment) FROM stdin;
1	4	1	\N	2026-09-27 10:45:49.698066+03	\N
2	3	1	\N	2026-09-27 09:38:48.989609+03	\N
3	5	1	\N	2026-10-01 11:53:34.520469+03	\N
4	3	2	\N	2026-10-06 11:17:47.106631+03	\N
5	3	1	\N	2026-10-06 11:17:54.482684+03	\N
6	3	2	\N	2026-10-06 11:18:40.503745+03	\N
7	3	1	\N	2026-10-06 11:18:45.717511+03	\N
8	6	1	\N	2026-10-06 11:50:48.579799+03	\N
9	6	2	\N	2026-10-06 11:51:22.77203+03	\N
10	6	1	\N	2026-10-06 11:51:30.589022+03	\N
11	6	2	\N	2026-10-06 11:54:50.379888+03	\N
12	7	1	\N	2026-10-13 15:19:50.569287+03	\N
\.


--
-- Data for Name: company_tax_id; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.company_tax_id (id, company_id, tax_id_type_id, value) FROM stdin;
4	4	3	23
5	4	4	324
12	3	1	3009999999
13	5	3	2345
14	5	4	234
17	6	3	345
18	6	4	3456
23	7	1	541360
24	7	2	753671
\.


--
-- Data for Name: competency; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.competency (id, name) FROM stdin;
1	Business Acumen
2	Leadership
3	AI Driven
4	AI Solution Architect
5	Project Management
6	Technical Expertise
\.


--
-- Data for Name: competency_level; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.competency_level (id, code, label) FROM stdin;
1	BASIC	Basic
2	INTERMEDIATE	Intermediate
3	ADVANCED	Advanced
4	EXPERT	Expert
\.


--
-- Data for Name: country; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.country (id, name, abbreviation, phone_code, created_at, updated_at) FROM stdin;
1	Madagascar	MG	+261	2026-09-25 23:24:21.425408+03	2026-09-25 23:24:21.425408+03
2	Mauritius	MU	+230	2026-09-25 23:24:21.425408+03	2026-09-25 23:24:21.425408+03
3	France	FR	+33	2026-09-25 23:24:21.425408+03	2026-09-25 23:24:21.425408+03
4	Kenya	KE	+254	2026-09-25 23:24:21.425408+03	2026-09-25 23:24:21.425408+03
\.


--
-- Data for Name: delivery_mode; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.delivery_mode (id, code, label) FROM stdin;
1	FACE_TO_FACE	Face-to-Face
2	VIRTUAL	Virtual
3	HYBRID	Hybrid
4	ELEARNING	E-Learning
\.


--
-- Data for Name: flyway_schema_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) FROM stdin;
1	1	init schema	SQL	V1__init_schema.sql	-833217288	postgres	2026-09-25 23:24:21.262052	125	t
2	2	seed reference data	SQL	V2__seed_reference_data.sql	2128678160	postgres	2026-09-25 23:24:21.418183	25	t
3	\N	v admin action history	SQL	R__v_admin_action_history.sql	-309728185	postgres	2026-09-26 14:58:11.216949	137	t
4	\N	v reference data	SQL	R__v_reference_data.sql	0	postgres	2026-09-26 15:15:06.636049	3	t
5	\N	v reference data	SQL	R__v_reference_data.sql	-823658235	postgres	2026-09-26 15:15:17.538066	109	t
6	\N	v company list	SQL	R__v_company_list.sql	0	postgres	2026-09-27 08:56:51.995475	5	t
7	\N	v company list	SQL	R__v_company_list.sql	-872048312	postgres	2026-09-27 08:57:02.509977	152	t
8	\N	v company list	SQL	R__v_company_list.sql	-57981418	postgres	2026-09-27 10:18:01.999593	60	t
9	\N	v trainer list	SQL	R__v_trainer_list.sql	-106992054	postgres	2026-09-28 21:39:24.65083	114	t
10	3	seed competences	SQL	V3__seed_competences.sql	-253782511	postgres	2026-09-29 13:48:49.699039	17	t
11	\N	v training list	SQL	R__v_training_list.sql	0	postgres	2026-10-01 15:55:47.704264	3	t
12	\N	v training list	SQL	R__v_training_list.sql	1664666543	postgres	2026-10-01 15:55:57.005168	56	t
13	4	status history	SQL	V4__status_history.sql	605256053	postgres	2026-10-06 11:10:46.037274	152	t
14	\N	v company list	SQL	R__v_company_list.sql	-1297215224	postgres	2026-10-06 11:10:46.220499	19	t
15	\N	v reference data	SQL	R__v_reference_data.sql	-197553242	postgres	2026-10-06 11:10:46.245429	3	t
16	\N	v trainer list	SQL	R__v_trainer_list.sql	798428897	postgres	2026-10-06 11:10:46.254555	2	t
17	\N	v training list	SQL	R__v_training_list.sql	844869115	postgres	2026-10-06 11:10:46.260905	3	t
18	\N	v learning path list	SQL	R__v_learning_path_list.sql	0	postgres	2026-10-07 08:53:36.605718	4	t
19	\N	v learning path list	SQL	R__v_learning_path_list.sql	1246162224	postgres	2026-10-07 08:53:45.153463	61	t
20	\N	v learning path list	SQL	R__v_learning_path_list.sql	1229865107	postgres	2026-10-07 09:11:21.051467	36	t
21	5	session details	SQL	V5__session_details.sql	181432466	postgres	2026-10-07 10:05:10.95648	74	t
22	6	seed rooms	SQL	V6__seed_rooms.sql	-1697811006	postgres	2026-10-07 10:05:11.049577	5	t
23	\N	v session list	SQL	R__v_session_list.sql	0	postgres	2026-10-07 10:26:49.19521	0	t
24	\N	v session list	SQL	R__v_session_list.sql	-2100745546	postgres	2026-10-07 10:26:58.636651	33	t
25	\N	v session list	SQL	R__v_session_list.sql	-2091579430	postgres	2026-10-07 14:29:25.686381	64	t
26	\N	v dashboard kpi	SQL	R__v_dashboard_kpi.sql	728819948	postgres	2026-10-08 08:33:55.143403	64	t
27	\N	v dashboard trainer workload	SQL	R__v_dashboard_trainer_workload.sql	-481057708	postgres	2026-10-08 08:33:55.225435	2	t
28	\N	v dashboard training by category	SQL	R__v_dashboard_training_by_category.sql	-1352818600	postgres	2026-10-08 08:33:55.233828	2	t
29	7	admin salesforce login	SQL	V7__admin_salesforce_login.sql	-679920287	postgres	2026-10-21 11:25:59.668531	57	t
30	8	trainer salesforce employee unique	SQL	V8__trainer_salesforce_employee_unique.sql	429829856	postgres	2026-10-21 16:25:11.754943	69	t
\.


--
-- Data for Name: learning_path; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.learning_path (id, name, description, created_at, updated_at) FROM stdin;
1	Non publiée	\N	2026-10-07 08:14:19.64474+03	2026-10-07 08:14:19.64474+03
2	Straeeee	atraee	2026-10-07 08:20:05.846296+03	2026-10-07 08:20:05.846296+03
3	im	,k	2026-10-13 16:50:04.988377+03	2026-10-13 16:50:04.988377+03
\.


--
-- Data for Name: learning_path_section; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.learning_path_section (id, learning_path_id, title, "position", created_at, updated_at) FROM stdin;
1	1	A	1	2026-10-07 08:14:19.661256+03	2026-10-07 08:14:19.661256+03
4	2	strae 1	1	2026-10-13 16:05:11.484026+03	2026-10-13 16:05:11.484026+03
5	2	straee 2	2	2026-10-13 16:05:11.484026+03	2026-10-13 16:05:11.484026+03
6	3	Section 1	1	2026-10-13 16:50:05.008733+03	2026-10-13 16:50:05.008733+03
7	3	Section 2	2	2026-10-13 16:50:05.008733+03	2026-10-13 16:50:05.008733+03
\.


--
-- Data for Name: learning_path_section_training; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.learning_path_section_training (learning_path_section_id, training_id, "position") FROM stdin;
1	3	1
4	7	1
4	8	2
5	6	1
6	10	1
7	3	1
7	6	2
\.


--
-- Data for Name: learning_path_status; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.learning_path_status (id, code, label) FROM stdin;
1	DRAFT	Draft
2	PUBLISHED	Published
3	ARCHIVED	Archived
\.


--
-- Data for Name: learning_path_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.learning_path_status_history (id, learning_path_id, learning_path_status_id, admin_id, changed_at, comment) FROM stdin;
1	1	1	\N	2026-10-07 08:14:19.671254+03	\N
2	2	1	\N	2026-10-07 08:20:05.850303+03	\N
3	1	2	\N	2026-10-07 09:14:41.915016+03	\N
4	1	3	\N	2026-10-07 09:14:44.327346+03	\N
5	1	2	\N	2026-10-07 09:14:50.850688+03	\N
6	2	3	\N	2026-10-07 09:18:07.620016+03	\N
7	2	2	\N	2026-10-07 09:18:13.896632+03	\N
8	3	1	\N	2026-10-13 16:50:05.021227+03	\N
\.


--
-- Data for Name: lesson; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.lesson (id, module_id, title, "position", lesson_type_id, duration_minutes, created_at, updated_at) FROM stdin;
1	1	Overview	1	1	30	2026-09-29 14:04:59.225597+03	2026-09-29 14:04:59.225597+03
2	2	test lesson	1	1	30	2026-09-29 14:35:49.296351+03	2026-09-29 14:35:49.296351+03
3	3	Overview	1	1	30	2026-09-29 14:49:43.469948+03	2026-09-29 14:49:43.469948+03
4	4	ando	1	2	30	2026-09-29 14:52:08.318336+03	2026-09-29 14:52:08.318336+03
5	5	Overview	1	1	30	2026-10-01 16:01:42.380608+03	2026-10-01 16:01:42.380608+03
6	6	ando	1	2	30	2026-10-01 16:05:46.75015+03	2026-10-01 16:05:46.75015+03
8	8	test module 1	1	2	30	2026-10-01 16:41:44.632788+03	2026-10-01 16:41:44.632788+03
9	9	test module 1	1	2	30	2026-10-01 16:42:05.11213+03	2026-10-01 16:42:05.11313+03
13	16	t	1	4	30	2026-10-06 12:06:59.29433+03	2026-10-06 12:06:59.29433+03
14	20	tret	1	1	30	2026-10-07 10:07:45.96176+03	2026-10-07 10:07:45.96176+03
17	25	base	1	1	180	2026-10-14 16:04:21.451179+03	2026-10-14 16:04:21.451179+03
18	26	Lesson 1	1	1	30	2026-10-16 08:33:45.364313+03	2026-10-16 08:33:45.364313+03
19	27	t	1	1	30	2026-10-16 08:50:54.629455+03	2026-10-16 08:50:54.629455+03
20	28	lesson 1	1	1	180	2026-10-16 15:44:58.435639+03	2026-10-16 15:44:58.435639+03
21	29	lesson 1	1	2	30	2026-10-27 14:10:35.355761+03	2026-10-27 14:10:35.355761+03
22	30	lesson 1	1	2	30	2026-11-03 14:57:48.63716+03	2026-11-03 14:57:48.63716+03
23	31	lesson 1	1	2	30	2026-11-04 09:32:21.252416+03	2026-11-04 09:32:21.252416+03
\.


--
-- Data for Name: lesson_attachment; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.lesson_attachment (id, lesson_id, attachment_type_id, file_url, file_extension, external_link, name, "position", created_at) FROM stdin;
1	1	1	\N	PPTX	\N	Intro.pptx	1	2026-09-29 14:04:59.228597+03
2	1	2	\N	\N	https://trailhead.salesforce.com	https://trailhead.salesforce.com	2	2026-09-29 14:04:59.233108+03
3	2	1	\N	DOCX	\N	SFDC-568 — Land contract amounts.docx	1	2026-09-29 14:35:49.299348+03
4	3	1	\N	PPTX	\N	Intro.pptx	1	2026-09-29 14:49:43.472948+03
5	3	2	\N	\N	https://trailhead.salesforce.com	https://trailhead.salesforce.com	2	2026-09-29 14:49:43.475948+03
6	4	1	\N	XLSX	\N	US_QC_OOC - Land Managent Deployment_Spoon.xlsx	1	2026-09-29 14:52:08.319434+03
7	5	1	\N	PPTX	\N	Intro.pptx	1	2026-10-01 16:01:42.38161+03
8	5	2	\N	\N	https://trailhead.salesforce.com	https://trailhead.salesforce.com	2	2026-10-01 16:01:42.383609+03
9	6	1	\N	XLSX	\N	US_QC_OOC - Land Managent Deployment_Spoon.xlsx	1	2026-10-01 16:05:46.751152+03
12	8	1	\N	PDF	\N	Mémoire Andy.pdf	1	2026-10-01 16:41:44.633788+03
13	8	2	\N	\N	https://www.stage.itu-labs.com/C_Etudiant/detailFiche/3128	https://www.stage.itu-labs.com/C_Etudiant/detailFiche/3128	2	2026-10-01 16:41:44.634784+03
14	9	1	\N	PDF	\N	Mémoire Andy.pdf	1	2026-10-01 16:42:05.11313+03
15	9	2	\N	\N	https://www.stage.itu-labs.com/C_Etudiant/detailFiche/3128	https://www.stage.itu-labs.com/C_Etudiant/detailFiche/3128	2	2026-10-01 16:42:05.11413+03
18	17	1	\N	PDF	\N	Extrait-de-cours-6eme-Histoire-Geographie.pdf	1	2026-10-14 16:04:21.453344+03
19	18	1	/files/f8d38156-23e7-487d-b89b-6d94db0352e2.pdf	PDF	\N	test.pdf	1	2026-10-16 08:33:45.380529+03
20	19	1	/files/bde30ac4-898c-4082-96d0-a3d6972a1b9d.pdf	PDF	\N	Extrait-de-cours-6eme-Histoire-Geographie.pdf	1	2026-10-16 08:50:54.630455+03
21	20	1	/files/7c038c0a-311c-4268-886a-14989bce7c9d.pdf	PDF	\N	robot.pdf	1	2026-10-16 15:44:58.440649+03
22	21	1	/files/dc3eb26b-941f-4767-8265-750bfd346f24.pdf	PDF	\N	Extrait-de-cours-6eme-Histoire-Geographie.pdf	1	2026-10-27 14:10:35.362312+03
23	22	1	/files/dc3eb26b-941f-4767-8265-750bfd346f24.pdf	PDF	\N	Extrait-de-cours-6eme-Histoire-Geographie.pdf	1	2026-11-03 14:57:48.639159+03
24	23	1	/files/dc3eb26b-941f-4767-8265-750bfd346f24.pdf	PDF	\N	Extrait-de-cours-6eme-Histoire-Geographie.pdf	1	2026-11-04 09:32:21.252416+03
\.


--
-- Data for Name: lesson_type; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.lesson_type (id, code, label) FROM stdin;
1	THEORY	Theory
2	PRACTICE	Practice
3	CASE_STUDY	Case Study
4	EXERCISE	Exercise
5	VIDEO	Video
\.


--
-- Data for Name: module; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.module (id, training_id, title, "position", created_at, updated_at) FROM stdin;
1	1	Introduction	1	2026-09-29 14:04:59.221087+03	2026-09-29 14:04:59.221087+03
2	2	test module	1	2026-09-29 14:35:49.291349+03	2026-09-29 14:35:49.291349+03
3	3	Introduction	1	2026-09-29 14:49:43.466948+03	2026-09-29 14:49:43.466948+03
4	4	ando	1	2026-09-29 14:52:08.317231+03	2026-09-29 14:52:08.317231+03
5	5	Introduction	1	2026-10-01 16:01:42.378608+03	2026-10-01 16:01:42.378608+03
6	6	ando	1	2026-10-01 16:05:46.74915+03	2026-10-01 16:05:46.74915+03
8	7	test module 1	1	2026-10-01 16:41:44.624523+03	2026-10-01 16:41:44.624523+03
9	8	test module 1	1	2026-10-01 16:42:05.11213+03	2026-10-01 16:42:05.11213+03
16	9	star1	1	2026-10-06 12:06:59.29433+03	2026-10-06 12:06:59.29433+03
17	9	star3	2	2026-10-06 12:06:59.29433+03	2026-10-06 12:06:59.29433+03
20	10	star1	1	2026-10-07 10:07:45.95197+03	2026-10-07 10:07:45.95197+03
21	10	star3	2	2026-10-07 10:07:45.963771+03	2026-10-07 10:07:45.963771+03
24	11	ordis base	1	2026-10-13 15:50:28.219784+03	2026-10-13 15:50:28.219784+03
25	12	base	1	2026-10-14 16:04:21.44918+03	2026-10-14 16:04:21.44918+03
26	13	Module 1	1	2026-10-16 08:33:45.364313+03	2026-10-16 08:33:45.364313+03
27	14	t	1	2026-10-16 08:50:54.629455+03	2026-10-16 08:50:54.629455+03
28	15	robot 1	1	2026-10-16 15:44:58.430106+03	2026-10-16 15:44:58.430106+03
29	16	Base	1	2026-10-27 14:10:35.349758+03	2026-10-27 14:10:35.349758+03
30	17	Base	1	2026-11-03 14:57:48.63516+03	2026-11-03 14:57:48.63516+03
31	18	Base	1	2026-11-04 09:32:21.252416+03	2026-11-04 09:32:21.252416+03
\.


--
-- Data for Name: question; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.question (id, quiz_id, statement, "position") FROM stdin;
1	1	Sample question 1 about this training?	1
2	1	Sample question 2 about this training?	2
3	1	Sample question 3 about this training?	3
4	1	Sample question 4 about this training?	4
5	1	Sample question 5 about this training?	5
6	2	Sample question 1 about this training?	1
7	2	Sample question 2 about this training?	2
8	2	Sample question 3 about this training?	3
9	2	Sample question 4 about this training?	4
10	2	Sample question 5 about this training?	5
11	3	Sample question 1 about this training?	1
12	3	Sample question 2 about this training?	2
13	3	Sample question 3 about this training?	3
14	3	Sample question 4 about this training?	4
15	3	Sample question 5 about this training?	5
21	4	Sample question 1 about this training?	1
22	4	Sample question 2 about this training?	2
23	4	Sample question 3 about this training?	3
24	4	Sample question 4 about this training?	4
25	4	Sample question 5 about this training?	5
26	5	Sample question 1 about this training?	1
27	5	Sample question 2 about this training?	2
28	5	Sample question 3 about this training?	3
29	5	Sample question 4 about this training?	4
30	5	Sample question 5 about this training?	5
31	6	What is the official title of the training course?	1
32	6	What is the stated description of the training?	2
33	6	What type of lesson is 'base' designated as?	3
34	6	What is the planned duration for the lesson 'base'?	4
35	6	What is the outline provided for this training course?	5
36	6	What is the name of the module included in the training?	6
37	7	How often does the Zorbix-7 cleaning robot need to be recharged?	1
38	7	How often should the Zorbix-7's blue filter be changed?	2
39	7	What color is the filter that must be replaced regularly on the Zorbix-7?	3
40	7	What should you do in the event of an orange alarm on the Zorbix-7?	4
41	7	How long must the Reset button be held down in case of an orange alarm?	5
42	7	Under what condition or environment must the Zorbix-7 never be used?	6
48	8	What tool, made from a carved reed, was used by Mesopotamian scribes to press cuneiform signs into soft clay tablets?	1
49	8	Which artifact discovered in 1799 allowed Jean-François Champollion to decipher Egyptian hieroglyphs in 1822?	2
50	8	In ancient Egypt, what was symbolized by the pharaoh wearing the 'pschent' crown?	3
51	8	In the ancient Egyptian judgment before Osiris, what was the heart of the deceased weighed against on the balance?	4
52	8	What type of Egyptian tomb, carved directly into the cliffs of the Nile valley (such as in the Valley of the Kings), replaced the pyramid during the New Kingdom?	5
\.


--
-- Data for Name: quiz; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.quiz (id, training_id, number_of_questions, duration_minutes, generated_at, created_at, updated_at) FROM stdin;
1	2	5	8	2026-10-14 11:23:08.704677+03	2026-10-14 11:23:08.714179+03	2026-10-14 11:23:08.714179+03
2	10	5	8	2026-10-14 11:43:25.293424+03	2026-10-14 11:43:25.303051+03	2026-10-14 11:43:25.303051+03
3	9	5	8	2026-10-14 11:48:34.776928+03	2026-10-14 11:48:34.777926+03	2026-10-14 11:48:34.777926+03
4	8	5	8	2026-10-14 11:59:37.095709+03	2026-10-14 11:59:37.095709+03	2026-10-14 11:59:37.095709+03
5	6	5	8	2026-10-14 12:05:55.290949+03	2026-10-14 12:05:55.290948+03	2026-10-14 12:05:55.290948+03
6	12	6	9	2026-10-15 13:25:14.729498+03	2026-10-15 13:25:14.739047+03	2026-10-15 13:25:14.739047+03
7	15	6	9	2026-10-16 15:45:26.553368+03	2026-10-16 15:45:26.553368+03	2026-10-16 15:45:26.553368+03
8	16	5	8	2026-10-29 10:05:52.958188+03	2026-10-29 10:05:52.970074+03	2026-10-29 10:05:52.970074+03
\.


--
-- Data for Name: quiz_status; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.quiz_status (id, code, label) FROM stdin;
1	NOT_GENERATED	Not Generated
2	GENERATED	Generated
3	VALIDATED	Validated
\.


--
-- Data for Name: quiz_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.quiz_status_history (id, quiz_id, quiz_status_id, admin_id, changed_at, comment) FROM stdin;
1	1	2	\N	2026-10-14 11:23:08.765125+03	\N
2	1	3	\N	2026-10-14 11:24:29.703999+03	\N
3	2	2	\N	2026-10-14 11:43:25.354149+03	\N
4	2	3	\N	2026-10-14 11:43:38.643489+03	\N
5	3	2	\N	2026-10-14 11:48:34.793403+03	\N
6	4	2	\N	2026-10-14 11:59:37.113584+03	\N
7	4	3	\N	2026-10-14 11:59:46.575646+03	\N
8	5	2	\N	2026-10-14 12:05:55.307531+03	\N
9	6	2	\N	2026-10-15 13:25:14.789159+03	\N
10	6	3	\N	2026-10-15 13:25:28.727078+03	\N
11	7	2	\N	2026-10-16 15:45:26.613642+03	\N
12	7	3	\N	2026-10-16 15:46:01.92029+03	\N
13	8	2	1	2026-10-29 10:05:53.073652+03	\N
14	8	3	1	2026-10-29 10:06:44.175043+03	\N
\.


--
-- Data for Name: room; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.room (id, country_id, name, capacity, created_at, updated_at) FROM stdin;
1	2	Ebene Training Room	20	2026-10-07 10:05:11.052726+03	2026-10-07 10:05:11.052726+03
2	2	Port Louis Conference Room	30	2026-10-07 10:05:11.052726+03	2026-10-07 10:05:11.052726+03
3	1	Antananarivo Training Room	25	2026-10-07 10:05:11.052726+03	2026-10-07 10:05:11.052726+03
4	1	Antananarivo Meeting Room	10	2026-10-07 10:05:11.052726+03	2026-10-07 10:05:11.052726+03
\.


--
-- Data for Name: session_status; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.session_status (id, code, label) FROM stdin;
1	PLANNED	Planned
2	IN_PROGRESS	In Progress
3	COMPLETED	Completed
4	CANCELLED	Cancelled
\.


--
-- Data for Name: session_trainer; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.session_trainer (training_session_id, trainer_id) FROM stdin;
3	2
4	2
5	2
6	1
7	2
\.


--
-- Data for Name: target_role; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.target_role (id, code, label) FROM stdin;
1	F0	F0_Consultant Newbies
2	F_MINUS_1	F-1_Consultant Newbies
3	G0	G0_Consultant 1st yr Newbies
4	G1	G1_Consultant 2nd yr
5	G2	G2_Consultant 3rd yr
6	G3	G3_Confirmed 1st yr & 2nd year
7	G4	G4_Confirmed 3rd yr
8	G5	G5_Senior
9	G6	G6_Senior
10	G7	G7_Senior
11	G8	G8_Associate Manager
12	G9	G9_Managing
13	G10	G10_Partner
14	G11	G11_Pole Service
15	PROMOTED	Promoted
16	ALL	All
\.


--
-- Data for Name: tax_id_type; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.tax_id_type (id, country_id, code, label, created_at, updated_at) FROM stdin;
1	1	NIF	Numéro d'Identification Fiscale	2026-09-25 23:24:21.425408+03	2026-09-25 23:24:21.425408+03
2	1	STAT	Numéro Statistique	2026-09-25 23:24:21.425408+03	2026-09-25 23:24:21.425408+03
3	2	BRN	Business Registration Number	2026-09-25 23:24:21.425408+03	2026-09-25 23:24:21.425408+03
4	2	TAN	Tax Account Number	2026-09-25 23:24:21.425408+03	2026-09-25 23:24:21.425408+03
\.


--
-- Data for Name: trainer; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.trainer (id, trainer_type_id, first_name, last_name, email, phone, country_id, specialty, company_id, salesforce_employee_id, created_at, updated_at) FROM stdin;
1	1	Aina	Rakoto	aina.rakoto@spoon.mu	+230 5712 3456	2	Salesforce Development	\N	EMP-001	2026-09-28 21:41:55.805029+03	2026-09-28 21:41:55.805029+03
3	2	Lova	Randria	lova.randria@techmada.mg	+261 34 55 666 77	1	Data Engineering & AI	3	\N	2026-09-28 22:09:57.742261+03	2026-09-28 22:10:29.699359+03
4	2	ando	ratovo	ando@gmail.com	+254 234567	4	salesforce	3	\N	2026-09-28 22:25:19.59374+03	2026-09-28 22:25:19.59374+03
5	2	stara	star	star@gmail.com	+230 344	2	ia	6	\N	2026-10-06 11:53:22.026947+03	2026-10-06 11:53:59.132916+03
2	2	Her	Andria	hery.andria@techmada.mg	+261 34 12 345 67	1	Cloud Architecture	3	\N	2026-09-28 21:41:55.835892+03	2026-10-13 15:45:22.013858+03
6	1	Kevin	Lebon	kevin.lebon@spoon-lms.com	+230 582345234567	2	QA Engineer	\N	005WU00001Aa74kYAB	2026-10-21 16:44:28.907546+03	2026-10-21 16:44:28.907546+03
7	1	jean	claude	jean.claude@spoon-lms.com	+261 341234567	1	senior salesforce developper	\N	005WU00001AjYNRYA3	2026-10-29 10:07:19.543209+03	2026-10-29 10:07:19.543209+03
\.


--
-- Data for Name: trainer_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.trainer_status_history (id, trainer_id, activation_status_id, admin_id, changed_at, comment) FROM stdin;
1	1	1	\N	2026-09-28 21:41:55.805029+03	\N
2	3	1	\N	2026-09-28 22:09:57.742261+03	\N
3	4	1	\N	2026-09-28 22:25:19.59374+03	\N
4	2	1	\N	2026-09-28 21:41:55.835892+03	\N
5	2	2	\N	2026-09-28 22:58:05.842156+03	\N
6	3	2	\N	2026-10-06 11:21:54.975279+03	\N
7	3	1	\N	2026-10-06 11:22:01.593614+03	\N
8	5	1	\N	2026-10-06 11:53:22.030822+03	\N
9	5	2	\N	2026-10-06 11:54:24.195302+03	\N
10	2	1	\N	2026-10-06 11:54:42.111608+03	\N
11	6	1	1	2026-10-21 16:44:28.958278+03	\N
12	7	1	1	2026-10-29 10:07:19.584453+03	\N
\.


--
-- Data for Name: trainer_type; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.trainer_type (id, code, label) FROM stdin;
1	INTERNAL	Internal Staff
2	EXTERNAL	External Vendor
\.


--
-- Data for Name: training; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training (id, title, description, category_id, number_of_days, delivery_mode_id, level_id, provider_type_id, max_participants, outline, outcomes, created_at, updated_at) FROM stdin;
2	je test	test	1	0.1	1	1	2	7	test\ntest\ntest	test\ntest	2026-09-29 14:35:49.287351+03	2026-09-29 14:35:49.287351+03
4	ando	gdq	1	7.0	1	1	2	56	dau	fdsu	2026-09-29 14:52:08.316923+03	2026-09-29 14:52:08.316923+03
1	Salesforce Fundamentals	Introduction to the Salesforce platform	2	1.5	1	1	1	20	Introduction, Data model, Automation	Understand the Salesforce data model	2026-09-29 14:04:59.200866+03	2026-10-01 16:01:24.655017+03
5	Salesforce Fundamentals (Copy)	Introduction to the Salesforce platform	2	1.5	1	1	1	20	Introduction, Data model, Automation	Understand the Salesforce data model	2026-10-01 16:01:42.376599+03	2026-10-01 16:01:42.376599+03
3	Salesforce Fundamentals	Introduction to the Salesforce platform	2	1.5	1	1	1	20	Introduction, Data model, Automation	Understand the Salesforce data model	2026-09-29 14:49:43.452704+03	2026-10-01 16:05:13.578731+03
6	ando (Copy)	gdq	1	7.0	1	1	2	56	dau	fdsu	2026-10-01 16:05:46.748143+03	2026-10-01 16:05:50.077009+03
7	test final	test final ok ok	2	2.0	1	2	2	32	test	test	2026-10-01 16:28:44.773864+03	2026-10-01 16:41:58.784969+03
8	test final (Copy)	test final ok ok	2	2.0	1	2	2	32	test	test	2026-10-01 16:42:05.110131+03	2026-10-02 08:41:44.370023+03
9	test stare	test	1	6.0	2	1	2	56	test	test	2026-10-06 12:04:14.444215+03	2026-10-06 12:04:45.260186+03
10	test stare (Copy)	test	1	6.0	2	1	2	56	test	test	2026-10-06 12:04:53.987876+03	2026-10-06 12:04:53.987876+03
11	ordis	utilisation d'ordinateur	1	5.0	1	1	2	50	intro\nexam	how to use	2026-10-13 15:23:35.513871+03	2026-10-13 15:23:35.513871+03
12	histore geographie	histoire geographie de base	3	1.0	1	1	2	20	plan \n	\N	2026-10-14 16:04:21.42882+03	2026-10-14 16:04:21.42882+03
13	PDF Import Test	Training used to test the PDF import	2	0.5	1	1	1	\N	\N	\N	2026-10-16 08:33:45.347237+03	2026-10-16 08:33:45.347237+03
14	test	cg	1	0.1	1	2	2	76	ygu	gv	2026-10-16 08:50:54.627456+03	2026-10-16 08:50:54.627456+03
15	robot	robot	2	3.0	1	2	2	30	\N	\N	2026-10-16 15:44:58.399548+03	2026-10-16 15:44:58.399548+03
16	Geographie	geographie de base	1	2.0	1	1	1	33	\N	\N	2026-10-27 14:10:35.313187+03	2026-10-27 14:10:35.313187+03
17	Geographie (Copy)	geographie de base	1	2.0	1	1	1	33	\N	\N	2026-11-03 14:57:48.625036+03	2026-11-03 14:57:48.625036+03
18	Geographie (Copy) (Copy)	geographie de base	1	2.0	1	1	1	33	\N	\N	2026-11-04 09:32:21.23667+03	2026-11-04 09:32:21.23667+03
\.


--
-- Data for Name: training_category; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_category (id, code, label) FROM stdin;
1	SALES	Sales
2	TECHNICAL	Technical
3	LEADERSHIP	Leadership
4	PROJECT_MANAGEMENT	Project Management
5	AI_DATA	AI & Data
6	COMPLIANCE	Compliance
\.


--
-- Data for Name: training_competency; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_competency (training_id, competency_id, competency_level_id) FROM stdin;
1	6	1
2	3	1
3	6	1
4	5	1
5	6	1
6	5	1
7	3	1
8	3	1
11	6	1
\.


--
-- Data for Name: training_level; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_level (id, code, label) FROM stdin;
1	BEGINNER	Beginner
2	INTERMEDIATE	Intermediate
3	ADVANCED	Advanced
4	EXPERT	Expert
\.


--
-- Data for Name: training_session; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_session (id, training_id, start_date, end_date, created_at, updated_at, delivery_mode_id, max_participants, meeting_link, country_id, room_id) FROM stdin;
1	10	2026-11-10	2026-11-11	2026-10-07 10:07:58.597715+03	2026-10-07 10:07:58.597715+03	1	15	\N	2	1
2	10	2026-10-06	2026-10-08	2026-10-07 10:15:19.629052+03	2026-10-07 10:15:19.629052+03	1	10	\N	1	4
3	10	2026-10-07	2026-10-07	2026-10-07 10:34:58.836536+03	2026-10-07 10:34:58.836536+03	2	56	32	\N	\N
4	3	2026-11-10	2026-11-10	2026-10-07 14:35:01.602662+03	2026-10-07 14:35:01.602662+03	2	\N	https://teams.microsoft.com/l/meetup-join/abc	\N	\N
5	10	2026-10-09	2026-10-09	2026-10-08 08:39:04.208955+03	2026-10-08 08:39:04.208955+03	2	56	d	\N	\N
6	10	2026-10-13	2026-10-14	2026-10-13 16:00:43.689077+03	2026-10-13 16:00:43.689077+03	2	56	ujh	\N	\N
7	10	2026-10-24	2026-10-24	2026-10-23 14:58:56.556001+03	2026-10-23 14:58:56.556001+03	2	56	qw	\N	\N
\.


--
-- Data for Name: training_session_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_session_status_history (id, training_session_id, session_status_id, admin_id, changed_at, comment) FROM stdin;
1	1	1	\N	2026-10-07 10:07:58.599118+03	\N
2	2	1	\N	2026-10-07 10:15:19.63885+03	\N
3	3	1	\N	2026-10-07 10:34:58.856451+03	\N
4	4	1	\N	2026-10-07 14:35:01.622685+03	\N
5	1	4	\N	2026-10-07 14:35:38.147046+03	Formateur indisponible
6	4	4	\N	2026-10-07 14:48:17.634751+03	chsdc
7	5	1	\N	2026-10-08 08:39:04.233211+03	\N
8	6	1	\N	2026-10-13 16:00:43.695266+03	\N
9	7	1	1	2026-10-23 14:58:56.586013+03	\N
10	2	2	\N	2026-10-23 16:04:08.278078+03	Automatic update (dates)
11	2	3	\N	2026-10-23 16:04:08.313116+03	Automatic update (dates)
12	3	2	\N	2026-10-23 16:04:08.316116+03	Automatic update (dates)
13	3	3	\N	2026-10-23 16:04:08.318113+03	Automatic update (dates)
14	5	2	\N	2026-10-23 16:04:08.321118+03	Automatic update (dates)
15	5	3	\N	2026-10-23 16:04:08.325119+03	Automatic update (dates)
16	6	2	\N	2026-10-23 16:04:08.327111+03	Automatic update (dates)
17	6	3	\N	2026-10-23 16:04:08.329112+03	Automatic update (dates)
18	7	2	\N	2026-10-26 13:25:07.413393+03	Automatic update (dates)
19	7	3	\N	2026-10-26 13:25:07.433278+03	Automatic update (dates)
\.


--
-- Data for Name: training_status; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_status (id, code, label) FROM stdin;
1	DRAFT	Draft
2	PUBLISHED	Published
3	ARCHIVED	Archived
\.


--
-- Data for Name: training_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_status_history (id, training_id, training_status_id, admin_id, changed_at, comment) FROM stdin;
1	2	1	\N	2026-09-29 14:35:49.287351+03	\N
2	4	1	\N	2026-09-29 14:52:08.316923+03	\N
3	1	1	\N	2026-09-29 14:04:59.200866+03	\N
4	5	1	\N	2026-10-01 16:01:42.376599+03	\N
5	3	1	\N	2026-09-29 14:49:43.452704+03	\N
6	6	1	\N	2026-10-01 16:05:46.748143+03	\N
7	7	1	\N	2026-10-01 16:28:44.773864+03	\N
8	8	1	\N	2026-10-01 16:42:05.110131+03	\N
9	8	2	\N	2026-10-02 08:41:44.370023+03	\N
10	7	2	\N	2026-10-01 16:41:58.784969+03	\N
11	6	2	\N	2026-10-01 16:05:50.077009+03	\N
12	3	2	\N	2026-10-01 16:05:13.578731+03	\N
13	1	2	\N	2026-10-01 16:01:24.655017+03	\N
14	1	3	\N	2026-10-06 11:22:37.208237+03	\N
15	1	2	\N	2026-10-06 11:22:43.422894+03	\N
16	1	3	\N	2026-10-06 11:22:46.962028+03	\N
17	9	1	\N	2026-10-06 12:04:14.455268+03	\N
18	9	2	\N	2026-10-06 12:04:49.87323+03	\N
19	10	1	\N	2026-10-06 12:04:53.99304+03	\N
20	9	3	\N	2026-10-06 12:05:13.223842+03	\N
21	9	2	\N	2026-10-06 12:06:28.436875+03	\N
22	9	3	\N	2026-10-06 12:06:43.870705+03	\N
23	9	1	\N	2026-10-06 12:06:59.29433+03	\N
24	10	2	\N	2026-10-07 10:07:50.656295+03	\N
25	11	1	\N	2026-10-13 15:23:35.529668+03	\N
26	11	2	\N	2026-10-13 15:23:52.682168+03	\N
27	11	3	\N	2026-10-13 15:24:16.019562+03	\N
28	11	1	\N	2026-10-13 15:24:39.304321+03	\N
29	12	1	\N	2026-10-14 16:04:21.460875+03	\N
30	13	1	\N	2026-10-16 08:33:45.399728+03	\N
31	14	1	\N	2026-10-16 08:50:54.632455+03	\N
32	15	1	\N	2026-10-16 15:44:58.454279+03	\N
33	16	1	1	2026-10-27 14:10:35.381042+03	\N
34	17	1	1	2026-11-03 14:57:48.649188+03	\N
35	18	1	1	2026-11-04 09:32:21.264902+03	\N
\.


--
-- Data for Name: training_target_role; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_target_role (training_id, target_role_id) FROM stdin;
1	3
1	4
2	2
3	3
3	4
4	16
5	3
5	4
6	16
7	14
8	14
9	2
10	2
11	1
12	1
14	2
15	1
16	1
17	1
18	1
\.


--
-- Data for Name: training_trainer; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_trainer (training_id, trainer_id) FROM stdin;
8	2
\.


--
-- Name: action_type_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.action_type_id_seq', 4, true);


--
-- Name: activation_status_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.activation_status_id_seq', 2, true);


--
-- Name: admin_action_field_change_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.admin_action_field_change_id_seq', 486, true);


--
-- Name: admin_action_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.admin_action_history_id_seq', 89, true);


--
-- Name: admin_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.admin_id_seq', 1, true);


--
-- Name: answer_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.answer_id_seq', 208, true);


--
-- Name: attachment_type_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.attachment_type_id_seq', 2, true);


--
-- Name: company_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.company_id_seq', 7, true);


--
-- Name: company_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.company_status_history_id_seq', 12, true);


--
-- Name: company_tax_id_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.company_tax_id_id_seq', 24, true);


--
-- Name: competency_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.competency_id_seq', 6, true);


--
-- Name: competency_level_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.competency_level_id_seq', 4, true);


--
-- Name: country_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.country_id_seq', 4, true);


--
-- Name: delivery_mode_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.delivery_mode_id_seq', 4, true);


--
-- Name: learning_path_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.learning_path_id_seq', 3, true);


--
-- Name: learning_path_section_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.learning_path_section_id_seq', 7, true);


--
-- Name: learning_path_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.learning_path_status_history_id_seq', 8, true);


--
-- Name: learning_path_status_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.learning_path_status_id_seq', 3, true);


--
-- Name: lesson_attachment_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.lesson_attachment_id_seq', 24, true);


--
-- Name: lesson_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.lesson_id_seq', 23, true);


--
-- Name: lesson_type_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.lesson_type_id_seq', 5, true);


--
-- Name: module_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.module_id_seq', 31, true);


--
-- Name: question_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.question_id_seq', 52, true);


--
-- Name: quiz_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.quiz_id_seq', 8, true);


--
-- Name: quiz_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.quiz_status_history_id_seq', 14, true);


--
-- Name: quiz_status_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.quiz_status_id_seq', 3, true);


--
-- Name: room_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.room_id_seq', 4, true);


--
-- Name: session_status_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.session_status_id_seq', 4, true);


--
-- Name: target_role_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.target_role_id_seq', 16, true);


--
-- Name: tax_id_type_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.tax_id_type_id_seq', 4, true);


--
-- Name: trainer_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.trainer_id_seq', 7, true);


--
-- Name: trainer_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.trainer_status_history_id_seq', 12, true);


--
-- Name: trainer_type_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.trainer_type_id_seq', 2, true);


--
-- Name: training_category_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_category_id_seq', 6, true);


--
-- Name: training_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_id_seq', 18, true);


--
-- Name: training_level_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_level_id_seq', 4, true);


--
-- Name: training_session_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_session_id_seq', 7, true);


--
-- Name: training_session_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_session_status_history_id_seq', 19, true);


--
-- Name: training_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_status_history_id_seq', 35, true);


--
-- Name: training_status_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_status_id_seq', 3, true);


--
-- Name: action_type action_type_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.action_type
    ADD CONSTRAINT action_type_code_key UNIQUE (code);


--
-- Name: action_type action_type_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.action_type
    ADD CONSTRAINT action_type_pkey PRIMARY KEY (id);


--
-- Name: activation_status activation_status_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.activation_status
    ADD CONSTRAINT activation_status_code_key UNIQUE (code);


--
-- Name: activation_status activation_status_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.activation_status
    ADD CONSTRAINT activation_status_pkey PRIMARY KEY (id);


--
-- Name: admin_action_field_change admin_action_field_change_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_action_field_change
    ADD CONSTRAINT admin_action_field_change_pkey PRIMARY KEY (id);


--
-- Name: admin_action_history admin_action_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_action_history
    ADD CONSTRAINT admin_action_history_pkey PRIMARY KEY (id);


--
-- Name: admin admin_email_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin
    ADD CONSTRAINT admin_email_key UNIQUE (email);


--
-- Name: admin admin_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin
    ADD CONSTRAINT admin_pkey PRIMARY KEY (id);


--
-- Name: answer answer_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.answer
    ADD CONSTRAINT answer_pkey PRIMARY KEY (id);


--
-- Name: attachment_type attachment_type_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.attachment_type
    ADD CONSTRAINT attachment_type_code_key UNIQUE (code);


--
-- Name: attachment_type attachment_type_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.attachment_type
    ADD CONSTRAINT attachment_type_pkey PRIMARY KEY (id);


--
-- Name: company company_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company
    ADD CONSTRAINT company_pkey PRIMARY KEY (id);


--
-- Name: company_status_history company_status_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_status_history
    ADD CONSTRAINT company_status_history_pkey PRIMARY KEY (id);


--
-- Name: company_tax_id company_tax_id_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_tax_id
    ADD CONSTRAINT company_tax_id_pkey PRIMARY KEY (id);


--
-- Name: competency_level competency_level_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.competency_level
    ADD CONSTRAINT competency_level_code_key UNIQUE (code);


--
-- Name: competency_level competency_level_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.competency_level
    ADD CONSTRAINT competency_level_pkey PRIMARY KEY (id);


--
-- Name: competency competency_name_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.competency
    ADD CONSTRAINT competency_name_key UNIQUE (name);


--
-- Name: competency competency_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.competency
    ADD CONSTRAINT competency_pkey PRIMARY KEY (id);


--
-- Name: country country_abbreviation_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.country
    ADD CONSTRAINT country_abbreviation_key UNIQUE (abbreviation);


--
-- Name: country country_name_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.country
    ADD CONSTRAINT country_name_key UNIQUE (name);


--
-- Name: country country_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.country
    ADD CONSTRAINT country_pkey PRIMARY KEY (id);


--
-- Name: delivery_mode delivery_mode_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.delivery_mode
    ADD CONSTRAINT delivery_mode_code_key UNIQUE (code);


--
-- Name: delivery_mode delivery_mode_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.delivery_mode
    ADD CONSTRAINT delivery_mode_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: learning_path learning_path_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path
    ADD CONSTRAINT learning_path_pkey PRIMARY KEY (id);


--
-- Name: learning_path_section learning_path_section_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_section
    ADD CONSTRAINT learning_path_section_pkey PRIMARY KEY (id);


--
-- Name: learning_path_section_training learning_path_section_training_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_section_training
    ADD CONSTRAINT learning_path_section_training_pkey PRIMARY KEY (learning_path_section_id, training_id);


--
-- Name: learning_path_status learning_path_status_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_status
    ADD CONSTRAINT learning_path_status_code_key UNIQUE (code);


--
-- Name: learning_path_status_history learning_path_status_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_status_history
    ADD CONSTRAINT learning_path_status_history_pkey PRIMARY KEY (id);


--
-- Name: learning_path_status learning_path_status_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_status
    ADD CONSTRAINT learning_path_status_pkey PRIMARY KEY (id);


--
-- Name: lesson_attachment lesson_attachment_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_attachment
    ADD CONSTRAINT lesson_attachment_pkey PRIMARY KEY (id);


--
-- Name: lesson lesson_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson
    ADD CONSTRAINT lesson_pkey PRIMARY KEY (id);


--
-- Name: lesson_type lesson_type_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_type
    ADD CONSTRAINT lesson_type_code_key UNIQUE (code);


--
-- Name: lesson_type lesson_type_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_type
    ADD CONSTRAINT lesson_type_pkey PRIMARY KEY (id);


--
-- Name: module module_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.module
    ADD CONSTRAINT module_pkey PRIMARY KEY (id);


--
-- Name: question question_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.question
    ADD CONSTRAINT question_pkey PRIMARY KEY (id);


--
-- Name: quiz quiz_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz
    ADD CONSTRAINT quiz_pkey PRIMARY KEY (id);


--
-- Name: quiz_status quiz_status_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz_status
    ADD CONSTRAINT quiz_status_code_key UNIQUE (code);


--
-- Name: quiz_status_history quiz_status_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz_status_history
    ADD CONSTRAINT quiz_status_history_pkey PRIMARY KEY (id);


--
-- Name: quiz_status quiz_status_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz_status
    ADD CONSTRAINT quiz_status_pkey PRIMARY KEY (id);


--
-- Name: quiz quiz_training_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz
    ADD CONSTRAINT quiz_training_id_key UNIQUE (training_id);


--
-- Name: room room_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.room
    ADD CONSTRAINT room_pkey PRIMARY KEY (id);


--
-- Name: session_status session_status_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.session_status
    ADD CONSTRAINT session_status_code_key UNIQUE (code);


--
-- Name: session_status session_status_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.session_status
    ADD CONSTRAINT session_status_pkey PRIMARY KEY (id);


--
-- Name: session_trainer session_trainer_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.session_trainer
    ADD CONSTRAINT session_trainer_pkey PRIMARY KEY (training_session_id, trainer_id);


--
-- Name: target_role target_role_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.target_role
    ADD CONSTRAINT target_role_code_key UNIQUE (code);


--
-- Name: target_role target_role_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.target_role
    ADD CONSTRAINT target_role_pkey PRIMARY KEY (id);


--
-- Name: tax_id_type tax_id_type_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.tax_id_type
    ADD CONSTRAINT tax_id_type_pkey PRIMARY KEY (id);


--
-- Name: trainer trainer_email_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer
    ADD CONSTRAINT trainer_email_key UNIQUE (email);


--
-- Name: trainer trainer_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer
    ADD CONSTRAINT trainer_pkey PRIMARY KEY (id);


--
-- Name: trainer_status_history trainer_status_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer_status_history
    ADD CONSTRAINT trainer_status_history_pkey PRIMARY KEY (id);


--
-- Name: trainer_type trainer_type_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer_type
    ADD CONSTRAINT trainer_type_code_key UNIQUE (code);


--
-- Name: trainer_type trainer_type_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer_type
    ADD CONSTRAINT trainer_type_pkey PRIMARY KEY (id);


--
-- Name: training_category training_category_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_category
    ADD CONSTRAINT training_category_code_key UNIQUE (code);


--
-- Name: training_category training_category_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_category
    ADD CONSTRAINT training_category_pkey PRIMARY KEY (id);


--
-- Name: training_competency training_competency_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_competency
    ADD CONSTRAINT training_competency_pkey PRIMARY KEY (training_id, competency_id);


--
-- Name: training_level training_level_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_level
    ADD CONSTRAINT training_level_code_key UNIQUE (code);


--
-- Name: training_level training_level_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_level
    ADD CONSTRAINT training_level_pkey PRIMARY KEY (id);


--
-- Name: training training_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training
    ADD CONSTRAINT training_pkey PRIMARY KEY (id);


--
-- Name: training_session training_session_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session
    ADD CONSTRAINT training_session_pkey PRIMARY KEY (id);


--
-- Name: training_session_status_history training_session_status_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session_status_history
    ADD CONSTRAINT training_session_status_history_pkey PRIMARY KEY (id);


--
-- Name: training_status training_status_code_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_status
    ADD CONSTRAINT training_status_code_key UNIQUE (code);


--
-- Name: training_status_history training_status_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_status_history
    ADD CONSTRAINT training_status_history_pkey PRIMARY KEY (id);


--
-- Name: training_status training_status_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_status
    ADD CONSTRAINT training_status_pkey PRIMARY KEY (id);


--
-- Name: training_target_role training_target_role_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_target_role
    ADD CONSTRAINT training_target_role_pkey PRIMARY KEY (training_id, target_role_id);


--
-- Name: training_trainer training_trainer_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_trainer
    ADD CONSTRAINT training_trainer_pkey PRIMARY KEY (training_id, trainer_id);


--
-- Name: answer uq_answer_position; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.answer
    ADD CONSTRAINT uq_answer_position UNIQUE (question_id, "position");


--
-- Name: company_tax_id uq_company_tax_id; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_tax_id
    ADD CONSTRAINT uq_company_tax_id UNIQUE (company_id, tax_id_type_id);


--
-- Name: learning_path_section uq_learning_path_section_position; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_section
    ADD CONSTRAINT uq_learning_path_section_position UNIQUE (learning_path_id, "position");


--
-- Name: lesson_attachment uq_lesson_attachment_position; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_attachment
    ADD CONSTRAINT uq_lesson_attachment_position UNIQUE (lesson_id, "position");


--
-- Name: lesson uq_lesson_position; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson
    ADD CONSTRAINT uq_lesson_position UNIQUE (module_id, "position");


--
-- Name: learning_path_section_training uq_lp_section_training_position; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_section_training
    ADD CONSTRAINT uq_lp_section_training_position UNIQUE (learning_path_section_id, "position");


--
-- Name: module uq_module_position; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.module
    ADD CONSTRAINT uq_module_position UNIQUE (training_id, "position");


--
-- Name: question uq_question_position; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.question
    ADD CONSTRAINT uq_question_position UNIQUE (quiz_id, "position");


--
-- Name: room uq_room_country_name; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.room
    ADD CONSTRAINT uq_room_country_name UNIQUE (country_id, name);


--
-- Name: tax_id_type uq_tax_id_type_country_code; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.tax_id_type
    ADD CONSTRAINT uq_tax_id_type_country_code UNIQUE (country_id, code);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_admin_action_field_change_field; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_admin_action_field_change_field ON public.admin_action_field_change USING btree (field_name);


--
-- Name: idx_admin_action_field_change_history; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_admin_action_field_change_history ON public.admin_action_field_change USING btree (admin_action_history_id);


--
-- Name: idx_admin_action_history_admin; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_admin_action_history_admin ON public.admin_action_history USING btree (admin_id);


--
-- Name: idx_admin_action_history_date; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_admin_action_history_date ON public.admin_action_history USING btree (action_date);


--
-- Name: idx_admin_action_history_entity; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_admin_action_history_entity ON public.admin_action_history USING btree (entity_name, entity_id);


--
-- Name: idx_answer_question; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_answer_question ON public.answer USING btree (question_id);


--
-- Name: idx_company_country; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_company_country ON public.company USING btree (country_id);


--
-- Name: idx_company_status_history; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_company_status_history ON public.company_status_history USING btree (company_id, changed_at);


--
-- Name: idx_company_tax_id_company; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_company_tax_id_company ON public.company_tax_id USING btree (company_id);


--
-- Name: idx_learning_path_section_path; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_learning_path_section_path ON public.learning_path_section USING btree (learning_path_id);


--
-- Name: idx_learning_path_status_history; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_learning_path_status_history ON public.learning_path_status_history USING btree (learning_path_id, changed_at);


--
-- Name: idx_lesson_attachment_lesson; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_lesson_attachment_lesson ON public.lesson_attachment USING btree (lesson_id);


--
-- Name: idx_lesson_module; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_lesson_module ON public.lesson USING btree (module_id);


--
-- Name: idx_lp_section_training_training; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_lp_section_training_training ON public.learning_path_section_training USING btree (training_id);


--
-- Name: idx_module_training; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_module_training ON public.module USING btree (training_id);


--
-- Name: idx_question_quiz; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_question_quiz ON public.question USING btree (quiz_id);


--
-- Name: idx_quiz_status_history; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_quiz_status_history ON public.quiz_status_history USING btree (quiz_id, changed_at);


--
-- Name: idx_room_country; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_room_country ON public.room USING btree (country_id);


--
-- Name: idx_session_status_history; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_session_status_history ON public.training_session_status_history USING btree (training_session_id, changed_at);


--
-- Name: idx_session_trainer_trainer; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_session_trainer_trainer ON public.session_trainer USING btree (trainer_id);


--
-- Name: idx_tax_id_type_country; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_tax_id_type_country ON public.tax_id_type USING btree (country_id);


--
-- Name: idx_trainer_company; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_trainer_company ON public.trainer USING btree (company_id);


--
-- Name: idx_trainer_country; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_trainer_country ON public.trainer USING btree (country_id);


--
-- Name: idx_trainer_status_history; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_trainer_status_history ON public.trainer_status_history USING btree (trainer_id, changed_at);


--
-- Name: idx_trainer_type; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_trainer_type ON public.trainer USING btree (trainer_type_id);


--
-- Name: idx_training_category; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_training_category ON public.training USING btree (category_id);


--
-- Name: idx_training_competency_competency; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_training_competency_competency ON public.training_competency USING btree (competency_id);


--
-- Name: idx_training_session_room; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_training_session_room ON public.training_session USING btree (room_id);


--
-- Name: idx_training_session_training; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_training_session_training ON public.training_session USING btree (training_id);


--
-- Name: idx_training_status_history; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_training_status_history ON public.training_status_history USING btree (training_id, changed_at);


--
-- Name: idx_training_target_role_role; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_training_target_role_role ON public.training_target_role USING btree (target_role_id);


--
-- Name: idx_training_trainer_trainer; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_training_trainer_trainer ON public.training_trainer USING btree (trainer_id);


--
-- Name: uq_trainer_salesforce_employee_id; Type: INDEX; Schema: public; Owner: postgres
--

CREATE UNIQUE INDEX uq_trainer_salesforce_employee_id ON public.trainer USING btree (salesforce_employee_id);


--
-- Name: admin_action_field_change admin_action_field_change_admin_action_history_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_action_field_change
    ADD CONSTRAINT admin_action_field_change_admin_action_history_id_fkey FOREIGN KEY (admin_action_history_id) REFERENCES public.admin_action_history(id) ON DELETE CASCADE;


--
-- Name: admin_action_history admin_action_history_action_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_action_history
    ADD CONSTRAINT admin_action_history_action_type_id_fkey FOREIGN KEY (action_type_id) REFERENCES public.action_type(id) ON DELETE RESTRICT;


--
-- Name: admin_action_history admin_action_history_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.admin_action_history
    ADD CONSTRAINT admin_action_history_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.admin(id) ON DELETE SET NULL;


--
-- Name: answer answer_question_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.answer
    ADD CONSTRAINT answer_question_id_fkey FOREIGN KEY (question_id) REFERENCES public.question(id) ON DELETE CASCADE;


--
-- Name: company company_country_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company
    ADD CONSTRAINT company_country_id_fkey FOREIGN KEY (country_id) REFERENCES public.country(id) ON DELETE RESTRICT;


--
-- Name: company_status_history company_status_history_activation_status_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_status_history
    ADD CONSTRAINT company_status_history_activation_status_id_fkey FOREIGN KEY (activation_status_id) REFERENCES public.activation_status(id) ON DELETE RESTRICT;


--
-- Name: company_status_history company_status_history_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_status_history
    ADD CONSTRAINT company_status_history_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.admin(id) ON DELETE SET NULL;


--
-- Name: company_status_history company_status_history_company_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_status_history
    ADD CONSTRAINT company_status_history_company_id_fkey FOREIGN KEY (company_id) REFERENCES public.company(id) ON DELETE CASCADE;


--
-- Name: company_tax_id company_tax_id_company_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_tax_id
    ADD CONSTRAINT company_tax_id_company_id_fkey FOREIGN KEY (company_id) REFERENCES public.company(id) ON DELETE CASCADE;


--
-- Name: company_tax_id company_tax_id_tax_id_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.company_tax_id
    ADD CONSTRAINT company_tax_id_tax_id_type_id_fkey FOREIGN KEY (tax_id_type_id) REFERENCES public.tax_id_type(id) ON DELETE RESTRICT;


--
-- Name: learning_path_section learning_path_section_learning_path_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_section
    ADD CONSTRAINT learning_path_section_learning_path_id_fkey FOREIGN KEY (learning_path_id) REFERENCES public.learning_path(id) ON DELETE CASCADE;


--
-- Name: learning_path_section_training learning_path_section_training_learning_path_section_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_section_training
    ADD CONSTRAINT learning_path_section_training_learning_path_section_id_fkey FOREIGN KEY (learning_path_section_id) REFERENCES public.learning_path_section(id) ON DELETE CASCADE;


--
-- Name: learning_path_section_training learning_path_section_training_training_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_section_training
    ADD CONSTRAINT learning_path_section_training_training_id_fkey FOREIGN KEY (training_id) REFERENCES public.training(id) ON DELETE CASCADE;


--
-- Name: learning_path_status_history learning_path_status_history_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_status_history
    ADD CONSTRAINT learning_path_status_history_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.admin(id) ON DELETE SET NULL;


--
-- Name: learning_path_status_history learning_path_status_history_learning_path_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_status_history
    ADD CONSTRAINT learning_path_status_history_learning_path_id_fkey FOREIGN KEY (learning_path_id) REFERENCES public.learning_path(id) ON DELETE CASCADE;


--
-- Name: learning_path_status_history learning_path_status_history_learning_path_status_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.learning_path_status_history
    ADD CONSTRAINT learning_path_status_history_learning_path_status_id_fkey FOREIGN KEY (learning_path_status_id) REFERENCES public.learning_path_status(id) ON DELETE RESTRICT;


--
-- Name: lesson_attachment lesson_attachment_attachment_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_attachment
    ADD CONSTRAINT lesson_attachment_attachment_type_id_fkey FOREIGN KEY (attachment_type_id) REFERENCES public.attachment_type(id) ON DELETE RESTRICT;


--
-- Name: lesson_attachment lesson_attachment_lesson_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson_attachment
    ADD CONSTRAINT lesson_attachment_lesson_id_fkey FOREIGN KEY (lesson_id) REFERENCES public.lesson(id) ON DELETE CASCADE;


--
-- Name: lesson lesson_lesson_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson
    ADD CONSTRAINT lesson_lesson_type_id_fkey FOREIGN KEY (lesson_type_id) REFERENCES public.lesson_type(id) ON DELETE RESTRICT;


--
-- Name: lesson lesson_module_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.lesson
    ADD CONSTRAINT lesson_module_id_fkey FOREIGN KEY (module_id) REFERENCES public.module(id) ON DELETE CASCADE;


--
-- Name: module module_training_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.module
    ADD CONSTRAINT module_training_id_fkey FOREIGN KEY (training_id) REFERENCES public.training(id) ON DELETE CASCADE;


--
-- Name: question question_quiz_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.question
    ADD CONSTRAINT question_quiz_id_fkey FOREIGN KEY (quiz_id) REFERENCES public.quiz(id) ON DELETE CASCADE;


--
-- Name: quiz_status_history quiz_status_history_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz_status_history
    ADD CONSTRAINT quiz_status_history_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.admin(id) ON DELETE SET NULL;


--
-- Name: quiz_status_history quiz_status_history_quiz_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz_status_history
    ADD CONSTRAINT quiz_status_history_quiz_id_fkey FOREIGN KEY (quiz_id) REFERENCES public.quiz(id) ON DELETE CASCADE;


--
-- Name: quiz_status_history quiz_status_history_quiz_status_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz_status_history
    ADD CONSTRAINT quiz_status_history_quiz_status_id_fkey FOREIGN KEY (quiz_status_id) REFERENCES public.quiz_status(id) ON DELETE RESTRICT;


--
-- Name: quiz quiz_training_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.quiz
    ADD CONSTRAINT quiz_training_id_fkey FOREIGN KEY (training_id) REFERENCES public.training(id) ON DELETE CASCADE;


--
-- Name: room room_country_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.room
    ADD CONSTRAINT room_country_id_fkey FOREIGN KEY (country_id) REFERENCES public.country(id) ON DELETE RESTRICT;


--
-- Name: session_trainer session_trainer_trainer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.session_trainer
    ADD CONSTRAINT session_trainer_trainer_id_fkey FOREIGN KEY (trainer_id) REFERENCES public.trainer(id) ON DELETE CASCADE;


--
-- Name: session_trainer session_trainer_training_session_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.session_trainer
    ADD CONSTRAINT session_trainer_training_session_id_fkey FOREIGN KEY (training_session_id) REFERENCES public.training_session(id) ON DELETE CASCADE;


--
-- Name: tax_id_type tax_id_type_country_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.tax_id_type
    ADD CONSTRAINT tax_id_type_country_id_fkey FOREIGN KEY (country_id) REFERENCES public.country(id) ON DELETE RESTRICT;


--
-- Name: trainer trainer_company_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer
    ADD CONSTRAINT trainer_company_id_fkey FOREIGN KEY (company_id) REFERENCES public.company(id) ON DELETE RESTRICT;


--
-- Name: trainer trainer_country_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer
    ADD CONSTRAINT trainer_country_id_fkey FOREIGN KEY (country_id) REFERENCES public.country(id) ON DELETE RESTRICT;


--
-- Name: trainer_status_history trainer_status_history_activation_status_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer_status_history
    ADD CONSTRAINT trainer_status_history_activation_status_id_fkey FOREIGN KEY (activation_status_id) REFERENCES public.activation_status(id) ON DELETE RESTRICT;


--
-- Name: trainer_status_history trainer_status_history_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer_status_history
    ADD CONSTRAINT trainer_status_history_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.admin(id) ON DELETE SET NULL;


--
-- Name: trainer_status_history trainer_status_history_trainer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer_status_history
    ADD CONSTRAINT trainer_status_history_trainer_id_fkey FOREIGN KEY (trainer_id) REFERENCES public.trainer(id) ON DELETE CASCADE;


--
-- Name: trainer trainer_trainer_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.trainer
    ADD CONSTRAINT trainer_trainer_type_id_fkey FOREIGN KEY (trainer_type_id) REFERENCES public.trainer_type(id) ON DELETE RESTRICT;


--
-- Name: training training_category_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training
    ADD CONSTRAINT training_category_id_fkey FOREIGN KEY (category_id) REFERENCES public.training_category(id) ON DELETE RESTRICT;


--
-- Name: training_competency training_competency_competency_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_competency
    ADD CONSTRAINT training_competency_competency_id_fkey FOREIGN KEY (competency_id) REFERENCES public.competency(id) ON DELETE RESTRICT;


--
-- Name: training_competency training_competency_competency_level_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_competency
    ADD CONSTRAINT training_competency_competency_level_id_fkey FOREIGN KEY (competency_level_id) REFERENCES public.competency_level(id) ON DELETE RESTRICT;


--
-- Name: training_competency training_competency_training_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_competency
    ADD CONSTRAINT training_competency_training_id_fkey FOREIGN KEY (training_id) REFERENCES public.training(id) ON DELETE CASCADE;


--
-- Name: training training_delivery_mode_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training
    ADD CONSTRAINT training_delivery_mode_id_fkey FOREIGN KEY (delivery_mode_id) REFERENCES public.delivery_mode(id) ON DELETE RESTRICT;


--
-- Name: training training_level_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training
    ADD CONSTRAINT training_level_id_fkey FOREIGN KEY (level_id) REFERENCES public.training_level(id) ON DELETE RESTRICT;


--
-- Name: training training_provider_type_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training
    ADD CONSTRAINT training_provider_type_id_fkey FOREIGN KEY (provider_type_id) REFERENCES public.trainer_type(id) ON DELETE RESTRICT;


--
-- Name: training_session training_session_country_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session
    ADD CONSTRAINT training_session_country_id_fkey FOREIGN KEY (country_id) REFERENCES public.country(id) ON DELETE RESTRICT;


--
-- Name: training_session training_session_delivery_mode_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session
    ADD CONSTRAINT training_session_delivery_mode_id_fkey FOREIGN KEY (delivery_mode_id) REFERENCES public.delivery_mode(id) ON DELETE RESTRICT;


--
-- Name: training_session training_session_room_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session
    ADD CONSTRAINT training_session_room_id_fkey FOREIGN KEY (room_id) REFERENCES public.room(id) ON DELETE RESTRICT;


--
-- Name: training_session_status_history training_session_status_history_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session_status_history
    ADD CONSTRAINT training_session_status_history_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.admin(id) ON DELETE SET NULL;


--
-- Name: training_session_status_history training_session_status_history_session_status_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session_status_history
    ADD CONSTRAINT training_session_status_history_session_status_id_fkey FOREIGN KEY (session_status_id) REFERENCES public.session_status(id) ON DELETE RESTRICT;


--
-- Name: training_session_status_history training_session_status_history_training_session_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session_status_history
    ADD CONSTRAINT training_session_status_history_training_session_id_fkey FOREIGN KEY (training_session_id) REFERENCES public.training_session(id) ON DELETE CASCADE;


--
-- Name: training_session training_session_training_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_session
    ADD CONSTRAINT training_session_training_id_fkey FOREIGN KEY (training_id) REFERENCES public.training(id) ON DELETE CASCADE;


--
-- Name: training_status_history training_status_history_admin_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_status_history
    ADD CONSTRAINT training_status_history_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES public.admin(id) ON DELETE SET NULL;


--
-- Name: training_status_history training_status_history_training_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_status_history
    ADD CONSTRAINT training_status_history_training_id_fkey FOREIGN KEY (training_id) REFERENCES public.training(id) ON DELETE CASCADE;


--
-- Name: training_status_history training_status_history_training_status_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_status_history
    ADD CONSTRAINT training_status_history_training_status_id_fkey FOREIGN KEY (training_status_id) REFERENCES public.training_status(id) ON DELETE RESTRICT;


--
-- Name: training_target_role training_target_role_target_role_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_target_role
    ADD CONSTRAINT training_target_role_target_role_id_fkey FOREIGN KEY (target_role_id) REFERENCES public.target_role(id) ON DELETE RESTRICT;


--
-- Name: training_target_role training_target_role_training_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_target_role
    ADD CONSTRAINT training_target_role_training_id_fkey FOREIGN KEY (training_id) REFERENCES public.training(id) ON DELETE CASCADE;


--
-- Name: training_trainer training_trainer_trainer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_trainer
    ADD CONSTRAINT training_trainer_trainer_id_fkey FOREIGN KEY (trainer_id) REFERENCES public.trainer(id) ON DELETE CASCADE;


--
-- Name: training_trainer training_trainer_training_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.training_trainer
    ADD CONSTRAINT training_trainer_training_id_fkey FOREIGN KEY (training_id) REFERENCES public.training(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict FxI5EuuuUo8aZhmBVt6UI3FdFvnYyO2wfVqmblofK7HwkXlPtcNfShBbfiYoLaN

