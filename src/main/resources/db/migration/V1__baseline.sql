-- Baseline: the schema Hibernate built from the entities (ddl-auto: update) before Flyway was introduced.
-- It is not executed on a database that already has the tables (baseline-version: 1 marks it as applied).

CREATE TABLE public.coach_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    name character varying(255)
);

CREATE TABLE public.competition_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    begin_date character varying(255),
    city character varying(255),
    country character varying(255),
    end_date character varying(255),
    failed_update_days integer,
    last_failed_update_date date,
    name character varying(255),
    status character varying(255),
    url character varying(255)
);

CREATE TABLE public.day_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    date character varying(255),
    date_id character varying(255),
    day_name character varying(255),
    day_name_en character varying(255),
    competition_id bigint
);

CREATE TABLE public.domain_element (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone
);

CREATE SEQUENCE public.domain_element_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE public.event_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    category character varying(255),
    event_name character varying(255),
    result_url character varying(255),
    round character varying(255),
    start_list_url character varying(255),
    "time" character varying(255),
    day_id bigint
);

CREATE TABLE public.heat_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    name character varying(255),
    event_id bigint
);

CREATE TABLE public.heat_line_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    bib character varying(255),
    lane character varying(255),
    heat_id bigint,
    participant_id bigint
);

CREATE TABLE public.heatline_coach (
    heatline_id bigint NOT NULL,
    coach_id bigint NOT NULL
);

CREATE TABLE public.notification_queue (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    chat_id character varying(255) NOT NULL,
    error_message character varying(1000),
    processed_at timestamp(6) without time zone,
    retry_count integer,
    status character varying(255) NOT NULL,
    heat_line_id bigint NOT NULL,
    participant_id bigint NOT NULL,
    CONSTRAINT notification_queue_status_check CHECK (((status)::text = ANY ((ARRAY['NEW'::character varying, 'PROCESSING'::character varying, 'SENT'::character varying, 'ERROR'::character varying, 'CANCELLED'::character varying])::text[])))
);

CREATE TABLE public.participant_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    born character varying(255),
    name character varying(255),
    region character varying(255),
    surname character varying(255),
    team character varying(255),
    url character varying(255)
);

CREATE TABLE public.statistic_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    chat_id character varying(255),
    name character varying(255),
    text character varying(255)
);

CREATE TABLE public.subscriber_entity (
    id bigint NOT NULL,
    created timestamp(6) without time zone,
    updated timestamp(6) without time zone,
    chat_id character varying(255),
    participant_id bigint
);

ALTER TABLE ONLY public.coach_entity
    ADD CONSTRAINT coach_entity_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.competition_entity
    ADD CONSTRAINT competition_entity_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.day_entity
    ADD CONSTRAINT day_entity_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.domain_element
    ADD CONSTRAINT domain_element_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.event_entity
    ADD CONSTRAINT event_entity_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.heat_entity
    ADD CONSTRAINT heat_entity_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.heat_line_entity
    ADD CONSTRAINT heat_line_entity_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.notification_queue
    ADD CONSTRAINT notification_queue_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.participant_entity
    ADD CONSTRAINT participant_entity_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.statistic_entity
    ADD CONSTRAINT statistic_entity_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.subscriber_entity
    ADD CONSTRAINT subscriber_entity_pkey PRIMARY KEY (id);

CREATE INDEX idx_chat_id_status ON public.notification_queue USING btree (chat_id, status);

CREATE INDEX idx_created_at ON public.notification_queue USING btree (created);

CREATE INDEX idx_name ON public.competition_entity USING btree (name);

CREATE INDEX idx_namedateurl ON public.competition_entity USING btree (name, begin_date, url);

CREATE INDEX idx_status ON public.notification_queue USING btree (status);

ALTER TABLE ONLY public.heat_line_entity
    ADD CONSTRAINT fk48tu8oqjvo2yw58tc4ey7ka9v FOREIGN KEY (heat_id) REFERENCES public.heat_entity(id);

ALTER TABLE ONLY public.subscriber_entity
    ADD CONSTRAINT fk7l4efdpqi1gbnt4mkddbhlp0w FOREIGN KEY (participant_id) REFERENCES public.participant_entity(id);

ALTER TABLE ONLY public.heat_entity
    ADD CONSTRAINT fk8hf12qki8pbn2jjicwh8por2y FOREIGN KEY (event_id) REFERENCES public.event_entity(id);

ALTER TABLE ONLY public.event_entity
    ADD CONSTRAINT fkd8gfj8gncyp7o96apqtkippwu FOREIGN KEY (day_id) REFERENCES public.day_entity(id);

ALTER TABLE ONLY public.day_entity
    ADD CONSTRAINT fkgtu9mhakpnlsw530k4s4clbn5 FOREIGN KEY (competition_id) REFERENCES public.competition_entity(id);

ALTER TABLE ONLY public.heatline_coach
    ADD CONSTRAINT fkh6ajkt8h5iamfy71pkipe7vhj FOREIGN KEY (heatline_id) REFERENCES public.heat_line_entity(id);

ALTER TABLE ONLY public.heat_line_entity
    ADD CONSTRAINT fkj9fh96daly60apmrao40pgcw6 FOREIGN KEY (participant_id) REFERENCES public.participant_entity(id);

ALTER TABLE ONLY public.notification_queue
    ADD CONSTRAINT fklnjtx39axp0y94upahftt4qjk FOREIGN KEY (participant_id) REFERENCES public.participant_entity(id);

ALTER TABLE ONLY public.notification_queue
    ADD CONSTRAINT fksjcqr4gea26o0cq0xafu8eru1 FOREIGN KEY (heat_line_id) REFERENCES public.heat_line_entity(id);

ALTER TABLE ONLY public.heatline_coach
    ADD CONSTRAINT fksmki31ouj42ij161i8sawc49i FOREIGN KEY (coach_id) REFERENCES public.coach_entity(id);
