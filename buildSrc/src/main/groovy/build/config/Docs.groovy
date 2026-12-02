package build.config

import groovy.transform.CompileStatic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.LibraryElements
import org.gradle.api.attributes.Usage
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.Delete
import org.gradle.api.tasks.GroovyRuntime
import org.gradle.api.tasks.javadoc.Groovydoc
import org.gradle.api.tasks.javadoc.GroovydocAccess

/**
 * Generates the documentation into build/docs with ./gradlew docs: the reference
 * documentation of the docs project and the Groovy API documentation of the plugins (gapi).
 */
@CompileStatic
class Docs implements Plugin<Project> {

    private static final List<String> PLUGIN_PROJECTS = [':grails-async-mail', ':grails-async-mail-ui']
    private static final String DOCS_PROJECT = ':grails-async-mail-docs'

    @Override
    void apply(Project project) {
        project.pluginManager.apply('groovy-base')

        final docsDir = project.layout.buildDirectory.dir('docs')
        final groovydocDependencies = project.configurations.dependencyScope('aggregateGroovydoc').get()
        groovydocDependencies.dependencies.add(project.dependencies.platform(
                "org.apache.grails:grails-bom:${project.property('grailsVersion')}"
        ))
        groovydocDependencies.dependencies.add(project.dependencies.create('org.apache.groovy:groovy'))
        PLUGIN_PROJECTS.each {
            groovydocDependencies.dependencies.add(project.dependencies.project(path: it))
        }
        final groovydocClasspath = project.configurations.resolvable('aggregateGroovydocClasspath') {
            it.extendsFrom(groovydocDependencies)
            it.attributes {
                it.attribute(Usage.USAGE_ATTRIBUTE, project.objects.named(Usage, Usage.JAVA_RUNTIME))
                it.attribute(Category.CATEGORY_ATTRIBUTE, project.objects.named(Category, Category.LIBRARY))
                it.attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, project.objects.named(LibraryElements, LibraryElements.JAR))
                it.attribute(Bundling.BUNDLING_ATTRIBUTE, project.objects.named(Bundling, Bundling.EXTERNAL))
            }
        }

        final cleanDocs = project.tasks.register('cleanDocs', Delete) {
            it.description = 'Deletes the documentation output'
            it.group = 'documentation'
            it.delete(docsDir)
        }

        final groovydoc = project.tasks.register('aggregateGroovyApiDoc', Groovydoc) {
            it.description = 'Generates the Groovy API documentation of the plugins into build/docs/gapi'
            it.group = 'documentation'
            it.dependsOn(cleanDocs)
            it.access.set(GroovydocAccess.PROTECTED)
            it.includeAuthor.set(false)
            it.docTitle = 'Grails Async Mail API'
            it.windowTitle = 'Grails Async Mail API'
            // The sources of the plugins, as their own groovydoc tasks see them (including grails-app)
            it.source = project.files(PLUGIN_PROJECTS.collect { String path ->
                project.provider { project.project(path).tasks.named('groovydoc', Groovydoc).get().source }
            })
            it.destinationDir = docsDir.get().dir('gapi').asFile
            it.classpath = groovydocClasspath.get()
            it.groovyClasspath = project.extensions.getByType(GroovyRuntime)
                    .inferGroovyClasspath(groovydocClasspath.get() as FileCollection)
        }

        final copyReference = project.tasks.register('copyReferenceDocs', Copy) {
            it.description = 'Copies the reference documentation into build/docs'
            it.group = 'documentation'
            it.from(project.project(DOCS_PROJECT).layout.buildDirectory.dir('docs'))
            it.into(docsDir)
        }

        // The deploy-github-pages action of Grails publishes a ghpages.html as the index page of the gh-pages branch
        final rootIndexPage = project.tasks.register('ghPagesRootIndexPage', Copy) {
            it.description = 'Provides the index page of the gh-pages branch, which links to the documentation'
            it.group = 'documentation'
            it.from(project.project(DOCS_PROJECT).layout.projectDirectory.file('src/docs/index.tmpl'))
            it.into(docsDir)
            it.rename('index.tmpl', 'ghpages.html')
        }

        project.tasks.register('docs') {
            it.description = 'Generates the reference and the API documentation into build/docs'
            it.group = 'documentation'
            it.dependsOn(groovydoc, "${DOCS_PROJECT}:asciidoctor")
            it.finalizedBy(copyReference, rootIndexPage)
        }
    }
}
