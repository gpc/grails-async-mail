# 🧩 Grails Async Mail Plugin

[![Build](https://github.com/gpc/grails-async-mail/actions/workflows/build.yml/badge.svg?event=push)](https://github.com/gpc/grails-async-mail/actions/workflows/build.yml)

## 📜 Description

Grails Async Mail is a plugin for sending email messages asynchronously. It stores the messages in the database with
GORM and sends them with a scheduled Quartz job, so the method that queues a message returns immediately instead of
waiting for the SMTP server. When the SMTP server isn't available, or another error occurs, the plugin can try again
later.

The optional Grails Async Mail UI plugin adds pages for browsing and managing the queued messages.

## 📖 Documentation

* [Reference documentation](https://gpc.github.io/grails-async-mail/latest/) of the latest release
* [Reference documentation](https://gpc.github.io/grails-async-mail/snapshot/) of the snapshot of the next version

## 📦 Installation

For Grails 8, add the plugin to the dependencies in `build.gradle`:

```groovy
implementation 'io.github.gpc:grails-async-mail:6.0.0-SNAPSHOT'

// Optional: pages for browsing and managing the queued messages (includes grails-async-mail)
implementation 'io.github.gpc:grails-async-mail-ui:6.0.0-SNAPSHOT'
```

Snapshots of the next version are published to the Maven Central snapshot repository, `https://central.sonatype.com/repository/maven-snapshots/`, which has to be added to the repositories.
For Grails 7, use version 5.0.x. See the documentation for the versions for earlier Grails versions, and for upgrading from earlier versions.

## 🚀 Usage

Inject `AsyncMailService` and use it as you would use the `mailService` of the Grails Mail plugin:

```groovy
asyncMailService.sendMail {
    to('mary@example.com')
    subject('Welcome')
    html('<p>Welcome, Mary!</p>')

    // Optional parameters of the asynchronous sending
    priority(10)
    maxAttemptsCount(3)
}
```

## 🐞 Issues and Contributions

Report bugs and ask for features in the [issue tracker](https://github.com/gpc/grails-async-mail/issues), and ask
questions in the [Grails Community Slack](https://slack.grails.org/). Contributions are welcome as pull requests.

The reference documentation is written in Asciidoc in [`docs/src/docs`](docs/src/docs). Generate it, together with
the API documentation, into `build/docs` with:

```shell
./gradlew docs
```
