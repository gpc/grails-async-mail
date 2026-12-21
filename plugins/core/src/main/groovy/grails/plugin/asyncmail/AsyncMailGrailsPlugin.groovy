package grails.plugin.asyncmail

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.ApplicationContext
import org.springframework.mail.MailSender

import grails.compiler.beans.GrailsBeans
import grails.plugins.Plugin
import grails.plugins.mail.MailConfigurationProperties
import grails.plugins.mail.MailMessageContentRenderer

/**
 * The plugin descriptor. {@code @GrailsBeans} compiles its {@code beans} block into the generated
 * {@code AsyncMailAutoConfiguration}, which the Spring annotations of this class move onto.
 */
@Slf4j
@GrailsBeans
@CompileStatic
@AutoConfiguration
@SuppressWarnings('unused')
@EnableConfigurationProperties(AsyncMailConfigProperties)
class AsyncMailGrailsPlugin extends Plugin {

    def grailsVersion = '8.0.2 > *'
    def dependsOn = [mail: '8.0.2 > *']
    def loadAfter = [
            'mail',
            'quartz',
            'hibernate', // The name of the plugins of both Hibernate 5 and 7
            'mongodb'
    ]

    def beans = {
        // TODO 7.0.0: Create a plain AsyncMailMessageBuilderFactory and drop the old bean name
        bean('asyncMailMessageBuilderFactory', AsynchronousMailMessageBuilderFactory)
                .conditionalOnMissingBean(AsyncMailMessageBuilderFactory)
                .aliases('asynchronousMailMessageBuilderFactory') {
                    AsyncMailConfigProperties config,
                    ObjectProvider<MailConfigurationProperties> mailConfig,
                    ObjectProvider<MailMessageContentRenderer> mailMessageContentRenderer,
                    @Qualifier('mailSender') ObjectProvider<MailSender> mailSender ->
                        new AsynchronousMailMessageBuilderFactory(
                                config: config,
                                mailConfig: mailConfig.getIfAvailable { new MailConfigurationProperties() },
                                mailMessageContentRenderer: mailMessageContentRenderer.ifAvailable,
                                mailSender: mailSender.ifAvailable
                        )
                }

        // TODO 7.0.0: Create a plain AsyncMailService and drop the old bean name
        bean('asyncMailService', AsynchronousMailService)
                .conditionalOnMissingBean(AsyncMailService)
                .aliases('asynchronousMailService') {
                    AsyncMailPersistenceService persistenceService,
                    AsyncMailMessageBuilderFactory messageBuilderFactory,
                    AsyncMailConfigProperties config ->
                }

        // TODO 7.0.0: Remove
        bean(AsynchronousMailConfigService).conditionalOnMissingBean() { AsyncMailConfigProperties config -> }

        bean('asyncMailApplicationRunner', ApplicationRunner, AsyncMailJobScheduler) {
            ApplicationContext applicationContext, AsyncMailConfigProperties config ->
        }
    }
}
