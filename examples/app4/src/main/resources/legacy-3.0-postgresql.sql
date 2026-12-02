-- A PostgreSQL database of an application that used version 3.0 of the plugin.
--
-- The schema is the one Hibernate 5.6 creates for the plugin (from a dump of dbCreate: create)
-- without the additions of 5.0.0 (async_mail_mess.message_key and async_mail_log),
-- as created by versions 2.0.1 to 2.0.2 and 3.0.0 to 3.1.1, which mapped the alternative
-- column as varchar(255). Hibernate's dbCreate: update never changed it, so it's still the
-- schema of such applications that use version 4.x.

CREATE SEQUENCE hibernate_sequence START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;

CREATE TABLE async_mail_mess (
    id bigint NOT NULL,
    version bigint NOT NULL,
    from_column character varying(256),
    reply_to character varying(256),
    envelope_from character varying(256),
    subject character varying(988) NOT NULL,
    text text NOT NULL,
    alternative character varying(255),
    html boolean NOT NULL,
    status character varying(255) NOT NULL,
    create_date timestamp without time zone NOT NULL,
    sent_date timestamp without time zone,
    begin_date timestamp without time zone NOT NULL,
    end_date timestamp without time zone NOT NULL,
    priority integer NOT NULL,
    attempts_count integer NOT NULL,
    max_attempts_count integer NOT NULL,
    last_attempt_date timestamp without time zone,
    attempt_interval bigint NOT NULL,
    mark_delete boolean NOT NULL,
    mark_delete_attachments boolean NOT NULL,
    CONSTRAINT async_mail_mess_pkey PRIMARY KEY (id)
);

CREATE TABLE async_mail_attachment (
    id bigint NOT NULL,
    attachment_name character varying(255) NOT NULL,
    mime_type character varying(255) NOT NULL,
    content bytea NOT NULL,
    inline boolean NOT NULL,
    message_id bigint NOT NULL,
    attachments_idx integer,
    CONSTRAINT async_mail_attachment_pkey PRIMARY KEY (id),
    CONSTRAINT fk710ojreahvmit1c3706pggyc5 FOREIGN KEY (message_id) REFERENCES async_mail_mess (id)
);

CREATE TABLE async_mail_to (
    message_id bigint NOT NULL,
    to_string character varying(256),
    to_idx integer
);

CREATE TABLE async_mail_cc (
    message_id bigint NOT NULL,
    cc_string character varying(256),
    cc_idx integer
);

CREATE TABLE async_mail_bcc (
    message_id bigint NOT NULL,
    bcc_string character varying(256),
    bcc_idx integer
);

CREATE TABLE async_mail_header (
    message_id bigint NOT NULL,
    header_value character varying(255),
    header_name character varying(255)
);

-- A queued message with recipients, a header and an attachment
INSERT INTO async_mail_mess (id, version, from_column, subject, text, html, status, create_date, begin_date, end_date,
                             priority, attempts_count, max_attempts_count, attempt_interval, mark_delete, mark_delete_attachments)
VALUES (1001, 0, 'sender@example.com', 'Legacy queued message', 'Queued before the upgrade', false, 'CREATED',
        now(), now() - interval '1 hour', '3000-01-01', 0, 0, 1, 300000, false, false);
INSERT INTO async_mail_to (message_id, to_string, to_idx) VALUES (1001, 'mary@example.com', 0), (1001, 'john@example.com', 1);
INSERT INTO async_mail_cc (message_id, cc_string, cc_idx) VALUES (1001, 'cc@example.com', 0);
INSERT INTO async_mail_header (message_id, header_value, header_name) VALUES (1001, 'yes', 'X-Legacy');
INSERT INTO async_mail_attachment (id, attachment_name, mime_type, content, inline, message_id, attachments_idx)
VALUES (1101, 'legacy.txt', 'text/plain', convert_to('Legacy attachment', 'UTF8'), false, 1001, 0);

-- A message queued for later, to abort
INSERT INTO async_mail_mess (id, version, subject, text, html, status, create_date, begin_date, end_date,
                             priority, attempts_count, max_attempts_count, attempt_interval, mark_delete, mark_delete_attachments)
VALUES (1002, 0, 'Legacy message to abort', 'Queued before the upgrade', false, 'CREATED',
        now(), now() + interval '1 day', '3000-01-01', 0, 0, 1, 300000, false, false);
INSERT INTO async_mail_to (message_id, to_string, to_idx) VALUES (1002, 'mary@example.com', 0);

-- A message sent before the upgrade
INSERT INTO async_mail_mess (id, version, subject, text, html, status, create_date, sent_date, begin_date, end_date, priority,
                             attempts_count, max_attempts_count, last_attempt_date, attempt_interval, mark_delete, mark_delete_attachments)
VALUES (1003, 1, 'Legacy sent message', 'Sent before the upgrade', false, 'SENT',
        now() - interval '2 days', now() - interval '2 days', now() - interval '2 days', '3000-01-01', 0,
        1, 1, now() - interval '2 days', 300000, false, false);
INSERT INTO async_mail_to (message_id, to_string, to_idx) VALUES (1003, 'mary@example.com', 0);

SELECT setval('hibernate_sequence', 2000);
