package grails.plugin.asyncmail

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import grails.plugins.Plugin

@Slf4j
@CompileStatic
@SuppressWarnings('unused')
class AsyncMailGrailsPlugin extends Plugin {

    def grailsVersion = '7.0.0 > *'
    def dependsOn = [mail: '* > 5.0.0']
    def loadAfter = [
            'mail',
            'quartz',
            'hibernate5',
            'mongodb'
    ]
}