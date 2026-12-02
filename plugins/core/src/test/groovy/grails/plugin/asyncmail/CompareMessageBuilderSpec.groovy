package grails.plugin.asyncmail

import spock.lang.Specification

import grails.plugins.mail.MailMessageBuilder

/**
 * @author Vitalii Samolovskikh aka Kefir, Puneet Behl
 */
class CompareMessageBuilderSpec extends Specification {

    void 'preserves every public MailMessageBuilder method in the async builder'() {
        setup:
            final ammbMethods  = AsyncMailMessageBuilder.metaClass.methods
            final mbMethods = MailMessageBuilder.metaClass.methods

            // Remove these methods as they are not part of MailMessageBuilder api
            // and has found to be missing from AsyncMailMessageBuilder with some
            // versions of Groovy which will make the test fail.
            final methodsToRemove = [
                    'getProperty',
                    'setProperty',
                    'invokeMethod',
                    'access$0',
                    'pfaccess$0',
                    'pfaccess$1'
            ]
            mbMethods.removeAll {
                methodsToRemove.contains(it.name)
            }

        expect:
            mbMethods.every { MetaMethod mbm ->
                mbm.public && ammbMethods.find {
                    it.public &&
                    it.name == mbm.name &&
                    it.returnType == mbm.returnType &&
                    it.signature == mbm.signature
                }
            }
    }
}
