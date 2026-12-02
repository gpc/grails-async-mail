databaseChangeLog = {
    include(file: 'grails-async-mail/migrations/001-init.groovy')
    include(file: 'grails-async-mail/migrations/002-send-attempt.groovy')
}