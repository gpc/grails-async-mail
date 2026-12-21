package build.config

import groovy.transform.CompileStatic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

@CompileStatic
class Test implements Plugin<Project> {

    @Override
    void apply(Project project) {
        project.pluginManager.withPlugin('java') {
            configureTests(project)
            project.dependencies.add(
                    'testRuntimeOnly',
                    'org.junit.jupiter:junit-jupiter-api'
            )
        }
    }

    private static void configureTests(Project project) {
        project.tasks.withType(org.gradle.api.tasks.testing.Test).configureEach {
            it.useJUnitPlatform()
            it.testLogging {
                // Without the output of the tests, which is in their reports
                events('passed', 'skipped', 'failed')
                exceptionFormat = TestExceptionFormat.FULL
            }
        }
    }
}
