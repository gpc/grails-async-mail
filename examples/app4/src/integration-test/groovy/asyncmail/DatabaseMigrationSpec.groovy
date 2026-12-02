package asyncmail

import javax.sql.DataSource

import groovy.sql.Sql

import org.hibernate.engine.spi.SessionFactoryImplementor
import org.hibernate.tool.hbm2ddl.SchemaValidator

import spock.lang.IgnoreIf
import spock.lang.Specification

import org.springframework.beans.factory.annotation.Autowired

import org.grails.orm.hibernate.HibernateDatastore

import grails.testing.mixin.integration.Integration

@Integration
class DatabaseMigrationSpec extends Specification {

    private static final String EXECUTED = 'EXECUTED'
    private static final String MARK_RAN = 'MARK_RAN'

    @Autowired
    HibernateDatastore hibernateDatastore

    @Autowired
    DataSource dataSource

    void 'the schema matches the Hibernate mapping of the plugin'() {
        when:
            new SchemaValidator().validate(
                    hibernateDatastore.metadata,
                    (hibernateDatastore.sessionFactory as SessionFactoryImplementor).serviceRegistry
            )

        then:
            noExceptionThrown()
    }

    @IgnoreIf(value = { Scenario.dbCreateUpdate }, reason = 'The change logs are not used')
    void 'applies only the change sets that are missing in the database'() {
        when:
            final changeSets = new Sql(dataSource)
                    .rows('SELECT id, exectype FROM DATABASECHANGELOG ORDER BY orderexecuted')
                    .collectEntries { [(it.id): it.exectype] }

        then: 'only the change sets that the database needs are executed'
            changeSets == expectedChangeSets()
    }

    /**
     * How the change sets are applied in each scenario, see the comments in the change logs.
     */
    private static Map<String, String> expectedChangeSets() {
        final schema4x = Scenario.freshInstall ? EXECUTED : MARK_RAN
        final columnsOfEarlierVersions = Scenario.upgradeFrom1x ? EXECUTED : MARK_RAN
        final alternativeAsVarchar = Scenario.name == Scenario.UPGRADE ? EXECUTED : MARK_RAN
        final changeSets = [:] as Map<String, String>
        if (!Scenario.mySql) {
            // Hibernate's id sequence, only on databases with sequences
            changeSets.put('grails-async-mail-001-000', schema4x)
        }
        (1..6).each { changeSets.put("grails-async-mail-001-00$it" as String, schema4x) }
        (7..9).each { changeSets.put("grails-async-mail-001-00$it" as String, columnsOfEarlierVersions) }
        changeSets.put('grails-async-mail-001-010', alternativeAsVarchar)
        (1..3).each { changeSets.put("grails-async-mail-002-00$it" as String, EXECUTED) }
        changeSets
    }
}
