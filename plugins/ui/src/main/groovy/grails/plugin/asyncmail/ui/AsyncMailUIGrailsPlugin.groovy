package grails.plugin.asyncmail.ui

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import grails.plugins.Plugin

@Slf4j
@CompileStatic
@SuppressWarnings('unused')
class AsyncMailUIGrailsPlugin extends Plugin {

    def grailsVersion = '8.0.0 > *'
    def dependsOn = [asyncMail: '6.0.0 > *']
}