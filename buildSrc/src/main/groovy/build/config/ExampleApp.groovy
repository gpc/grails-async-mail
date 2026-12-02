package build.config

import org.gradle.api.Plugin
import org.gradle.api.Project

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
    }
}
