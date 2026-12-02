package app2

import groovy.util.logging.Slf4j

import jakarta.annotation.PreDestroy

import com.icegreen.greenmail.util.GreenMail
import com.icegreen.greenmail.util.ServerSetupTest

@Slf4j
class GreenMailService {

    private GreenMail greenMail

    synchronized void start() {
        if (!greenMail) {
            greenMail = new GreenMail(ServerSetupTest.SMTP)
            greenMail.start()
            log.info('GreenMail started on port {}', greenMail.smtp.port)
        }
    }

    void reset() {
        if (greenMail) {
            greenMail.reset()
            log.debug('GreenMail reset')
        }
    }

    @PreDestroy
    void stop() {
        if (greenMail) {
            greenMail.stop()
            log.info('GreenMail stopped')
        }
    }
}