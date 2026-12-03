package grails.plugin.asyncmail

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j

import org.quartz.Scheduler
import org.quartz.TriggerKey

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.ApplicationContext

import grails.plugins.quartz.JobDescriptor
import grails.plugins.quartz.JobManagerService

/**
 * Schedules the send job and the expired messages collector job when the application has started,
 * unless asynchronous mail sending is disabled.
 */
@Slf4j
@CompileStatic
class AsyncMailJobScheduler implements ApplicationRunner {

    private final ApplicationContext applicationContext
    private final AsyncMailConfigProperties config

    AsyncMailJobScheduler(ApplicationContext applicationContext, AsyncMailConfigProperties config) {
        this.applicationContext = applicationContext
        this.config = config
    }

    @Override
    void run(ApplicationArguments args) {
        if (!config.disable) {
            removeOldTriggers()
            scheduleJobs()
        } else {
            log.info(
                    'Asynchronous mail sending is disabled by configuration ' +
                    '(async.mail.disable=true)'
            )
        }
    }

    /**
     * Schedule the send and the messages collector jobs.
     */
    private void scheduleJobs() {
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
    private void removeOldTriggers() {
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
