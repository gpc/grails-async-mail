databaseChangeLog = {

    // Column types that match the Hibernate mapping of the plugin. Liquibase maps BLOB to oid on
    // PostgreSQL and to a 64 kB BLOB on MySQL, BOOLEAN to tinyint on MySQL, and TIMESTAMP on MySQL
    // can't store dates after 2038.
    property(name: 'asyncMailBlobType', value: 'BYTEA', dbms: 'postgresql')
    property(name: 'asyncMailBlobType', value: 'LONGBLOB', dbms: 'mysql,mariadb')
    property(name: 'asyncMailBlobType', value: 'BLOB')
    property(name: 'asyncMailDateTimeType', value: 'DATETIME(6)', dbms: 'mysql,mariadb')
    property(name: 'asyncMailDateTimeType', value: 'TIMESTAMP')
    property(name: 'asyncMailBooleanType', value: 'BIT(1)', dbms: 'mysql,mariadb')
    property(name: 'asyncMailBooleanType', value: 'BOOLEAN')

    include(file: 'grails-async-mail/migrations/001-init.groovy')
    include(file: 'grails-async-mail/migrations/002-send-attempt.groovy')
    if (!org.hibernate.Version.versionString.startsWith('5.')) {
        include(file: 'grails-async-mail/migrations/003-hibernate-7.groovy')
    }
}
