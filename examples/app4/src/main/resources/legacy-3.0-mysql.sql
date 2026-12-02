-- A MySQL database of an application that used version 3.0 of the plugin.
--
-- The schema is the one Hibernate 5.6 creates for the plugin (from a dump of dbCreate: create)
-- without the additions of 5.0.0 (async_mail_mess.message_key and async_mail_log),
-- as created by versions 2.0.1 to 2.0.2 and 3.0.0 to 3.1.1, which mapped the alternative
-- column as varchar(255). Hibernate's dbCreate: update never changed it, so it's still the
-- schema of such applications that use version 4.x.

CREATE TABLE async_mail_mess (
    id bigint NOT NULL AUTO_INCREMENT,
    version bigint NOT NULL,
    from_column varchar(256) DEFAULT NULL,
    reply_to varchar(256) DEFAULT NULL,
    envelope_from varchar(256) DEFAULT NULL,
    subject varchar(988) NOT NULL,
    text longtext NOT NULL,
    alternative varchar(255) DEFAULT NULL,
    html bit(1) NOT NULL,
    status varchar(255) NOT NULL,
    create_date datetime(6) NOT NULL,
    sent_date datetime(6) DEFAULT NULL,
    begin_date datetime(6) NOT NULL,
    end_date datetime(6) NOT NULL,
    priority int NOT NULL,
    attempts_count int NOT NULL,
    max_attempts_count int NOT NULL,
    last_attempt_date datetime(6) DEFAULT NULL,
    attempt_interval bigint NOT NULL,
    mark_delete bit(1) NOT NULL,
    mark_delete_attachments bit(1) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE async_mail_attachment (
    id bigint NOT NULL AUTO_INCREMENT,
    attachment_name varchar(255) NOT NULL,
    mime_type varchar(255) NOT NULL,
    content longblob NOT NULL,
    inline bit(1) NOT NULL,
    message_id bigint NOT NULL,
    attachments_idx int DEFAULT NULL,
    PRIMARY KEY (id),
    KEY FK710ojreahvmit1c3706pggyc5 (message_id),
    CONSTRAINT FK710ojreahvmit1c3706pggyc5 FOREIGN KEY (message_id) REFERENCES async_mail_mess (id)
) ENGINE=InnoDB;

CREATE TABLE async_mail_to (
    message_id bigint NOT NULL,
    to_string varchar(256) DEFAULT NULL,
    to_idx int DEFAULT NULL
) ENGINE=InnoDB;

CREATE TABLE async_mail_cc (
    message_id bigint NOT NULL,
    cc_string varchar(256) DEFAULT NULL,
    cc_idx int DEFAULT NULL
) ENGINE=InnoDB;

CREATE TABLE async_mail_bcc (
    message_id bigint NOT NULL,
    bcc_string varchar(256) DEFAULT NULL,
    bcc_idx int DEFAULT NULL
) ENGINE=InnoDB;

CREATE TABLE async_mail_header (
    message_id bigint NOT NULL,
    header_value varchar(255) DEFAULT NULL,
    header_name varchar(255) DEFAULT NULL
) ENGINE=InnoDB;

-- A queued message with recipients, a header and an attachment
INSERT INTO async_mail_mess (id, version, from_column, subject, text, html, status, create_date, begin_date, end_date,
                             priority, attempts_count, max_attempts_count, attempt_interval, mark_delete, mark_delete_attachments)
VALUES (1001, 0, 'sender@example.com', 'Legacy queued message', 'Queued before the upgrade', 0, 'CREATED',
        NOW(), NOW() - INTERVAL 1 HOUR, '3000-01-01', 0, 0, 1, 300000, 0, 0);
INSERT INTO async_mail_to (message_id, to_string, to_idx) VALUES (1001, 'mary@example.com', 0), (1001, 'john@example.com', 1);
INSERT INTO async_mail_cc (message_id, cc_string, cc_idx) VALUES (1001, 'cc@example.com', 0);
INSERT INTO async_mail_header (message_id, header_value, header_name) VALUES (1001, 'yes', 'X-Legacy');
INSERT INTO async_mail_attachment (id, attachment_name, mime_type, content, inline, message_id, attachments_idx)
VALUES (1101, 'legacy.txt', 'text/plain', CAST('Legacy attachment' AS BINARY), 0, 1001, 0);

-- A message queued for later, to abort
INSERT INTO async_mail_mess (id, version, subject, text, html, status, create_date, begin_date, end_date,
                             priority, attempts_count, max_attempts_count, attempt_interval, mark_delete, mark_delete_attachments)
VALUES (1002, 0, 'Legacy message to abort', 'Queued before the upgrade', 0, 'CREATED',
        NOW(), NOW() + INTERVAL 1 DAY, '3000-01-01', 0, 0, 1, 300000, 0, 0);
INSERT INTO async_mail_to (message_id, to_string, to_idx) VALUES (1002, 'mary@example.com', 0);

-- A message sent before the upgrade
INSERT INTO async_mail_mess (id, version, subject, text, html, status, create_date, sent_date, begin_date, end_date, priority,
                             attempts_count, max_attempts_count, last_attempt_date, attempt_interval, mark_delete, mark_delete_attachments)
VALUES (1003, 1, 'Legacy sent message', 'Sent before the upgrade', 0, 'SENT',
        NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, '3000-01-01', 0,
        1, 1, NOW() - INTERVAL 2 DAY, 300000, 0, 0);
INSERT INTO async_mail_to (message_id, to_string, to_idx) VALUES (1003, 'mary@example.com', 0);

-- Continue the ids after the inserted rows
ALTER TABLE async_mail_mess AUTO_INCREMENT = 2000;
ALTER TABLE async_mail_attachment AUTO_INCREMENT = 2000;
