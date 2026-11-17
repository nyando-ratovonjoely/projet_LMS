--
-- PostgreSQL database dump
--

\restrict scWo6etE5K80cfbdlPqvrX3sYzQBuax13JE5U0La2aeI4ODeqtxea35wymAojIk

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
458	87	name	\N	Tech Madagascar SARL
459	87	email	\N	contact@techmada.mg
460	87	phone	\N	+261 20 22 345 67
461	87	address	\N	Lot II M 85, Antsakaviro, Antananarivo
462	87	countryId	\N	1
463	87	brief	\N	Technology training partner in Madagascar, specialised in agile methods and data compliance.
464	87	taxId_1	\N	3001234567
465	87	taxId_2	\N	62011112015001234
466	88	name	\N	Ocean Digital Ltd
467	88	email	\N	hello@oceandigital.mu
468	88	phone	\N	+230 404 1200
469	88	address	\N	Cybercity, Ebene
470	88	countryId	\N	2
471	88	brief	\N	Mauritian consultancy delivering data and AI training for the Indian Ocean region.
472	88	taxId_3	\N	C15123456
473	88	taxId_4	\N	27123456
474	89	name	\N	Antsiva Formation
475	89	email	\N	contact@antsiva-formation.mg
476	89	phone	\N	+261 34 20 456 78
477	89	address	\N	Analakely, Antananarivo
478	89	countryId	\N	1
479	89	brief	\N	Malagasy training centre for digital marketing and CRM tools.
480	89	taxId_1	\N	4002345678
481	89	taxId_2	\N	85591112016002345
482	90	name	\N	Indian Ocean Training Co
483	90	email	\N	info@iotc-training.mu
484	90	phone	\N	+230 211 5500
485	90	address	\N	Royal Street, Port Louis
486	90	countryId	\N	2
487	90	brief	\N	Management and leadership training provider.
488	90	taxId_3	\N	C18098765
489	90	taxId_4	\N	27654321
490	91	phone	+261 20 22 345 67	+261 20 22 345 99
491	92	brief	Management and leadership training provider.	Management, leadership and soft-skills training provider for Mauritian companies.
492	93	firstName	\N	Hery
493	93	lastName	\N	Andriamanana
494	93	email	\N	hery.andriamanana@techmada.mg
495	93	phone	\N	+261 34 05 123 45
496	93	countryId	\N	1
497	93	companyId	\N	1
498	93	specialty	\N	Agile & Scrum Coaching
499	94	firstName	\N	Voahangy
500	94	lastName	\N	Rasoanaivo
501	94	email	\N	voahangy.rasoanaivo@techmada.mg
502	94	phone	\N	+261 33 11 456 78
503	94	countryId	\N	1
504	94	companyId	\N	1
505	94	specialty	\N	Data Privacy & Compliance
506	95	firstName	\N	Arvind
507	95	lastName	\N	Ramgoolam
508	95	email	\N	arvind.ramgoolam@oceandigital.mu
509	95	phone	\N	+230 5744 1122
510	95	countryId	\N	2
511	95	companyId	\N	2
512	95	specialty	\N	Data Cloud & AI
513	96	firstName	\N	Nadia
514	96	lastName	\N	Jhurry
515	96	email	\N	nadia.jhurry@oceandigital.mu
516	96	phone	\N	+230 5791 2233
517	96	countryId	\N	2
518	96	companyId	\N	2
519	96	specialty	\N	Analytics & Dashboards
520	97	firstName	\N	Tiana
521	97	lastName	\N	Rakotondrabe
522	97	email	\N	tiana.rakotondrabe@antsiva-formation.mg
523	97	phone	\N	+261 32 07 654 32
524	97	countryId	\N	1
525	97	companyId	\N	3
526	97	specialty	\N	Digital Marketing & CRM
527	98	firstName	\N	Sophie
528	98	lastName	\N	Lagesse
529	98	email	\N	sophie.lagesse@iotc-training.mu
530	98	phone	\N	+230 5789 3344
531	98	countryId	\N	2
532	98	companyId	\N	4
533	98	specialty	\N	Leadership & Team Management
534	99	specialty	Data Privacy & Compliance	Data Privacy & GDPR Compliance
535	100	title	\N	Salesforce Administrator Essentials
536	100	description	\N	Configure and manage a Salesforce org: users, security, data model and automation.
537	100	categoryId	\N	2
538	100	numberOfDays	\N	2.0
539	100	deliveryModeId	\N	1
540	100	levelId	\N	1
541	100	providerTypeId	\N	1
542	100	maxParticipants	\N	20
543	100	outline	\N	Two days to become autonomous on the daily administration of a Salesforce org.\n- Org setup and users\n- Security and sharing model\n- Objects, fields and relationships
544	100	outcomes	\N	Configure an org, manage users and security, build a data model and automate processes with Flow.
545	100	targetRoleIds	\N	1,3,4
546	100	competencies	\N	1:1,6:1
547	100	trainerIds	\N	
548	100	moduleCount	\N	2
549	100	lessonCount	\N	4
550	100	structure	\N	Org Setup and Users (Navigating Setup and company settings [THEORY, 60min, Trailhead - Admin Beginner], Creating users, profiles and roles [PRACTICE, 90min]) | Security and Data Model (Sharing model: OWD, roles and sharing rules [THEORY, 90min], Custom objects, fields and relationships [PRACTICE, 120min])
551	101	outline	Two days to become autonomous on the daily administration of a Salesforce org.\n- Org setup and users\n- Security and sharing model\n- Objects, fields and relationships	Two days to become autonomous on the daily administration of a Salesforce org.\n- Org setup and users\n- Security and sharing model\n- Objects, fields and relationships\n- Flows and validation rules
552	101	moduleCount	2	3
553	101	lessonCount	4	6
778	140	firstName	\N	Luc
554	101	structure	Org Setup and Users (Navigating Setup and company settings [THEORY, 60min, Trailhead - Admin Beginner], Creating users, profiles and roles [PRACTICE, 90min]) | Security and Data Model (Sharing model: OWD, roles and sharing rules [THEORY, 90min], Custom objects, fields and relationships [PRACTICE, 120min])	Org Setup and Users (Navigating Setup and company settings [THEORY, 60min, Trailhead - Admin Beginner], Creating users, profiles and roles [PRACTICE, 90min]) | Security and Data Model (Sharing model: OWD, roles and sharing rules [THEORY, 90min], Custom objects, fields and relationships [PRACTICE, 120min]) | Automation (Validation rules and formulas [EXERCISE, 60min], Building a record-triggered Flow [CASE_STUDY, 120min])
555	102	trainerIds		1
556	103	trainerIds	1	1,6
557	104	title	\N	Apex & Lightning Web Components
558	104	description	\N	Develop on the Salesforce platform with Apex, SOQL and Lightning Web Components.
559	104	categoryId	\N	2
560	104	numberOfDays	\N	3.0
561	104	deliveryModeId	\N	3
562	104	levelId	\N	2
563	104	providerTypeId	\N	1
564	104	maxParticipants	\N	15
565	104	outline	\N	Hands-on development training for consultants who already know Salesforce administration.\n- Apex classes, triggers and tests\n- SOQL and governor limits\n- Lightning Web Components
566	104	outcomes	\N	Write tested Apex code, respect governor limits and build Lightning Web Components.
567	104	targetRoleIds	\N	4,5,6
568	104	competencies	\N	6:2
569	104	trainerIds	\N	
570	104	moduleCount	\N	3
571	104	lessonCount	\N	7
572	104	structure	\N	Apex Fundamentals (Apex syntax, classes and collections [THEORY, 90min], SOQL, DML and governor limits [PRACTICE, 120min], Triggers and the trigger handler pattern [PRACTICE, 120min]) | Testing and Deployment (Writing unit tests and test data [EXERCISE, 90min], Deploying with the Salesforce CLI [THEORY, 60min]) | Lightning Web Components (LWC structure, data binding and events [THEORY, 90min], Building a component with Apex data [CASE_STUDY, 150min])
573	105	trainerIds		1
574	106	trainerIds	1	1,7
575	107	maxParticipants	15	16
576	108	title	\N	Sales Cloud for Consultants
577	108	description	\N	Configure the Sales Cloud lead-to-cash process.
578	108	categoryId	\N	1
579	108	numberOfDays	\N	1.5
580	108	deliveryModeId	\N	2
581	108	levelId	\N	2
582	108	providerTypeId	\N	1
583	108	maxParticipants	\N	25
584	108	outline	\N	The Sales Cloud features most often requested by customers, seen from a consultant point of view.\n- Leads, accounts and opportunities\n- Forecasts and reports\n- Running a discovery workshop
585	108	outcomes	\N	Map a customer sales process to Sales Cloud and lead a discovery workshop.
586	108	targetRoleIds	\N	3,4,5
587	108	competencies	\N	1:2
588	108	trainerIds	\N	
589	108	moduleCount	\N	3
590	108	lessonCount	\N	5
591	108	structure	\N	Lead to Opportunity (Leads, conversion and assignment rules [THEORY, 60min], Opportunities, stages and products [PRACTICE, 90min]) | Forecasting and Reporting (Collaborative forecasts [THEORY, 60min], Reports and dashboards for sales managers [EXERCISE, 90min]) | Customer Discovery (Running a discovery workshop [CASE_STUDY, 120min])
592	109	description	Configure the Sales Cloud lead-to-cash process.	Understand and configure the Sales Cloud lead-to-cash process for customer projects.
593	110	title	\N	Agile Project Management with Scrum
594	110	description	\N	Run Salesforce projects with Scrum: roles, ceremonies, backlog and estimation.
595	110	categoryId	\N	4
596	110	numberOfDays	\N	2.0
597	110	deliveryModeId	\N	1
598	110	levelId	\N	1
599	110	providerTypeId	\N	2
600	110	maxParticipants	\N	20
601	110	outline	\N	A practical introduction to Scrum applied to CRM implementation projects.\n- Scrum roles and ceremonies\n- User stories and backlog\n- Estimation and sprint planning
602	110	outcomes	\N	Organise a project in sprints, write user stories and facilitate Scrum ceremonies.
603	110	targetRoleIds	\N	5,6,7,8
604	110	competencies	\N	2:1,5:1
605	110	trainerIds	\N	
606	110	moduleCount	\N	2
607	110	lessonCount	\N	5
608	110	structure	\N	Scrum Framework (Agile values and the Scrum framework [THEORY, 90min], Roles: Product Owner, Scrum Master, team [THEORY, 60min]) | Backlog and Planning (Writing good user stories [EXERCISE, 90min], Estimation with planning poker [PRACTICE, 60min], Sprint simulation [CASE_STUDY, 150min])
609	111	trainerIds		8
610	112	trainerIds	8	13,8
611	113	title	\N	Einstein AI & Data Cloud Fundamentals
612	113	description	\N	Discover Salesforce AI and Data Cloud use cases and how to position them with customers.
613	113	categoryId	\N	5
614	113	numberOfDays	\N	1.0
615	113	deliveryModeId	\N	2
616	113	levelId	\N	2
617	113	providerTypeId	\N	2
618	113	maxParticipants	\N	30
619	113	outline	\N	An overview of the Salesforce AI offer for consultants and pre-sales.\n- Data Cloud concepts\n- Einstein and generative AI\n- Responsible AI
620	113	outcomes	\N	Explain Data Cloud and Einstein AI use cases and identify AI opportunities in a project.
621	113	targetRoleIds	\N	6,7,8,9
622	113	competencies	\N	3:2,4:1
623	113	trainerIds	\N	
624	113	moduleCount	\N	2
625	113	lessonCount	\N	4
779	140	lastName	\N	Luc
780	140	email	\N	luc@gmail.com
781	140	phone	\N	+230 435678
782	140	countryId	\N	2
626	113	structure	\N	Data Cloud (Data Cloud concepts: ingestion, harmonisation, segments [THEORY, 90min], Demo: unifying customer profiles [VIDEO, 45min]) | Einstein and Generative AI (Predictive and generative AI in Salesforce [THEORY, 60min], Responsible AI and the trust layer [CASE_STUDY, 60min])
627	114	trainerIds		10
628	115	trainerIds	10	10,11
629	116	title	\N	GDPR & Data Privacy Essentials
630	116	description	\N	Understand GDPR obligations when handling customer data in CRM projects.
631	116	categoryId	\N	6
632	116	numberOfDays	\N	0.5
633	116	deliveryModeId	\N	4
634	116	levelId	\N	1
635	116	providerTypeId	\N	2
636	116	outline	\N	Short e-learning on personal data protection.\n- GDPR principles\n- Data subject rights
637	116	outcomes	\N	Apply the main GDPR principles in a Salesforce project.
638	116	targetRoleIds	\N	16
639	116	competencies	\N	1:1
640	116	trainerIds	\N	
641	116	moduleCount	\N	1
642	116	lessonCount	\N	2
643	116	structure	\N	GDPR Basics (GDPR principles and legal bases [THEORY, 60min], Data subject rights in Salesforce [VIDEO, 30min])
644	117	trainerIds		9
645	118	title	\N	Leading High-Performing Teams
646	118	description	\N	Develop the leadership skills needed to manage consulting teams.
647	118	categoryId	\N	3
648	118	numberOfDays	\N	1.0
649	118	deliveryModeId	\N	1
650	118	levelId	\N	3
651	118	providerTypeId	\N	2
652	118	maxParticipants	\N	12
653	118	outline	\N	For senior consultants and managers who lead project teams.\n- Leadership styles\n- Feedback and difficult conversations
654	118	outcomes	\N	Adapt a leadership style, give constructive feedback and manage conflicts.
655	118	targetRoleIds	\N	10,11,9
656	118	competencies	\N	2:3
657	118	trainerIds	\N	
658	118	moduleCount	\N	1
659	118	lessonCount	\N	1
660	118	structure	\N	Leadership Styles (Situational leadership [THEORY, 90min])
661	119	lessonCount	1	2
662	119	structure	Leadership Styles (Situational leadership [THEORY, 90min])	Leadership Styles (Situational leadership [THEORY, 90min], Feedback role-play [PRACTICE, 90min])
663	120	title	\N	Salesforce Integration Patterns
664	120	description	\N	Design integrations between Salesforce and external systems with REST APIs and events.
665	120	categoryId	\N	2
666	120	numberOfDays	\N	2.0
667	120	deliveryModeId	\N	2
668	120	levelId	\N	3
669	120	providerTypeId	\N	1
670	120	maxParticipants	\N	15
671	120	outline	\N	Integration architecture for experienced developers.\n- REST and Bulk APIs\n- OAuth 2.0 flows\n- Platform Events
672	120	outcomes	\N	Choose the right integration pattern and secure it with OAuth 2.0.
673	120	targetRoleIds	\N	6,7,8
674	120	competencies	\N	4:2,6:3
675	120	trainerIds	\N	
676	120	moduleCount	\N	2
677	120	lessonCount	\N	3
678	120	structure	\N	APIs and Security (REST API and SOQL queries [THEORY, 90min], OAuth 2.0: authorization code and client credentials [PRACTICE, 120min]) | Event-Driven Integration (Platform Events and Change Data Capture [THEORY, 90min])
679	121	name	\N	Salesforce Consultant Onboarding
680	121	description	\N	The first path for every new consultant.
681	121	structure	\N	Foundations (Salesforce Administrator Essentials, Sales Cloud for Consultants) | Going Technical (Apex & Lightning Web Components)
682	122	description	The first path for every new consultant.	The first path for every new consultant: administration, sales process, then development.
683	123	name	\N	Project Leadership Path
684	123	description	\N	Agile methods and AI awareness for future project leads.
685	123	structure	\N	Agile Delivery (Agile Project Management with Scrum) | Innovation (Einstein AI & Data Cloud Fundamentals)
686	124	name	\N	AI & Data Track
687	124	description	\N	For consultants who want to position Salesforce AI and Data Cloud with customers.
688	124	structure	\N	Discover AI (Einstein AI & Data Cloud Fundamentals)
689	125	structure	Discover AI (Einstein AI & Data Cloud Fundamentals)	Discover AI (Einstein AI & Data Cloud Fundamentals) | Business Context (Sales Cloud for Consultants)
690	126	trainingId	\N	4
691	126	startDate	\N	2026-09-25
692	126	endDate	\N	2026-09-26
693	126	deliveryModeId	\N	1
694	126	maxParticipants	\N	20
695	126	countryId	\N	2
696	126	roomId	\N	1
697	126	trainerIds	\N	8
698	127	trainingId	\N	1
699	127	startDate	\N	2026-10-15
700	127	endDate	\N	2026-10-16
701	127	deliveryModeId	\N	1
702	127	maxParticipants	\N	18
703	127	countryId	\N	2
704	127	roomId	\N	1
705	127	trainerIds	\N	6
706	128	trainingId	\N	5
707	128	startDate	\N	2026-10-30
708	128	endDate	\N	2026-10-30
709	128	deliveryModeId	\N	2
710	128	maxParticipants	\N	30
711	128	meetingLink	\N	https://zoom.us/j/7700112233
712	128	trainerIds	\N	11
713	129	startDate	2026-10-30	2026-11-07
714	129	endDate	2026-10-30	2026-11-07
715	130	trainingId	\N	2
716	130	startDate	\N	2026-11-03
717	130	endDate	\N	2026-11-05
718	130	deliveryModeId	\N	3
719	130	maxParticipants	\N	15
720	130	meetingLink	\N	https://meet.google.com/spoon-apex-lwc
721	130	countryId	\N	1
722	130	roomId	\N	3
723	130	trainerIds	\N	1,7
724	131	maxParticipants	15	14
725	132	trainingId	\N	3
726	132	startDate	\N	2026-11-11
727	132	endDate	\N	2026-11-12
728	132	deliveryModeId	\N	2
729	132	maxParticipants	\N	25
730	132	meetingLink	\N	https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud
731	132	trainerIds	\N	
732	133	trainingId	\N	5
733	133	startDate	\N	2026-11-14
734	133	endDate	\N	2026-11-14
735	133	deliveryModeId	\N	2
736	133	maxParticipants	\N	30
737	133	meetingLink	\N	https://zoom.us/j/7712345678
738	133	trainerIds	\N	10
739	134	trainingId	\N	1
740	134	startDate	\N	2026-11-16
741	134	endDate	\N	2026-11-17
742	134	deliveryModeId	\N	1
743	134	maxParticipants	\N	20
744	134	countryId	\N	1
745	134	roomId	\N	3
746	134	trainerIds	\N	6
747	135	startDate	2026-11-16	2026-11-18
748	135	endDate	2026-11-17	2026-11-19
749	136	trainingId	\N	4
750	136	startDate	\N	2026-11-25
751	136	endDate	\N	2026-11-26
752	136	deliveryModeId	\N	1
753	136	maxParticipants	\N	20
754	136	countryId	\N	2
755	136	roomId	\N	2
756	136	trainerIds	\N	13,8
757	137	trainingId	\N	3
758	137	startDate	\N	2026-12-04
759	137	endDate	\N	2026-12-05
760	137	deliveryModeId	\N	2
761	137	maxParticipants	\N	25
762	137	meetingLink	\N	https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud-2
763	137	trainerIds	\N	
783	140	companyId	\N	4
784	140	specialty	\N	test
787	143	trainerIds	1,7	7
788	144	trainerIds	7	11,7
789	145	phone	+261 34 20 456 78	+261 32 9444304
790	146	phone	+230 211 5500	+230 4355676
793	149	title	\N	Salesforce Flow: Automate Business Processes
794	149	description	\N	Build automated business processes in Salesforce with Flow Builder, without writing code.
795	149	categoryId	\N	2
796	149	numberOfDays	\N	1
797	149	deliveryModeId	\N	1
798	149	levelId	\N	2
799	149	providerTypeId	\N	1
800	149	maxParticipants	\N	15
801	149	outline	\N	One day to automate business processes with Flow Builder.\n- Types of flows and when to use them\n- Record-triggered flows\n- Screen flows for guided processes\n- Testing, debugging and best practices
802	149	outcomes	\N	Design, build and test record-triggered and screen flows that automate a customer business process.
803	149	targetRoleIds	\N	4,5
804	149	competencies	\N	
805	149	trainerIds	\N	
806	149	moduleCount	\N	1
807	149	lessonCount	\N	2
808	149	structure	\N	Flow Fundamentals (Introduction to Flow Builder and flow types [THEORY, 45min, Flow_Fundamentals.pdf], Variables, resources and decisions [THEORY, 30min])
764	138	firstName	\N	Luce
419	81	firstName	\N	Kevin
420	81	lastName	\N	Lebon
421	81	email	\N	kevin.lebon@spoon-lms.com
422	81	phone	\N	+230 582345234567
423	81	countryId	\N	2
424	81	specialty	\N	QA Engineer
425	81	salesforceEmployeeId	\N	005WU00001Aa74kYAB
765	138	lastName	\N	Smith
766	138	email	\N	luce@gmail.com
767	138	phone	\N	+230 000000000
768	138	countryId	\N	2
769	138	companyId	\N	4
770	138	specialty	\N	training
771	139	firstName	\N	Jacuqe
772	139	lastName	\N	Smith
773	139	email	\N	jauqe@gmail.com
774	139	phone	\N	+230 33333333
775	139	countryId	\N	2
776	139	companyId	\N	4
777	139	specialty	\N	trainng
785	141	trainerIds		8
786	142	trainerIds	8	7,8
791	147	phone	+261 20 22 345 99	+261 32 93 444 99
792	148	address	Lot II M 85, Antsakaviro, Antananarivo	Lot II M 92 Ivato
809	150	numberOfQuestions	\N	5
810	150	durationMinutes	\N	8
811	150	questions	\N	1. Which type of flow is launched when a user clicks a button or opens a page, typically used for guided forms and onboarding wizards? [Autolaunched flow | Screen flow* | Record-triggered flow | Scheduled flow]\n2. What is the primary use case for a before-save record-triggered flow ("Fast Field Updates")? [Sending automated email alerts and creating tasks | Updating related records on parent or child objects | Executing Apex code and calling external APIs | Updating fields on the record that triggered the flow before it is saved*]\n3. According to Salesforce Flow best practices, how should database elements such as Get Records or Update Records be handled around loops? [Never place them inside a loop; collect the data first, then update it once* | Always place an Update Records element inside the loop to commit changes immediately | Place Get Records inside the loop, but keep Update Records outside | Include them inside the loop only if the collection contains fewer than 200 items]\n4. Which flow element is specifically designed to set or modify the value of a variable, such as a counter or a status? [Decision | Get Records | Assignment* | Create Records]\n5. Which legacy Salesforce automation tools are replaced by Flow Builder and are no longer recommended for new automation? [Validation Rules and Auto-Response Rules | Workflow Rules and Process Builder* | Apex Triggers and Batch Apex | Approval Processes and Escalation Rules]
451	86	firstName	\N	jean
452	86	lastName	\N	claude
453	86	email	\N	jean.claude@spoon-lms.com
454	86	phone	\N	+261 341234567
455	86	countryId	\N	1
456	86	specialty	\N	senior salesforce developper
457	86	salesforceEmployeeId	\N	005WU00001AjYNRYA3
\.


--
-- Data for Name: admin_action_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.admin_action_history (id, admin_id, action_type_id, entity_name, entity_id, action_date) FROM stdin;
87	1	1	COMPANY	1	2026-07-07 11:29:32.712937+03
88	1	1	COMPANY	2	2026-07-12 11:29:32.712937+03
89	1	1	COMPANY	3	2026-07-17 11:29:32.712937+03
90	1	1	COMPANY	4	2026-07-27 11:29:32.712937+03
91	1	2	COMPANY	1	2026-09-05 11:29:32.712937+03
92	1	2	COMPANY	4	2026-09-25 11:29:32.712937+03
93	1	1	TRAINER	8	2026-07-09 11:29:32.712937+03
94	1	1	TRAINER	9	2026-07-10 11:29:32.712937+03
95	1	1	TRAINER	10	2026-07-14 11:29:32.712937+03
96	1	1	TRAINER	11	2026-07-15 11:29:32.712937+03
97	1	1	TRAINER	12	2026-07-19 11:29:32.712937+03
98	1	1	TRAINER	13	2026-07-29 11:29:32.712937+03
99	1	2	TRAINER	9	2026-09-15 11:29:32.712937+03
100	1	1	TRAINING	1	2026-07-27 11:29:32.712937+03
101	1	2	TRAINING	1	2026-07-31 11:29:32.712937+03
102	1	2	TRAINING	1	2026-08-02 11:29:32.712937+03
103	1	2	TRAINING	1	2026-08-03 11:29:32.712937+03
104	1	1	TRAINING	2	2026-08-06 11:29:32.712937+03
105	1	2	TRAINING	2	2026-08-09 11:29:32.712937+03
106	1	2	TRAINING	2	2026-08-10 11:29:32.712937+03
107	1	2	TRAINING	2	2026-09-05 11:29:32.712937+03
108	1	1	TRAINING	3	2026-08-11 11:29:32.712937+03
109	1	2	TRAINING	3	2026-08-12 11:29:32.712937+03
110	1	1	TRAINING	4	2026-08-16 11:29:32.712937+03
111	1	2	TRAINING	4	2026-08-19 11:29:32.712937+03
112	1	2	TRAINING	4	2026-08-20 11:29:32.712937+03
113	1	1	TRAINING	5	2026-08-21 11:29:32.712937+03
114	1	2	TRAINING	5	2026-08-24 11:29:32.712937+03
115	1	2	TRAINING	5	2026-08-25 11:29:32.712937+03
116	1	1	TRAINING	6	2026-07-17 11:29:32.712937+03
117	1	2	TRAINING	6	2026-07-20 11:29:32.712937+03
118	1	1	TRAINING	7	2026-10-29 11:29:32.712937+03
119	1	2	TRAINING	7	2026-10-30 11:29:32.712937+03
120	1	1	TRAINING	8	2026-11-02 11:29:32.712937+03
121	1	1	LEARNING_PATH	1	2026-08-16 11:29:32.712937+03
122	1	2	LEARNING_PATH	1	2026-09-15 11:29:32.712937+03
123	1	1	LEARNING_PATH	2	2026-08-31 11:29:32.712937+03
124	1	1	LEARNING_PATH	3	2026-10-25 11:29:32.712937+03
125	1	2	LEARNING_PATH	3	2026-10-26 11:29:32.712937+03
126	1	1	TRAINING_SESSION	1	2026-09-10 11:29:32.712937+03
127	1	1	TRAINING_SESSION	2	2026-09-25 11:29:32.712937+03
128	1	1	TRAINING_SESSION	3	2026-09-30 11:29:32.712937+03
129	1	2	TRAINING_SESSION	3	2026-10-08 11:29:32.712937+03
130	1	1	TRAINING_SESSION	4	2026-10-05 11:29:32.712937+03
131	1	2	TRAINING_SESSION	4	2026-10-10 11:29:32.712937+03
132	1	1	TRAINING_SESSION	5	2026-10-15 11:29:32.712937+03
133	1	1	TRAINING_SESSION	6	2026-10-17 11:29:32.712937+03
134	1	1	TRAINING_SESSION	7	2026-10-20 11:29:32.712937+03
135	1	2	TRAINING_SESSION	7	2026-10-21 11:29:32.712937+03
136	1	1	TRAINING_SESSION	8	2026-10-23 11:29:32.712937+03
137	1	1	TRAINING_SESSION	9	2026-11-01 11:29:32.712937+03
138	1	1	TRAINER	14	2026-11-04 11:50:38.840176+03
139	1	1	TRAINER	15	2026-11-04 11:51:18.442129+03
140	1	1	TRAINER	16	2026-11-04 11:51:47.394902+03
141	1	2	TRAINING	8	2026-11-10 11:21:17.314452+03
142	1	2	TRAINING	8	2026-11-10 11:21:42.61539+03
143	1	2	TRAINING	2	2026-11-10 11:32:32.669762+03
144	1	2	TRAINING	2	2026-11-10 11:32:36.338216+03
145	1	2	COMPANY	3	2026-11-10 11:35:14.614849+03
146	1	2	COMPANY	4	2026-11-10 11:35:47.443081+03
147	1	2	COMPANY	1	2026-11-10 11:36:36.735527+03
148	1	2	COMPANY	1	2026-11-10 11:36:57.730297+03
149	1	1	TRAINING	9	2026-11-10 12:01:05.413909+03
150	1	1	QUIZ	1	2026-11-10 13:33:26.464525+03
81	1	1	TRAINER	6	2026-10-21 16:44:28.930974+03
86	1	1	TRAINER	7	2026-10-29 10:07:19.559865+03
\.


--
-- Data for Name: answer; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.answer (id, question_id, text, is_correct, "position") FROM stdin;
1	1	Autolaunched flow	f	1
2	1	Screen flow	t	2
3	1	Record-triggered flow	f	3
4	1	Scheduled flow	f	4
5	2	Sending automated email alerts and creating tasks	f	1
6	2	Updating related records on parent or child objects	f	2
7	2	Executing Apex code and calling external APIs	f	3
8	2	Updating fields on the record that triggered the flow before it is saved	t	4
9	3	Never place them inside a loop; collect the data first, then update it once	t	1
10	3	Always place an Update Records element inside the loop to commit changes immediately	f	2
11	3	Place Get Records inside the loop, but keep Update Records outside	f	3
12	3	Include them inside the loop only if the collection contains fewer than 200 items	f	4
13	4	Decision	f	1
14	4	Get Records	f	2
15	4	Assignment	t	3
16	4	Create Records	f	4
17	5	Validation Rules and Auto-Response Rules	f	1
18	5	Workflow Rules and Process Builder	t	2
19	5	Apex Triggers and Batch Apex	f	3
20	5	Approval Processes and Escalation Rules	f	4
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
2	Ocean Digital Ltd	hello@oceandigital.mu	+230 404 1200	Cybercity, Ebene	2	Mauritian consultancy delivering data and AI training for the Indian Ocean region.	2026-07-12 11:29:32.712937+03	2026-07-12 11:29:32.712937+03
3	Antsiva Formation	contact@antsiva-formation.mg	+261 32 9444304	Analakely, Antananarivo	1	Malagasy training centre for digital marketing and CRM tools.	2026-07-17 11:29:32.712937+03	2026-11-10 11:35:14.58362+03
4	Indian Ocean Training Co	info@iotc-training.mu	+230 4355676	Royal Street, Port Louis	2	Management, leadership and soft-skills training provider for Mauritian companies.	2026-07-27 11:29:32.712937+03	2026-11-10 11:35:47.425598+03
1	Tech Madagascar SARL	contact@techmada.mg	+261 32 93 444 99	Lot II M 92 Ivato	1	Technology training partner in Madagascar, specialised in agile methods and data compliance.	2026-07-07 11:29:32.712937+03	2026-11-10 11:36:57.717914+03
\.


--
-- Data for Name: company_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.company_status_history (id, company_id, activation_status_id, admin_id, changed_at, comment) FROM stdin;
1	1	1	1	2026-07-07 11:29:32.712937+03	\N
2	2	1	1	2026-07-12 11:29:32.712937+03	\N
3	3	1	1	2026-07-17 11:29:32.712937+03	\N
4	4	1	1	2026-07-27 11:29:32.712937+03	\N
5	3	2	1	2026-10-20 11:29:32.712937+03	\N
6	4	2	1	2026-11-10 11:34:36.689025+03	\N
7	4	1	1	2026-11-10 11:34:42.64978+03	\N
8	1	2	1	2026-11-10 11:36:14.762387+03	\N
9	1	1	1	2026-11-10 11:36:18.774282+03	\N
\.


--
-- Data for Name: company_tax_id; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.company_tax_id (id, company_id, tax_id_type_id, value) FROM stdin;
3	2	3	C15123456
4	2	4	27123456
9	3	1	4002345678
10	3	2	85591112016002345
11	4	3	C18098765
12	4	4	27654321
15	1	1	3001234567
16	1	2	62011112015001234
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
1	Salesforce Consultant Onboarding	The first path for every new consultant: administration, sales process, then development.	2026-08-16 11:29:32.712937+03	2026-09-15 11:29:32.712937+03
2	Project Leadership Path	Agile methods and AI awareness for future project leads.	2026-08-31 11:29:32.712937+03	2026-08-31 11:29:32.712937+03
3	AI & Data Track	For consultants who want to position Salesforce AI and Data Cloud with customers.	2026-10-25 11:29:32.712937+03	2026-10-26 11:29:32.712937+03
\.


--
-- Data for Name: learning_path_section; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.learning_path_section (id, learning_path_id, title, "position", created_at, updated_at) FROM stdin;
1	1	Foundations	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
2	1	Going Technical	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
3	2	Agile Delivery	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
4	2	Innovation	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
5	3	Discover AI	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
6	3	Business Context	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
\.


--
-- Data for Name: learning_path_section_training; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.learning_path_section_training (learning_path_section_id, training_id, "position") FROM stdin;
1	1	1
1	3	2
2	2	1
3	4	1
4	5	1
5	5	1
6	3	1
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
1	1	1	1	2026-08-16 11:29:32.712937+03	\N
2	1	2	1	2026-08-17 11:29:32.712937+03	\N
3	2	1	1	2026-08-31 11:29:32.712937+03	\N
4	2	2	1	2026-09-01 11:29:32.712937+03	\N
5	2	3	1	2026-10-05 11:29:32.712937+03	\N
6	2	2	1	2026-10-10 11:29:32.712937+03	\N
7	3	1	1	2026-10-25 11:29:32.712937+03	\N
\.


--
-- Data for Name: lesson; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.lesson (id, module_id, title, "position", lesson_type_id, duration_minutes, created_at, updated_at) FROM stdin;
1	1	Navigating Setup and company settings	1	1	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
2	1	Creating users, profiles and roles	2	2	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
3	2	Sharing model: OWD, roles and sharing rules	1	1	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
4	2	Custom objects, fields and relationships	2	2	120	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
5	3	Validation rules and formulas	1	4	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
6	3	Building a record-triggered Flow	2	3	120	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
7	4	Apex syntax, classes and collections	1	1	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
8	4	SOQL, DML and governor limits	2	2	120	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
9	4	Triggers and the trigger handler pattern	3	2	120	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
10	5	Writing unit tests and test data	1	4	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
11	5	Deploying with the Salesforce CLI	2	1	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
12	6	LWC structure, data binding and events	1	1	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
13	6	Building a component with Apex data	2	3	150	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
14	7	Leads, conversion and assignment rules	1	1	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
15	7	Opportunities, stages and products	2	2	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
16	8	Collaborative forecasts	1	1	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
17	8	Reports and dashboards for sales managers	2	4	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
18	9	Running a discovery workshop	1	3	120	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
19	10	Agile values and the Scrum framework	1	1	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
20	10	Roles: Product Owner, Scrum Master, team	2	1	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
21	11	Writing good user stories	1	4	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
22	11	Estimation with planning poker	2	2	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
23	11	Sprint simulation	3	3	150	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
24	12	Data Cloud concepts: ingestion, harmonisation, segments	1	1	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
25	12	Demo: unifying customer profiles	2	5	45	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
26	13	Predictive and generative AI in Salesforce	1	1	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
27	13	Responsible AI and the trust layer	2	3	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
28	14	GDPR principles and legal bases	1	1	60	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
29	14	Data subject rights in Salesforce	2	5	30	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
30	15	Situational leadership	1	1	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
31	15	Feedback role-play	2	2	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
32	16	REST API and SOQL queries	1	1	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
33	16	OAuth 2.0: authorization code and client credentials	2	2	120	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
34	17	Platform Events and Change Data Capture	1	1	90	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
35	18	Introduction to Flow Builder and flow types	1	1	45	2026-11-10 12:01:05.38563+03	2026-11-10 12:01:05.38563+03
36	18	Variables, resources and decisions	2	1	30	2026-11-10 12:01:05.395197+03	2026-11-10 12:01:05.395197+03
\.


--
-- Data for Name: lesson_attachment; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.lesson_attachment (id, lesson_id, attachment_type_id, file_url, file_extension, external_link, name, "position", created_at) FROM stdin;
1	1	2	\N	\N	https://trailhead.salesforce.com/content/learn/trails/force_com_admin_beginner	Trailhead - Admin Beginner	1	2026-11-04 11:29:32.712937+03
2	35	1	/files/25f1310b-1fa9-4525-a07e-b9f9983ae156.pdf	PDF	\N	Flow_Fundamentals.pdf	1	2026-11-10 12:01:05.395197+03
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
1	1	Org Setup and Users	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
2	1	Security and Data Model	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
3	1	Automation	3	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
4	2	Apex Fundamentals	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
5	2	Testing and Deployment	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
6	2	Lightning Web Components	3	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
7	3	Lead to Opportunity	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
8	3	Forecasting and Reporting	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
9	3	Customer Discovery	3	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
10	4	Scrum Framework	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
11	4	Backlog and Planning	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
12	5	Data Cloud	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
13	5	Einstein and Generative AI	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
14	6	GDPR Basics	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
15	7	Leadership Styles	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
16	8	APIs and Security	1	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
17	8	Event-Driven Integration	2	2026-11-04 11:29:32.712937+03	2026-11-04 11:29:32.712937+03
18	9	Flow Fundamentals	1	2026-11-10 12:01:05.38563+03	2026-11-10 12:01:05.38563+03
\.


--
-- Data for Name: question; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.question (id, quiz_id, statement, "position") FROM stdin;
1	1	Which type of flow is launched when a user clicks a button or opens a page, typically used for guided forms and onboarding wizards?	1
2	1	What is the primary use case for a before-save record-triggered flow ("Fast Field Updates")?	2
3	1	According to Salesforce Flow best practices, how should database elements such as Get Records or Update Records be handled around loops?	3
4	1	Which flow element is specifically designed to set or modify the value of a variable, such as a counter or a status?	4
5	1	Which legacy Salesforce automation tools are replaced by Flow Builder and are no longer recommended for new automation?	5
\.


--
-- Data for Name: quiz; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.quiz (id, training_id, number_of_questions, duration_minutes, generated_at, created_at, updated_at) FROM stdin;
1	9	5	8	2026-11-10 13:33:26.417159+03	2026-11-10 13:33:26.420684+03	2026-11-10 13:33:26.420684+03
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
1	1	2	1	2026-11-10 13:33:26.456999+03	\N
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
1	8
2	6
3	11
4	1
4	7
6	10
7	6
8	8
8	13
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
6	1	Kevin	Lebon	kevin.lebon@spoon-lms.com	+230 582345234567	2	QA Engineer	\N	005WU00001Aa74kYAB	2026-10-21 16:44:28.907546+03	2026-10-21 16:44:28.907546+03
7	1	jean	claude	jean.claude@spoon-lms.com	+261 341234567	1	senior salesforce developper	\N	005WU00001AjYNRYA3	2026-10-29 10:07:19.543209+03	2026-10-29 10:07:19.543209+03
8	2	Hery	Andriamanana	hery.andriamanana@techmada.mg	+261 34 05 123 45	1	Agile & Scrum Coaching	1	\N	2026-07-09 11:29:32.712937+03	2026-07-09 11:29:32.712937+03
10	2	Arvind	Ramgoolam	arvind.ramgoolam@oceandigital.mu	+230 5744 1122	2	Data Cloud & AI	2	\N	2026-07-14 11:29:32.712937+03	2026-07-14 11:29:32.712937+03
11	2	Nadia	Jhurry	nadia.jhurry@oceandigital.mu	+230 5791 2233	2	Analytics & Dashboards	2	\N	2026-07-15 11:29:32.712937+03	2026-07-15 11:29:32.712937+03
12	2	Tiana	Rakotondrabe	tiana.rakotondrabe@antsiva-formation.mg	+261 32 07 654 32	1	Digital Marketing & CRM	3	\N	2026-07-19 11:29:32.712937+03	2026-07-19 11:29:32.712937+03
13	2	Sophie	Lagesse	sophie.lagesse@iotc-training.mu	+230 5789 3344	2	Leadership & Team Management	4	\N	2026-07-29 11:29:32.712937+03	2026-07-29 11:29:32.712937+03
9	2	Voahangy	Rasoanaivo	voahangy.rasoanaivo@techmada.mg	+261 33 11 456 78	1	Data Privacy & GDPR Compliance	1	\N	2026-07-10 11:29:32.712937+03	2026-09-15 11:29:32.712937+03
14	2	Luce	Smith	luce@gmail.com	+230 000000000	2	training	4	\N	2026-11-04 11:50:38.819176+03	2026-11-04 11:50:38.819176+03
15	2	Jacuqe	Smith	jauqe@gmail.com	+230 33333333	2	trainng	4	\N	2026-11-04 11:51:18.442129+03	2026-11-04 11:51:18.442129+03
16	2	Luc	Luc	luc@gmail.com	+230 435678	2	test	4	\N	2026-11-04 11:51:47.394902+03	2026-11-04 11:51:47.394902+03
\.


--
-- Data for Name: trainer_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.trainer_status_history (id, trainer_id, activation_status_id, admin_id, changed_at, comment) FROM stdin;
1	1	1	\N	2026-09-28 21:41:55.805029+03	\N
11	6	1	1	2026-10-21 16:44:28.958278+03	\N
12	7	1	1	2026-10-29 10:07:19.584453+03	\N
13	8	1	1	2026-07-09 11:29:32.712937+03	\N
14	9	1	1	2026-07-10 11:29:32.712937+03	\N
15	10	1	1	2026-07-14 11:29:32.712937+03	\N
16	11	1	1	2026-07-15 11:29:32.712937+03	\N
17	12	1	1	2026-07-19 11:29:32.712937+03	\N
18	13	1	1	2026-07-29 11:29:32.712937+03	\N
19	12	2	1	2026-10-20 11:29:32.712937+03	\N
20	14	1	1	2026-11-04 11:50:38.871188+03	\N
21	15	1	1	2026-11-04 11:51:18.442129+03	\N
22	16	1	1	2026-11-04 11:51:47.407341+03	\N
23	8	2	1	2026-11-05 09:12:59.051452+03	\N
24	8	1	1	2026-11-05 09:13:10.311778+03	\N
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
3	Sales Cloud for Consultants	Understand and configure the Sales Cloud lead-to-cash process for customer projects.	1	1.5	2	2	1	25	The Sales Cloud features most often requested by customers, seen from a consultant point of view.\n- Leads, accounts and opportunities\n- Forecasts and reports\n- Running a discovery workshop	Map a customer sales process to Sales Cloud and lead a discovery workshop.	2026-08-11 11:29:32.712937+03	2026-08-12 11:29:32.712937+03
1	Salesforce Administrator Essentials	Configure and manage a Salesforce org: users, security, data model and automation.	2	2.0	1	1	1	20	Two days to become autonomous on the daily administration of a Salesforce org.\n- Org setup and users\n- Security and sharing model\n- Objects, fields and relationships\n- Flows and validation rules	Configure an org, manage users and security, build a data model and automate processes with Flow.	2026-07-27 11:29:32.712937+03	2026-08-03 11:29:32.712937+03
2	Apex & Lightning Web Components	Develop on the Salesforce platform with Apex, SOQL and Lightning Web Components.	2	3.0	3	2	1	16	Hands-on development training for consultants who already know Salesforce administration.\n- Apex classes, triggers and tests\n- SOQL and governor limits\n- Lightning Web Components	Write tested Apex code, respect governor limits and build Lightning Web Components.	2026-08-06 11:29:32.712937+03	2026-09-05 11:29:32.712937+03
4	Agile Project Management with Scrum	Run Salesforce projects with Scrum: roles, ceremonies, backlog and estimation.	4	2.0	1	1	2	20	A practical introduction to Scrum applied to CRM implementation projects.\n- Scrum roles and ceremonies\n- User stories and backlog\n- Estimation and sprint planning	Organise a project in sprints, write user stories and facilitate Scrum ceremonies.	2026-08-16 11:29:32.712937+03	2026-08-20 11:29:32.712937+03
5	Einstein AI & Data Cloud Fundamentals	Discover Salesforce AI and Data Cloud use cases and how to position them with customers.	5	1.0	2	2	2	30	An overview of the Salesforce AI offer for consultants and pre-sales.\n- Data Cloud concepts\n- Einstein and generative AI\n- Responsible AI	Explain Data Cloud and Einstein AI use cases and identify AI opportunities in a project.	2026-08-21 11:29:32.712937+03	2026-08-25 11:29:32.712937+03
6	GDPR & Data Privacy Essentials	Understand GDPR obligations when handling customer data in CRM projects.	6	0.5	4	1	2	\N	Short e-learning on personal data protection.\n- GDPR principles\n- Data subject rights	Apply the main GDPR principles in a Salesforce project.	2026-07-17 11:29:32.712937+03	2026-07-20 11:29:32.712937+03
7	Leading High-Performing Teams	Develop the leadership skills needed to manage consulting teams.	3	1.0	1	3	2	12	For senior consultants and managers who lead project teams.\n- Leadership styles\n- Feedback and difficult conversations	Adapt a leadership style, give constructive feedback and manage conflicts.	2026-10-29 11:29:32.712937+03	2026-10-30 11:29:32.712937+03
8	Salesforce Integration Patterns	Design integrations between Salesforce and external systems with REST APIs and events.	2	2.0	2	3	1	15	Integration architecture for experienced developers.\n- REST and Bulk APIs\n- OAuth 2.0 flows\n- Platform Events	Choose the right integration pattern and secure it with OAuth 2.0.	2026-11-02 11:29:32.712937+03	2026-11-02 11:29:32.712937+03
9	Salesforce Flow: Automate Business Processes	Build automated business processes in Salesforce with Flow Builder, without writing code.	2	1.0	1	2	1	15	One day to automate business processes with Flow Builder.\n- Types of flows and when to use them\n- Record-triggered flows\n- Screen flows for guided processes\n- Testing, debugging and best practices	Design, build and test record-triggered and screen flows that automate a customer business process.	2026-11-10 12:01:05.36682+03	2026-11-10 12:01:05.36682+03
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
1	1	1
2	6	2
3	1	2
4	5	1
4	2	1
5	3	2
5	4	1
6	1	1
7	2	3
8	6	3
8	4	2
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
1	4	2026-09-25	2026-09-26	2026-09-10 11:29:32.712937+03	2026-09-10 11:29:32.712937+03	1	20	\N	2	1
2	1	2026-10-15	2026-10-16	2026-09-25 11:29:32.712937+03	2026-09-25 11:29:32.712937+03	1	18	\N	2	1
3	5	2026-11-07	2026-11-07	2026-09-30 11:29:32.712937+03	2026-10-08 11:29:32.712937+03	2	30	https://zoom.us/j/7700112233	\N	\N
4	2	2026-11-03	2026-11-05	2026-10-05 11:29:32.712937+03	2026-10-10 11:29:32.712937+03	3	14	https://meet.google.com/spoon-apex-lwc	1	3
5	3	2026-11-11	2026-11-12	2026-10-15 11:29:32.712937+03	2026-10-15 11:29:32.712937+03	2	25	https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud	\N	\N
6	5	2026-11-14	2026-11-14	2026-10-17 11:29:32.712937+03	2026-10-17 11:29:32.712937+03	2	30	https://zoom.us/j/7712345678	\N	\N
7	1	2026-11-18	2026-11-19	2026-10-20 11:29:32.712937+03	2026-10-21 11:29:32.712937+03	1	20	\N	1	3
8	4	2026-11-25	2026-11-26	2026-10-23 11:29:32.712937+03	2026-10-23 11:29:32.712937+03	1	20	\N	2	2
9	3	2026-12-04	2026-12-05	2026-11-01 11:29:32.712937+03	2026-11-01 11:29:32.712937+03	2	25	https://teams.microsoft.com/l/meetup-join/spoon-sales-cloud-2	\N	\N
\.


--
-- Data for Name: training_session_status_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_session_status_history (id, training_session_id, session_status_id, admin_id, changed_at, comment) FROM stdin;
1	1	1	1	2026-09-10 11:29:32.712937+03	\N
2	1	2	\N	2026-09-25 00:05:00+03	Automatic update (dates)
3	1	3	\N	2026-09-27 00:05:00+03	Automatic update (dates)
4	2	1	1	2026-09-25 11:29:32.712937+03	\N
5	2	2	\N	2026-10-15 00:05:00+03	Automatic update (dates)
6	2	3	\N	2026-10-17 00:05:00+03	Automatic update (dates)
7	3	1	1	2026-09-30 11:29:32.712937+03	\N
8	3	4	1	2026-10-07 11:29:32.712937+03	Not enough participants registered
9	3	1	1	2026-10-08 11:29:32.712937+03	\N
10	4	1	1	2026-10-05 11:29:32.712937+03	\N
11	4	2	\N	2026-11-03 00:05:00+03	Automatic update (dates)
12	5	1	1	2026-10-15 11:29:32.712937+03	\N
13	6	1	1	2026-10-17 11:29:32.712937+03	\N
14	6	4	1	2026-10-29 11:29:32.712937+03	Trainer unavailable on this date, to be rescheduled next month
15	7	1	1	2026-10-20 11:29:32.712937+03	\N
16	8	1	1	2026-10-23 11:29:32.712937+03	\N
17	9	1	1	2026-11-01 11:29:32.712937+03	\N
18	4	3	\N	2026-11-09 21:24:01.373012+03	Automatic update (dates)
19	3	2	\N	2026-11-09 21:24:01.4057+03	Automatic update (dates)
20	3	3	\N	2026-11-09 21:24:01.4057+03	Automatic update (dates)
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
1	1	1	1	2026-07-27 11:29:32.712937+03	\N
2	1	2	1	2026-08-01 11:29:32.712937+03	\N
3	2	1	1	2026-08-06 11:29:32.712937+03	\N
4	2	2	1	2026-08-08 11:29:32.712937+03	\N
5	3	1	1	2026-08-11 11:29:32.712937+03	\N
6	3	2	1	2026-08-13 11:29:32.712937+03	\N
7	4	1	1	2026-08-16 11:29:32.712937+03	\N
8	4	2	1	2026-08-18 11:29:32.712937+03	\N
9	5	1	1	2026-08-21 11:29:32.712937+03	\N
10	5	2	1	2026-08-23 11:29:32.712937+03	\N
11	6	1	1	2026-07-17 11:29:32.712937+03	\N
12	6	2	1	2026-07-19 11:29:32.712937+03	\N
13	6	3	1	2026-10-15 11:29:32.712937+03	\N
14	7	1	1	2026-10-29 11:29:32.712937+03	\N
15	8	1	1	2026-11-02 11:29:32.712937+03	\N
16	8	2	1	2026-11-10 11:21:08.433646+03	\N
17	9	1	1	2026-11-10 12:01:05.407905+03	\N
18	9	2	1	2026-11-10 12:01:08.036695+03	\N
\.


--
-- Data for Name: training_target_role; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_target_role (training_id, target_role_id) FROM stdin;
1	1
1	3
1	4
2	4
2	5
2	6
3	3
3	4
3	5
4	5
4	6
4	7
4	8
5	6
5	7
5	8
5	9
6	16
7	9
7	10
7	11
8	6
8	7
8	8
9	4
9	5
\.


--
-- Data for Name: training_trainer; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.training_trainer (training_id, trainer_id) FROM stdin;
1	1
1	6
2	7
4	8
4	13
5	10
5	11
6	9
8	8
8	7
2	11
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

SELECT pg_catalog.setval('public.admin_action_field_change_id_seq', 811, true);


--
-- Name: admin_action_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.admin_action_history_id_seq', 150, true);


--
-- Name: admin_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.admin_id_seq', 1, true);


--
-- Name: answer_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.answer_id_seq', 20, true);


--
-- Name: attachment_type_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.attachment_type_id_seq', 2, true);


--
-- Name: company_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.company_id_seq', 4, true);


--
-- Name: company_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.company_status_history_id_seq', 9, true);


--
-- Name: company_tax_id_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.company_tax_id_id_seq', 16, true);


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

SELECT pg_catalog.setval('public.learning_path_section_id_seq', 6, true);


--
-- Name: learning_path_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.learning_path_status_history_id_seq', 7, true);


--
-- Name: learning_path_status_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.learning_path_status_id_seq', 3, true);


--
-- Name: lesson_attachment_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.lesson_attachment_id_seq', 2, true);


--
-- Name: lesson_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.lesson_id_seq', 36, true);


--
-- Name: lesson_type_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.lesson_type_id_seq', 5, true);


--
-- Name: module_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.module_id_seq', 18, true);


--
-- Name: question_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.question_id_seq', 5, true);


--
-- Name: quiz_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.quiz_id_seq', 1, true);


--
-- Name: quiz_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.quiz_status_history_id_seq', 1, true);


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

SELECT pg_catalog.setval('public.trainer_id_seq', 16, true);


--
-- Name: trainer_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.trainer_status_history_id_seq', 24, true);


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

SELECT pg_catalog.setval('public.training_id_seq', 9, true);


--
-- Name: training_level_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_level_id_seq', 4, true);


--
-- Name: training_session_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_session_id_seq', 9, true);


--
-- Name: training_session_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_session_status_history_id_seq', 20, true);


--
-- Name: training_status_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.training_status_history_id_seq', 18, true);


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

\unrestrict scWo6etE5K80cfbdlPqvrX3sYzQBuax13JE5U0La2aeI4ODeqtxea35wymAojIk

