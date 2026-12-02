databaseChangeLog {

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-002-001') {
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
            column(name: 'date_created', type: 'TIMESTAMP') {
                constraints(nullable: 'false')
            }
            column(name: 'smtp_transcript', type: 'CLOB')
            column(name: 'transport_session_id', type: 'VARCHAR(255)')
        }

        createIndex(
                indexName: 'idx_async_mail_msg_log_msg_key',
                tableName: 'async_mail_log'
        ) {
            column(name: 'message_key')
        }
    }
}
