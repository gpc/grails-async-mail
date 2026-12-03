package grails.plugin.asyncmail.ui

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import org.springframework.util.ClassUtils

import grails.plugins.Plugin

@Slf4j
@CompileStatic
@SuppressWarnings('unused')
class AsyncMailUiGrailsPlugin extends Plugin {

    /**
     * A class of grails-sitemesh3 and one of grails-layout. The layout module of the application, one of these two,
     * applies the layout of the pages.
     */
    private static final List<String> LAYOUT_MODULE_CLASSES = [
            'org.grails.plugins.sitemesh3.Sitemesh3GrailsPlugin',
            'org.apache.grails.web.layout.GrailsLayoutViewResolverPostProcessor'
    ]

    def grailsVersion = '8.0.0 > *'
    def dependsOn = [asyncMail: '6.0.0 > *']

    @Override
    void doWithApplicationContext() {
        final classLoader = applicationContext.classLoader
        if (!LAYOUT_MODULE_CLASSES.any { ClassUtils.isPresent(it, classLoader) }) {
            log.warn(
                    'Neither grails-sitemesh3 nor grails-layout is on the classpath, so the pages of the ' +
                    'Async Mail UI are shown without their layout. Add one of them to the dependencies ' +
                    'of the application.'
            )
        }
    }
}
