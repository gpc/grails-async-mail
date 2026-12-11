package grails.plugin.asyncmail

import groovy.json.JsonSlurper

import spock.lang.Shared
import spock.lang.Specification

import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource

/**
 * Checks the configuration metadata that the configuration processor generates from
 * {@link AsyncMailConfigProperties} and merges with META-INF/additional-spring-configuration-metadata.json.
 */
class ConfigurationMetadataSpec extends Specification {

    private static final String PREFIX = 'async.mail.'

    @Shared
    List<Map> metadataProperties = readMetadata().get('properties') as List<Map>

    void 'describes every property'() {
        expect:
            metadataProperties
            metadataProperties.findAll { !it.description }*.name == []
    }

    void 'states the defaults of the configuration properties'() {
        given: 'the current properties and the configuration bound from their stated defaults'
            final current = metadataProperties.findAll { (it.name as String).startsWith(PREFIX) && !it.deprecated }
            final stated = current.findAll { it.containsKey('defaultValue') }
            // A list, since the source is an Iterable itself and would be taken for the sources
            final bound = new Binder([new MapConfigurationPropertySource(
                    stated.collectEntries { [(it.name): it.defaultValue as String] }
            )]).bind('async.mail', AsyncMailConfigProperties).get()
            final defaults = new AsyncMailConfigProperties()

        expect: 'every property has a default'
            current
            current.findAll { !it.containsKey('defaultValue') }*.name == []

        and: 'the stated defaults are the ones of the configuration properties'
            stated.findAll { valueOf(bound, it.name as String) != valueOf(defaults, it.name as String) }*.name == []
    }

    void 'deprecates the legacy key #legacyKey in favour of #key'() {
        given:
            final property = metadataProperties.find { canonical(it.name as String) == canonical(legacyKey) }

        expect:
            property
            property.deprecation.replacement == key
            property.deprecation.level == 'warning'

        and: 'the replacement is a current property'
            metadataProperties.find { it.name == key && !it.deprecated }

        where:
            [legacyKey, key] << AsyncMailLegacyConfigEnvironmentPostProcessor.LEGACY_KEYS.collect { [it.key, it.value] }
    }

    void 'deprecates #alias, another name of #key'() {
        given:
            final property = metadataProperties.find { it.name == alias }

        expect:
            property
            property.deprecation.replacement == key
            property.deprecation.level == 'warning'

        and: 'the replacement is a current property'
            metadataProperties.find { it.name == key && !it.deprecated }

        where:
            alias                                  | key
            'async.mail.default.attempt-interval'  | 'async.mail.defaults.attempt-interval'
            'async.mail.default.max-attempt-count' | 'async.mail.defaults.max-attempt-count'
    }

    private static Map readMetadata() {
        // The metadata of this module, not one of the other modules on the classpath
        final classes = new File(AsyncMailConfigProperties.protectionDomain.codeSource.location.toURI())
        new JsonSlurper().parse(new File(classes, 'META-INF/spring-configuration-metadata.json')) as Map
    }

    private static Object valueOf(AsyncMailConfigProperties config, String name) {
        name.substring(PREFIX.length()).tokenize('.').inject(config as Object) { Object value, String segment ->
            value[segment.replaceAll(/-(\w)/) { String all, String letter -> letter.toUpperCase() }]
        }
    }

    private static String canonical(String name) {
        name.toLowerCase().replace('-', '')
    }
}
