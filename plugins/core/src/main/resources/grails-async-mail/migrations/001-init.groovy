databaseChangeLog {

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-001') {
        createTable(tableName: 'async_mail_mess') {
            column(autoIncrement: 'true', name: 'id', type: 'BIGINT') {
                constraints(nullable: 'false', primaryKey: 'true', primaryKeyName: 'async_mail_messPK')
            }
            column(name: 'version', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'message_key', type: 'VARCHAR(36)') {
                constraints(nullable: 'false')
            }
            column(name: 'from_column', type: 'VARCHAR(256)')
            column(name: 'reply_to', type: 'VARCHAR(256)')
            column(name: 'envelope_from', type: 'VARCHAR(256)')
            column(name: 'subject', type: 'VARCHAR(988)') {
                constraints(nullable: 'false')
            }
            column(name: 'text', type: 'CLOB') {
                constraints(nullable: 'false')
            }
            column(name: 'alternative', type: 'CLOB')
            column(name: 'html', type: 'BOOLEAN') {
                constraints(nullable: 'false')
            }
            column(name: 'status', type: 'VARCHAR(255)') {
                constraints(nullable: 'false')
            }
            column(name: 'create_date', type: 'TIMESTAMP') {
                constraints(nullable: 'false')
            }
            column(name: 'sent_date', type: 'TIMESTAMP')
            column(name: 'begin_date', type: 'TIMESTAMP') {
                constraints(nullable: 'false')
            }
            column(name: 'end_date', type: 'TIMESTAMP') {
                constraints(nullable: 'false')
            }
            column(name: 'priority', type: 'INT') {
                constraints(nullable: 'false')
            }
            column(name: 'attempts_count', type: 'INT') {
                constraints(nullable: 'false')
            }
            column(name: 'max_attempts_count', type: 'INT') {
                constraints(nullable: 'false')
            }
            column(name: 'last_attempt_date', type: 'TIMESTAMP')
            column(name: 'attempt_interval', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'mark_delete', type: 'BOOLEAN') {
                constraints(nullable: 'false')
            }
            column(name: 'mark_delete_attachments', type: 'BOOLEAN') {
                constraints(nullable: 'false')
            }
        }

        createIndex(indexName: 'idx_async_mail_mess_status', tableName: 'async_mail_mess') {
            column(name: 'status')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-002') {
        createTable(tableName: 'async_mail_attachment') {
            column(autoIncrement: 'true', name: 'id', type: 'BIGINT') {
                constraints(nullable: 'false', primaryKey: 'true', primaryKeyName: 'async_mail_attachmentPK')
            }
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'attachments_idx', type: 'INT')
            column(name: 'attachment_name', type: 'VARCHAR(255)') {
                constraints(nullable: 'false')
            }
            column(name: 'mime_type', type: 'VARCHAR(255)') {
                constraints(nullable: 'false')
            }
            column(name: 'content', type: 'BLOB') {
                constraints(nullable: 'false')
            }
            column(name: 'inline', type: 'BOOLEAN') {
                constraints(nullable: 'false')
            }
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-003') {
        createTable(tableName: 'async_mail_to') {
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'to_string', type: 'VARCHAR(256)')
            column(name: 'to_idx', type: 'INT')
        }
        createTable(tableName: 'async_mail_cc') {
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'cc_string', type: 'VARCHAR(256)')
            column(name: 'cc_idx', type: 'INT')
        }
        createTable(tableName: 'async_mail_bcc') {
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'bcc_string', type: 'VARCHAR(256)')
            column(name: 'bcc_idx', type: 'INT')
        }
        createTable(tableName: 'async_mail_header') {
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'header_name', type: 'VARCHAR(255)')
            column(name: 'header_value', type: 'VARCHAR(255)')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-004') {
        addForeignKeyConstraint(
                baseTableName: 'async_mail_attachment',
                baseColumnNames: 'message_id',
                constraintName: 'fk_async_mail_attachment_message',
                referencedTableName: 'async_mail_mess',
                referencedColumnNames: 'id'
        )
        addForeignKeyConstraint(
                baseTableName: 'async_mail_to',
                baseColumnNames: 'message_id',
                constraintName: 'fk_async_mail_to_message',
                referencedTableName: 'async_mail_mess',
                referencedColumnNames: 'id'
        )
        addForeignKeyConstraint(
                baseTableName: 'async_mail_cc',
                baseColumnNames: 'message_id',
                constraintName: 'fk_async_mail_cc_message',
                referencedTableName: 'async_mail_mess',
                referencedColumnNames: 'id'
        )
        addForeignKeyConstraint(
                baseTableName: 'async_mail_bcc',
                baseColumnNames: 'message_id',
                constraintName: 'fk_async_mail_bcc_message',
                referencedTableName: 'async_mail_mess',
                referencedColumnNames: 'id'
        )
        addForeignKeyConstraint(
                baseTableName: 'async_mail_header',
                baseColumnNames: 'message_id',
                constraintName: 'fk_async_mail_header_message',
                referencedTableName: 'async_mail_mess',
                referencedColumnNames: 'id'
        )
    }
}
