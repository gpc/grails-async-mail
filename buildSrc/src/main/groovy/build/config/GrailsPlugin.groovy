package build.config

import groovy.transform.CompileStatic

import asset.pipeline.gradle.AssetPipelineExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

import org.grails.gradle.plugin.core.GrailsExtension

@CompileStatic
class GrailsPlugin implements Plugin<Project>, GrailsProject {

    private static final List<String> PLUGINS = [
        'org.apache.grails.gradle.grails-plugin',
        'build.config.java',
        'build.config.reproducible',
        'build.config.test'
    ]

    @Override
    void apply(Project project) {

        configureProjectVersion(project)
        configureGrailsVersion(project)

        // This prevents the Grails Gradle Plugin from unnecessarily
        // excluding slf4j-simple in the generated POMs:
        // https://github.com/grails/grails-gradle-plugin/issues/222
        project.extensions.extraProperties.set(
                'slf4jPreventExclusion',
                'true'
        )

        PLUGINS.each {
            project.pluginManager.apply(it)
        }

        project.extensions.configure(GrailsExtension) {
            it.springDependencyManagement = false
        }

        // Only plugins with assets (that apply the asset-pipeline plugin)
        // should package them
        project.pluginManager.withPlugin('cloud.wondrify.asset-pipeline') {
            project.extensions.configure(AssetPipelineExtension) {
                it.packagePlugin.set(true)
            }
        }
    }
}
