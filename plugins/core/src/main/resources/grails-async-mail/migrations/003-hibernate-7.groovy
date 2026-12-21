/*
 * The sequences that Hibernate 7 takes the ids from on PostgreSQL and Oracle, one for each table,
 * instead of the hibernate_sequence that Hibernate 5 takes the ids of all tables from.
 *
 * They start above the ids that are already in the tables. An application that still uses Hibernate 5 adds more ids
 * without them, so changelog.groovy only includes this file when the application uses Hibernate 7. Then they are
 * created when the application changes to Hibernate 7, not when it upgrades the plugin.
 */
databaseChangeLog = {

    ['async_mail_mess', 'async_mail_attachment', 'async_mail_log'].eachWithIndex { String table, int index ->
        // Hibernate names it with the suffix _SEQ, without quotes, so that the database decides the case
        final sequence = "${table}_seq" as String

        changeSet(author: 'grails-async-mail-plugin', id: "grails-async-mail-003-00${index + 1}" as String, dbms: 'postgresql,oracle') {
            preConditions(onFail: 'MARK_RAN') {
                not {
                    sequenceExists(sequenceName: sequence)
                }
            }
            createSequence(sequenceName: sequence, startValue: 1, incrementBy: 1)
            sql(dbms: 'postgresql', "SELECT setval('$sequence', (SELECT COALESCE(MAX(id), 0) + 1 FROM $table), false)" as String)
            sql(dbms: 'oracle', splitStatements: false, """
                DECLARE
                    next_id NUMBER;
                BEGIN
                    SELECT COALESCE(MAX(id), 0) + 1 INTO next_id FROM $table;
                    EXECUTE IMMEDIATE 'ALTER SEQUENCE $sequence RESTART START WITH ' || next_id;
                END;
            """ as String)
        }
    }
}
