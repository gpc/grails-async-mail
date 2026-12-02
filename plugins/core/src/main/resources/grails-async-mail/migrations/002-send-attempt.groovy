/*
 * The changes of version 5.0.0 of the plugin: a key for each message,
 * an index on the message status and a table for the send attempts.
 *
 * The changes are only applied when they don't exist yet, for example when
 * Hibernate already created them with dbCreate: update.
 */
databaseChangeLog = {

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-002-001') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                columnExists(tableName: 'async_mail_mess', columnName: 'message_key')
            }
        }
        // Nullable, as existing messages get their key when they are processed
        addColumn(tableName: 'async_mail_mess') {
            column(name: 'message_key', type: 'VARCHAR(36)')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-002-002') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                indexExists(tableName: 'async_mail_mess', columnNames: 'status')
            }
        }
        // Recommended since long, but not created by Hibernate
        createIndex(indexName: 'idx_async_mail_mess_status', tableName: 'async_mail_mess') {
            column(name: 'status')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-002-003') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                tableExists(tableName: 'async_mail_log')
            }
        }
        createTable(tableName: 'async_mail_log') {
            column(autoIncrement: 'true', name: 'id', type: 'BIGINT') {
                constraints(nullable: 'false', primaryKey: 'true', primaryKeyName: 'async_mail_logPK')
            }
            column(name: 'message_key', type: 'VARCHAR(36)') {
                constraints(nullable: 'false')
            }
            column(name: 'attempt_no', type: 'INT') {
                constraints(nullable: 'false')
            }
            column(name: 'date_created', type: '${asyncMailDateTimeType}') {
                constraints(nullable: 'false')
            }
            column(name: 'smtp_transcript', type: 'CLOB')
            column(name: 'transport_session_id', type: 'VARCHAR(255)')
        }
        createIndex(indexName: 'idx_async_mail_msg_log_msg_key', tableName: 'async_mail_log') {
            column(name: 'message_key')
        }
    }
}
