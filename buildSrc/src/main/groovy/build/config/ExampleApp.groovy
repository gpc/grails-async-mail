package build.config

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.Dependency
import org.gradle.api.tasks.testing.Test

class ExampleApp  implements Plugin<Project>, GrailsProject {

    private static final List<String> PLUGINS = [
        'org.apache.grails.gradle.grails-web',
        'org.apache.grails.gradle.grails-gsp',
        'cloud.wondrify.asset-pipeline',
        'build.config.java',
        'build.config.test'
    ]

    @Override
    void apply(Project project) {

        configureProjectVersion(project)
        configureGrailsVersion(project)

        PLUGINS.each {
            project.pluginManager.apply(it)
        }

        if (usesHibernate7(project)) {
            project.tasks.withType(Test).configureEach {
                it.systemProperty('async.mail.persistence-provider', 'hibernate7')
            }
        }
    }

    /**
     * Hibernate 7 has its own BOM, and Grails allows only one of its BOMs in a project.
     */
    @Override
    Dependency grailsBom(Project project, String grailsVersion) {
        usesHibernate7(project) ?
                project.dependencies.enforcedPlatform("org.apache.grails:grails-hibernate7-bom:$grailsVersion") :
                GrailsProject.super.grailsBom(project, grailsVersion)
    }

    private static boolean usesHibernate7(Project project) {
        project.property('hibernateVersion') == '7'
    }
}
