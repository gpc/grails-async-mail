# 🧩 Grails Async Mail Plugin

[![Build](https://github.com/gpc/grails-async-mail/actions/workflows/build.yml/badge.svg?event=push)](https://github.com/gpc/grails-async-mail/actions/workflows/build.yml)

## 📜 Description

Grails Async Mail is a plugin for sending email messages asynchronously. It persists email messages to the
database with Grails domain classes and sends them by a scheduled Quartz job. Mail is sent on a different thread, with
the `sendMail` (or `sendAsyncMail`) method returning instantly, is not waiting for the mail to be actually sent. If
the SMTP server isn't available, or other errors occur, the plugin can be set to retry later.

The plugin depends on the Grails [Quartz](https://github.com/apache/grails-core/tree/7.0.x/grails-quartz) and [Mail](https://github.com/apache/grails-core/tree/7.0.x/grails-mail) plugins. You also need a persistence provider plugin, [hibernate5](https://github.com/apache/grails-core/tree/7.0.x/grails-data-hibernate5) (or the appropriate version of hibernate for previous Grails versions) and [mongodb](https://github.com/apache/grails-core/tree/7.0.x/grails-data-mongodb) are supported.

## 🔗 Links


* The plugin in the Grails Plugin Portal: <https://grails.apache.org/plugins/tags/mail.html>
* The VCS repository (GitHub): <https://github.com/gpc/grails-async-mail>
* The issue tracker (GitHub): <https://github.com/gpc/grails-async-mail/issues>

## 📦 Installation

To install just add the plugin to the dependencies block of `build.gradle`:

For Grails 7
```groovy
implementation 'io.github.gpc:grails-async-mail:5.0.0-SNAPSHOT'

// Optional: a web UI for browsing and managing the mail queue (includes grails-async-mail)
implementation 'io.github.gpc:grails-async-mail-ui:5.0.0-SNAPSHOT'
```

The messages are stored with the GORM implementation of your application, Hibernate 5
(`org.apache.grails:grails-data-hibernate5`) or MongoDB (`org.apache.grails:grails-data-mongodb`).
With MongoDB, also set `async.mail.persistence-provider: mongodb`.

For Grails 6
```groovy
implementation 'io.github.gpc:asynchronous-mail:4.0.0'
```

For Grails 5
```groovy
implementation 'io.github.gpc:asynchronous-mail:3.1.2'
```

For grails 4
```groovy
compile 'io.github.gpc:asynchronous-mail:3.0.0'
```

For Grails 3.3
```groovy
compile 'org.grails.plugins:asynchronous-mail:2.0.2'
```

For Grails 3.2.11 and earlier
```groovy
compile 'org.grails.plugins:asynchronous-mail:2.0.2-3.2.x'
```

## ⚙️ Configuration

The plugin is configured with Spring Boot configuration properties under the `async.mail` prefix, for example in
`grails-app/conf/application.yml`. These are the defaults:

```yaml
async:
  mail:
    defaults:
      attempt-interval: 5m        # Minimum interval between attempts to send a message
      max-attempt-count: 1        # Max attempts per message
    send-repeat-interval: 1m
    expired-collector-repeat-interval: 607s
    messages-at-once: 100
    send-immediately: true
    clear-after-sent: false       # true, false or attachments
    disable: false
    use-flush-on-save: true
    persistence-provider: hibernate5   # hibernate5 or mongodb
    new-session-on-immediate-send: false
    task-pool-size: 1
    capture-smtp-transcript: false
    smtp-transcript-max-size: 1048576
```

|Option|Default|Description|
|------|-------|-----------|
|`async.mail.defaults.attempt-interval`|`5m`|The default minimum interval between attempts to send a message.|
|`async.mail.defaults.max-attempt-count`|`1`|The default max attempts count per message.|
|`async.mail.send-repeat-interval`|`1m`|The repeat interval between starts of the `MailJob` which sends email messages.|
|`async.mail.expired-collector-repeat-interval`|`607s`|The repeat interval between starts of the `ExpiredMessagesCollectorJob` which marks messages as `EXPIRED` when their end date has passed.|
|`async.mail.messages-at-once`|`100`|The max count of messages which are sent per job run.|
|`async.mail.send-immediately`|`true`|If `true` then the `MailJob` is started immediately after a message was created.|
|`async.mail.clear-after-sent`|`false`|If `true` then messages are deleted after they are sent. If `attachments` then only the attachments of sent messages are deleted.|
|`async.mail.disable`|`false`|If `true` then the jobs aren't started.|
|`async.mail.use-flush-on-save`|`true`|By default the plugin flushes all changes to the DB on every step of the sending process to prevent resending, but it makes overhead. You can set this property to `false` for better performance, but then there is no guarantee that a message isn't sent twice.|
|`async.mail.persistence-provider`|`hibernate5`|The persistence provider. Possible values are `hibernate5` and `mongodb`.|
|`async.mail.new-session-on-immediate-send`|`false`|If `true` a new DB session is created for storing a message in the DB. It's needed if you want to send an email in case of an error when all changes in the DB are rolled back.|
|`async.mail.task-pool-size`|`1`|Max count of parallel tasks for sending messages concurrently.|
|`async.mail.capture-smtp-transcript`|`false`|If `true` the JavaMail SMTP debug output of every send attempt is stored with the attempt. The output can contain sensitive data, such as message content and, depending on the SMTP server, credentials.|
|`async.mail.smtp-transcript-max-size`|`1048576`|The max number of characters of a stored SMTP transcript. Longer transcripts are truncated.|

Durations accept the Spring Boot formats, such as `500ms`, `30s`, `5m` or a plain number of milliseconds.

Configure the [Mail Plugin](https://github.com/apache/grails-core/tree/7.0.x/grails-mail). The Async Mail Plugin uses
the Mail Plugin for sending messages to the SMTP server.

## 📖 Usage

Inject `AsyncMailService` (bean name `asyncMailService`) into your class:

```groovy
import grails.plugin.asyncmail.AsyncMailService

AsyncMailService asyncMailService
```

Then use it as you would use the `mailService` of the Mail Plugin:

```groovy
asyncMailService.sendMail {
    // Mail parameters
    to 'john.smith@example.com'
    subject 'Test'
    html '<body><u>Test</u></body>'
    attachBytes 'test.txt', 'text/plain', byteBuffer

    // Additional asynchronous parameters (optional)
    beginDate new Date(System.currentTimeMillis()+60000)    // Starts after one minute, default current date
    endDate new Date(System.currentTimeMillis()+3600000)   // Must be sent in one hour, default infinity
    maxAttemptsCount 3   // Max 3 attempts to send, default 1
    attemptInterval 300000    // Minimum five minutes between attempts, default 300000 ms
    delete true    // Marks the message for deleting after sent
    immediate true    // Run the send job after the message was created
    priority 10   // If priority is greater then message will be sent faster
}
```

Every attempt to send a message is recorded as a `SendAttempt`, which also holds the SMTP transcript when
`async.mail.capture-smtp-transcript` is enabled. The attempts are deleted together with their message, both when the
plugin deletes a sent message and when a message is deleted in the UI. If your own code deletes messages, use
`AsyncMailPersistenceService.delete(message, flush)` so that the attempts are deleted as well.

See [`examples/app1`](examples/app1) and [`examples/app2`](examples/app2) for example applications.

## 🖥️ The UI plugin

The optional `grails-async-mail-ui` plugin adds pages for listing, filtering, viewing, editing, aborting and deleting
queued messages, viewing their send attempts, and sending a test message. Add the dependency and open `/mail` in
your application.

The base URL can be changed:

```yaml
async:
  mail:
    ui:
      url-base: /admin/mail
```

The pages show message content and recipients and let users change and delete messages, so make sure that only
administrators can reach them. The plugin doesn't add any access control or CSRF protection by itself; use for example
[Spring Security](https://github.com/apache/grails-core/tree/7.0.x/grails-spring-security) to secure the URLs.

## ⬆️ Upgrading from 4.x

* The artifact is now `io.github.gpc:grails-async-mail`. The UI that was generated with
  `create-asynchronous-mail-controller` is replaced by the `grails-async-mail-ui` plugin.
* The plugin no longer brings in Hibernate 5. Your application has to depend on a GORM implementation itself, as Grails
  applications normally do (see Installation).
* The plugin now depends on the Grails Mail and Quartz plugins that are released with Grails,
  `org.apache.grails:grails-mail` and `org.apache.grails:grails-quartz`. If your application declares
  `org.grails.plugins:grails-mail` or an older `grails-quartz` itself, remove it or change it to the
  `org.apache.grails` artifact of your Grails version, so that only one version is on the classpath.
* Classes are renamed from `AsynchronousMail*` to `AsyncMail*`. These old names still work, but are deprecated and
  will be removed in 6.0.0:

  |Deprecated|Use instead|
  |----------|-----------|
  |`AsynchronousMailService`|`AsyncMailService`|
  |`AsynchronousMailService.sendAsynchronousMail(Closure)`|`AsyncMailService.sendMail(Closure)` or `sendAsyncMail(Closure)`|
  |`AsynchronousMailMessageBuilder`|`AsyncMailMessageBuilder`|
  |`AsynchronousMailMessageBuilderFactory`|`AsyncMailMessageBuilderFactory`|
  |`AsynchronousMailConfigService`|`AsyncMailConfigProperties`|
  |`grails.plugin.asyncmail.Validator`|`grails.plugin.asyncmail.util.Validator`|

  The bean names `asynchronousMailService`, `asynchronousMailMessageBuilderFactory` and
  `asynchronousMailConfigService` also still work.
* The configuration prefix is `async.mail` instead of `asynchronous.mail`, and intervals are durations (see above).
  The old `asynchronous.mail.*` keys still work until 6.0.0, with a deprecation warning at startup. If both an old and
  a new key are set, the new key is used.
* These renames have no deprecated alias and need changes in your code:
  * The domain classes `AsynchronousMailMessage` and `AsynchronousMailAttachment` are now `AsyncMailMessage` and
    `AsyncMailAttachment`. Their tables are unchanged.
  * The internal services are now `AsyncMailPersistenceService`, `AsyncMailProcessService` and `AsyncMailSendService`,
    and the send job is now `MailJob`.
  * The plugin name, used in `dependsOn` and `loadAfter` of other plugins, is now `asyncMail`.
* The `async_mail_mess` table has a new `message_key` column, send attempts are stored in the new `async_mail_log`
  table, and there is a new index on `async_mail_mess.status`. Messages created by 4.x get their key when they are
  processed. To update the database:
  * With `dbCreate: update`, Hibernate adds the column and the table.
  * With the [Database Migration Plugin](https://github.com/apache/grails-core/tree/7.0.x/grails-data-hibernate5/dbmigration),
    include the change log of the plugin at the end of your change log:

    ```groovy
    databaseChangeLog = {
        // ... your own change sets and includes
        include(file: 'grails-async-mail/migrations/changelog.groovy')
    }
    ```

    It only creates what is missing, so it sets up an empty database, skips the tables that your own change log
    already created, and upgrades a database of any earlier version since 1.0, including the columns that versions
    before 4.x didn't have. The change logs are tested with PostgreSQL and MySQL.
* Databases created by version 2.0.0 to 2.0.2 or 3.0.0 to 3.1.1 have the `alternative` column as `varchar(255)`, so
  the text alternative of an HTML message can't be longer than 255 characters, also with 4.x. The change log of the
  plugin changes the column to a text column (except on Oracle), but Hibernate's `dbCreate: update` doesn't change
  existing columns, so change it yourself, for example on PostgreSQL with
  `ALTER TABLE async_mail_mess ALTER COLUMN alternative TYPE text` or on MySQL with
  `ALTER TABLE async_mail_mess MODIFY alternative LONGTEXT`.

## 📝 Logging

To enable full logging for the plugin add the following to `grails-app/conf/application.yml`:

```yaml
logging:
  level:
    grails.app.jobs.grails.plugin.asyncmail: TRACE
    grails.app.services.grails.plugin.asyncmail: TRACE
    grails.plugin.asyncmail: TRACE
    grails.plugins.quartz: DEBUG
```

## 🗂️ Indexes

A recommendation is to create an index on the `async_mail_mess.status` column. It's result of my heuristic observations. Only DBA have to create indexes anyway.

## 🐞 Issue tracking

You can report bugs on [GitHub](https://github.com/gpc/grails-async-mail/issues?state=open).
You also can ask questions in the [Grails Community Slack Channels](https://slack.grails.org/).
Please enable logs and attach them to your issue.

## 🤝 Contribution

If you want to contribute to the plugin just open a pull request to the repository
<https://github.com/gpc/grails-async-mail>.
