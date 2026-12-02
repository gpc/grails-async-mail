/*
 * The schema of version 4.x of the plugin, as Hibernate creates it.
 *
 * Each table is only created when it doesn't exist yet, so that databases of applications that
 * used an earlier version (with tables created by Hibernate) are upgraded by the change sets
 * below for the columns that earlier versions didn't have, and by 002 and later.
 */
databaseChangeLog = {

    // The sequence Hibernate uses for the ids on databases with sequences. It's shared
    // with the domain classes of the application, so it may already exist.
    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-000', dbms: 'postgresql,oracle,h2,hsqldb,db2,mssql') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                sequenceExists(sequenceName: 'hibernate_sequence')
            }
        }
        createSequence(sequenceName: 'hibernate_sequence', startValue: 1, incrementBy: 1)
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-001') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                tableExists(tableName: 'async_mail_mess')
            }
        }
        createTable(tableName: 'async_mail_mess') {
            column(autoIncrement: 'true', name: 'id', type: 'BIGINT') {
                constraints(nullable: 'false', primaryKey: 'true', primaryKeyName: 'async_mail_messPK')
            }
            column(name: 'version', type: 'BIGINT') {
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
            column(name: 'html', type: '${asyncMailBooleanType}') {
                constraints(nullable: 'false')
            }
            column(name: 'status', type: 'VARCHAR(255)') {
                constraints(nullable: 'false')
            }
            column(name: 'create_date', type: '${asyncMailDateTimeType}') {
                constraints(nullable: 'false')
            }
            column(name: 'sent_date', type: '${asyncMailDateTimeType}')
            column(name: 'begin_date', type: '${asyncMailDateTimeType}') {
                constraints(nullable: 'false')
            }
            column(name: 'end_date', type: '${asyncMailDateTimeType}') {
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
            column(name: 'last_attempt_date', type: '${asyncMailDateTimeType}')
            column(name: 'attempt_interval', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'mark_delete', type: '${asyncMailBooleanType}') {
                constraints(nullable: 'false')
            }
            column(name: 'mark_delete_attachments', type: '${asyncMailBooleanType}') {
                constraints(nullable: 'false')
            }
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-002') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                tableExists(tableName: 'async_mail_attachment')
            }
        }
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
            column(name: 'content', type: '${asyncMailBlobType}') {
                constraints(nullable: 'false')
            }
            column(name: 'inline', type: '${asyncMailBooleanType}') {
                constraints(nullable: 'false')
            }
        }
        addForeignKeyConstraint(
                baseTableName: 'async_mail_attachment',
                baseColumnNames: 'message_id',
                constraintName: 'fk_async_mail_attachment_message',
                referencedTableName: 'async_mail_mess',
                referencedColumnNames: 'id'
        )
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-003') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                tableExists(tableName: 'async_mail_to')
            }
        }
        createTable(tableName: 'async_mail_to') {
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'to_string', type: 'VARCHAR(256)')
            column(name: 'to_idx', type: 'INT')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-004') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                tableExists(tableName: 'async_mail_cc')
            }
        }
        createTable(tableName: 'async_mail_cc') {
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'cc_string', type: 'VARCHAR(256)')
            column(name: 'cc_idx', type: 'INT')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-005') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                tableExists(tableName: 'async_mail_bcc')
            }
        }
        createTable(tableName: 'async_mail_bcc') {
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'bcc_string', type: 'VARCHAR(256)')
            column(name: 'bcc_idx', type: 'INT')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-006') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                tableExists(tableName: 'async_mail_header')
            }
        }
        createTable(tableName: 'async_mail_header') {
            column(name: 'message_id', type: 'BIGINT') {
                constraints(nullable: 'false')
            }
            column(name: 'header_name', type: 'VARCHAR(255)')
            column(name: 'header_value', type: 'VARCHAR(255)')
        }
    }

    // The columns that versions before 4.x didn't have

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-007') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                columnExists(tableName: 'async_mail_mess', columnName: 'envelope_from')
            }
        }
        // Added in 1.2
        addColumn(tableName: 'async_mail_mess') {
            column(name: 'envelope_from', type: 'VARCHAR(256)')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-008') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                columnExists(tableName: 'async_mail_mess', columnName: 'alternative')
            }
        }
        // Added in 2.0.0
        addColumn(tableName: 'async_mail_mess') {
            column(name: 'alternative', type: 'CLOB')
        }
    }

    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-009') {
        preConditions(onFail: 'MARK_RAN') {
            not {
                columnExists(tableName: 'async_mail_mess', columnName: 'mark_delete_attachments')
            }
        }
        // Added in 2.0.1
        addColumn(tableName: 'async_mail_mess') {
            column(name: 'mark_delete_attachments', type: '${asyncMailBooleanType}', defaultValueBoolean: false) {
                constraints(nullable: 'false')
            }
        }
    }

    // Versions 2.0.0 to 2.0.2 and 3.0.0 to 3.1.1 created the alternative column as VARCHAR(255),
    // which Hibernate's dbCreate: update doesn't change. Oracle can't change a VARCHAR2 to a CLOB.
    changeSet(author: 'grails-async-mail-plugin', id: 'grails-async-mail-001-010', dbms: '!oracle') {
        preConditions(onFail: 'MARK_RAN') {
            grailsPrecondition {
                check {
                    final metaData = connection.metaData
                    final name = { String identifier -> metaData.storesUpperCaseIdentifiers() ? identifier.toUpperCase() : identifier }
                    final columns = metaData.getColumns(connection.catalog, connection.schema, name('async_mail_mess'), name('alternative'))
                    try {
                        assert columns.next() : 'The alternative column does not exist'
                        final typeName = columns.getString('TYPE_NAME').toLowerCase()
                        assert typeName in ['varchar', 'character varying', 'nvarchar'] : "The alternative column is a $typeName"
                    } finally {
                        columns.close()
                    }
                }
            }
        }
        modifyDataType(tableName: 'async_mail_mess', columnName: 'alternative', newDataType: 'CLOB')
    }
}
