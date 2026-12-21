package asyncmail

import groovy.transform.CompileStatic

import org.hibernate.Version

/**
 * The scenario of the integration tests, see build.gradle.
 */
@CompileStatic
class Scenario {

    /** A database of version 3.0 of the plugin (also used by 4.x), upgraded with the change logs */
    static final String UPGRADE = 'upgrade'

    /** A database of version 1.x of the plugin, upgraded with the change logs */
    static final String UPGRADE_FROM_1X = 'upgradeFrom1x'

    /** An empty database, set up with the change logs */
    static final String FRESH_INSTALL = 'freshInstall'

    /** A database of version 4.x of the plugin, upgraded by Hibernate with dbCreate: update */
    static final String DB_CREATE_UPDATE = 'dbCreateUpdate'

    static String getDatabase() {
        System.getProperty('app4.database', 'postgresql')
    }

    static boolean isMySql() {
        database == 'mysql'
    }

    /** Whether the application uses Hibernate 7 instead of 5, see hibernateVersion in gradle.properties */
    static boolean isHibernate7() {
        Version.versionString.startsWith('7.')
    }

    static String getName() {
        System.getProperty('app4.scenario', UPGRADE)
    }

    static boolean isUpgradeFrom1x() {
        name == UPGRADE_FROM_1X
    }

    static boolean isFreshInstall() {
        name == FRESH_INSTALL
    }

    static boolean isDbCreateUpdate() {
        name == DB_CREATE_UPDATE
    }
}
