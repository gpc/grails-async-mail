package grails.plugin.asyncmail

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import org.quartz.Scheduler
import org.quartz.TriggerKey

import org.springframework.beans.factory.BeanFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.mail.MailSender

import grails.plugins.mail.MailConfigurationProperties
import grails.plugins.mail.MailMessageContentRenderer
import grails.plugins.quartz.JobDescriptor
import grails.plugins.quartz.JobManagerService

@Slf4j
@CompileStatic
@AutoConfiguration
@EnableConfigurationProperties(AsyncMailConfigProperties)
class AsyncMailAutoConfiguration {

    // TODO 6.0.0: Create a plain AsyncMailMessageBuilderFactory and drop the old bean name
    @ConditionalOnMissingBean(AsyncMailMessageBuilderFactory)
    @Bean(name = ['asyncMailMessageBuilderFactory', 'asynchronousMailMessageBuilderFactory'])
    AsynchronousMailMessageBuilderFactory asyncMailMessageBuilderFactory(
            AsyncMailConfigProperties config,
            ObjectProvider<MailConfigurationProperties> mailConfig,
            ObjectProvider<MailMessageContentRenderer> mailMessageContentRenderer,
            @Qualifier('mailSender') ObjectProvider<MailSender> mailSender
    ) {
        new AsynchronousMailMessageBuilderFactory(
                config: config,
                mailConfig: mailConfig.getIfAvailable { new MailConfigurationProperties() },
                mailMessageContentRenderer: mailMessageContentRenderer.ifAvailable,
                mailSender: mailSender.ifAvailable
        )
    }

    // TODO 6.0.0: Create a plain AsyncMailService and drop the old bean name
    @ConditionalOnMissingBean(AsyncMailService)
    @Bean(name = ['asyncMailService', 'asynchronousMailService'])
    AsynchronousMailService asyncMailService(
            AsyncMailPersistenceService persistenceService,
            AsyncMailMessageBuilderFactory messageBuilderFactory,
            AsyncMailConfigProperties config
    ) {
        new AsynchronousMailService(
                persistenceService,
                messageBuilderFactory,
                config
        )
    }

    // TODO 6.0.0: Remove
    @Bean
    @ConditionalOnMissingBean(AsynchronousMailConfigService)
    AsynchronousMailConfigService asynchronousMailConfigService(AsyncMailConfigProperties config) {
        new AsynchronousMailConfigService(config)
    }

    @Bean
    ApplicationRunner asyncMailApplicationRunner(
            ApplicationContext applicationContext,
            AsyncMailConfigProperties config
    ) {
        { args ->
            if (!config.disable) {
                removeOldTriggers(applicationContext)
                scheduleJobs(config)
            } else {
                log.info(
                        'Asynchronous mail sending is disabled by configuration ' +
                        '(async.mail.disable=true)'
                )
            }
        } as ApplicationRunner
    }

    /**
     * Schedule the send and the messages collector jobs.
     */
    private static void scheduleJobs(AsyncMailConfigProperties config) {
        // Schedule the send job
        long interval = config.sendRepeatInterval.toMillis()
        log.debug(
                'Scheduling the AsyncMailJob with repeat interval {}ms',
                interval
        )
        MailJob.schedule(interval)

        // Schedule the collector job
        interval = config.expiredCollectorRepeatInterval.toMillis()
        log.debug(
                'Scheduling the ExpiredMessagesCollectorJob with repeat interval {}ms',
                interval
        )
        ExpiredMessagesCollectorJob.schedule(interval)
    }

    /**
     * Remove old triggers for the send and the messages collector jobs.
     *
     * This is necessary when the plugin is used in cluster mode
     * to avoid multiple executions of the jobs.
     */
    private static void removeOldTriggers(BeanFactory applicationContext) {
        final jobManagerService = applicationContext.getBean(
                'jobManagerService',
                JobManagerService
        )
        final scheduler = applicationContext.getBean(
                'quartzScheduler',
                Scheduler
        )
        List<JobDescriptor> jobDescriptors = []
        ['AsyncMail', 'AsynchronousMail'].each { String jobGroup ->
            jobDescriptors.addAll(jobManagerService.getJobs(jobGroup))
        }

        log.debug('Removing old triggers for the AsyncMailJob')
        final sendJobDescriptors = jobDescriptors.findAll {
            it.name in [
                    MailJob.name,
                    'grails.plugin.asyncmail.AsyncMailJob',
                    'grails.plugin.asyncmail.AsynchronousMailJob'
            ]
        }
        sendJobDescriptors.each { JobDescriptor jobDescriptor ->
            jobDescriptor.triggerDescriptors?.each {
                final triggerKey = new TriggerKey(it.name, it.group)
                scheduler.unscheduleJob(triggerKey)
                log.debug(
                        'Removed the trigger [{}] for the AsyncMailJob',
                        triggerKey
                )
            }
        }

        log.debug('Removing old triggers for the ExpiredMessagesCollectorJob')
        final collectorJobDescriptor = jobDescriptors.find {
            it.name == ExpiredMessagesCollectorJob.name
        }
        collectorJobDescriptor?.triggerDescriptors?.each {
            final triggerKey = new TriggerKey(it.name, it.group)
            scheduler.unscheduleJob(triggerKey)
            log.debug(
                    'Removed the trigger [{}] for the ExpiredMessagesCollectorJob',
                    triggerKey
            )
        }
    }
}
