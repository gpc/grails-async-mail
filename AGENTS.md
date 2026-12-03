# AGENTS.md

## Project shape

- This is a Grails 8 (`grailsVersion` in `gradle.properties`) / Java 21 multi-project build (`settings.gradle`): `plugins/core` is published as `grails-async-mail`, `plugins/ui` as `grails-async-mail-ui`, and `examples/app1` (Hibernate/H2), `examples/app2` (UI plugin, Hibernate/H2, GreenMail) `examples/app3` (MongoDB) and `examples/app4` (Database Migration Plugin on PostgreSQL and MySQL) are executable test applications. `examples/app2` follows the web application that Grails Forge generates (its build, configuration, layout, assets and i18n), so that the UI plugin is tested in a typical application: update it from a newly generated application when upgrading Grails. The other apps contain only what their tests need.
- The core plugin persists mail as GORM domain objects and sends it later through Quartz; it depends on Grails Mail, Quartz, async and only the provider-neutral GORM API (`grails-datamapping-core`): the application supplies Hibernate 5 or MongoDB, and `async.mail.persistence-provider: mongodb` switches the MongoDB-specific query/update branches. Keep core code provider-neutral (no `org.hibernate` imports, no HQL outside the Hibernate branches). Don't add optional Grails plugins such as `grails-rest-transforms` to the core's compile classpath: their traits are woven into the domain classes, which then fail to load where the plugin is missing (for example when the UI plugin compiles). The UI plugin depends on core and adds GSP/assets plus message-management screens.

## Runtime flow

1. `AsyncMailService.sendAsyncMail`/`sendMail` runs the closure DSL from `AsyncMailMessageBuilder`, validates/saves `AsyncMailMessage`, and optionally calls `MailJob.triggerNow()`.
2. `AsyncMailAutoConfiguration` binds `AsyncMailConfigProperties` and registers the beans, and its `AsyncMailJobScheduler` removes old Quartz triggers (important for clusters) and schedules `MailJob` plus `ExpiredMessagesCollectorJob` unless disabled. The auto-configuration is generated: `@GrailsBeans` compiles the `beans` block of `AsyncMailGrailsPlugin` into it, and registers it in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`; declare beans there, not in a hand-written configuration class or imports file.
3. `AsyncMailProcessService` asks `AsyncMailPersistenceService` for eligible IDs, ordered by priority, end date, attempts, and begin date. It processes IDs in a bounded async task pool with a new GORM session per worker.
4. Each attempt is first marked `ERROR` and flushed when configured to reduce duplicate sends; successful sends become `SENT`, transient `MailException`s become `ATTEMPTED` until attempts are exhausted, and expired messages become `EXPIRED`. Fatal parse/preparation errors do not retry.
5. `AsyncMailSendService` translates the stored message into the Grails Mail DSL, including HTML/alternative bodies, recipients, headers, reply/envelope addresses, and attachments. Every attempt is recorded as a `SendAttempt` (table `async_mail_log`, linked by `messageKey`, deleted with its message by `AsyncMailPersistenceService.delete`); optional SMTP debug output is captured under a lock and stored on the attempt (with truncation).

## Where to make changes

- Message fields, GORM mappings, validation, status helpers: `plugins/core/grails-app/domain/grails/plugin/asyncmail/AsyncMailMessage.groovy`.
- Builder/closure API: `plugins/core/src/main/groovy/grails/plugin/asyncmail/AsyncMailMessageBuilder.groovy`; sending entry point: `AsyncMailService.groovy`.
- Query/update and provider-specific behavior: `AsyncMailPersistenceService.groovy`; processing/retry/concurrency: `AsyncMailProcessService.groovy`; SMTP mapping: `AsyncMailSendService.groovy`.
- Beans and scheduling: the `beans` block of `AsyncMailGrailsPlugin.groovy`, `AsyncMailJobScheduler.groovy`, `MailJob.groovy`, and `ExpiredMessagesCollectorJob.groovy`. UI routes/views live under `plugins/ui/grails-app`; the base URL is `async.mail.ui.url-base` (default `/mail`), and only queued messages (`CREATED`/`ATTEMPTED`) can be edited.

## Configuration and integration notes

- Use the current `async.mail.*` prefix defined by `AsyncMailConfigProperties` (for example `async.mail.send-immediately`, `async.mail.messages-at-once`, `async.mail.persistence-provider`, and `async.mail.capture-smtp-transcript`). `AsyncMailMessageBuilder` takes its message defaults (`async.mail.defaults.*`, `async.mail.clear-after-sent`) from `AsyncMailConfigProperties`, not from raw `Config` lookups. The legacy `asynchronous.mail.*` keys are mapped to the new keys with a deprecation warning by `AsyncMailLegacyConfigEnvironmentPostProcessor` (registered in `META-INF/spring.factories`) until 7.0.0.
- Spring Boot's configuration processor generates `META-INF/spring-configuration-metadata.json` (completion and documentation of the keys in IDEs) from the Java stubs of the Groovy classes (`groovyOptions.javaAnnotationProcessing` in `plugins/core/build.gradle`). The stubs have no initial values or documentation, so the descriptions and defaults of the `async.mail.*` keys, the deprecated `asynchronous.mail.*` keys and the value hints are in `plugins/core/src/main/resources/META-INF/additional-spring-configuration-metadata.json`, which the processor merges: update it when you add or change a configuration property. `ConfigurationMetadataSpec` checks the descriptions, the defaults and the legacy keys. The `async.mail.ui.url-base` key of the UI plugin, which has no properties class, is in its hand-written `spring-configuration-metadata.json`.
- Defaults include a 1-minute send interval, 10m07s expiry collector interval, 100 messages per batch, one worker, Hibernate 5, and `useFlushOnSave=true`. `taskPoolSize` controls parallel sends; JavaMail debug capture is off by default because logs can contain sensitive data.
- `AsyncMailMessage` uses table `async_mail_mess` and join tables for recipient/header collections; a database index on `async_mail_mess.status` is recommended. Hibernate uses a bulk expiry update; MongoDB iterates and saves expired messages.
- The actual SMTP transport is supplied by the Grails Mail plugin. Configure that plugin and the application’s datasource/provider; the async plugin is not an SMTP client by itself.

## Developer workflow

- Use the checked-in wrapper from the repository root; Java 21 is required, also to run Gradle itself (the Grails 8 Gradle plugins need it). `gradle/gradle-daemon-jvm.properties` makes Gradle run on an installed Java 21 whatever `JAVA_HOME` is. The GitHub workflows install the JDK version of `.sdkmanrc`, so update it there. Version 5.0.x for Grails 7 is maintained on the `7.x` branch. Inspect tasks with `./gradlew tasks --all`.
- The configuration cache is enabled (`gradle.properties`), so keep build logic compatible with it: don't use `project` or other tasks at execution time. The `asciidoctor` task is marked as not compatible (the Asciidoctor Gradle plugin doesn't support it), so builds that include `docs` run without the cache, and the grails-publish plugin does the same for the tasks that close and release the staging repository.
- Run unit tests with `./gradlew test` or target a module: `./gradlew :grails-async-mail:test`.
- Run integration tests with `./gradlew integrationTest`, or the database-backed core example tests with `./gradlew :example-app1:integrationTest`; `./gradlew :example-app2:integrationTest` drives the UI plugin over HTTP (with `HttpClientSupport` of `grails-testing-support-http-client`, using a client that doesn't follow redirects) against GreenMail; `./gradlew :example-app3:integrationTest` runs against MongoDB started by `grails-testing-support-mongodb` (needs Docker, or uses a MongoDB already running on `localhost:27017`). `./gradlew :example-app4:check` runs the Liquibase change logs of the plugin against PostgreSQL and MySQL from Testcontainers in several scenarios: upgrading databases of earlier versions (`src/main/resources/legacy-*.sql`), an empty database, and a 4.x database upgraded by `dbCreate: update`; each validates the schema with Hibernate's `SchemaValidator` (see `examples/app4/README.md`).
- Build/check everything with `./gradlew build` or `./gradlew check`; compile/package a plugin with `./gradlew :grails-async-mail:assemble` or `:grails-async-mail-ui:assemble`.
- Run the UI plugin in an example app, with GreenMail as its SMTP server, using `./gradlew :example-app2:bootRun`. Test reports are under `build/reports/tests` and XML results under `build/test-results`.
- For scheduler/queue issues, enable TRACE for `grails.plugin.asyncmail` (all classes, jobs and services included, use `@Slf4j` loggers named after the class, not the `grails.app.<type>` loggers of old Grails versions) as shown in the logging chapter of the documentation; Quartz logs use `grails.plugins.quartz`.

## Testing conventions

- Core unit specs are Spock/Groovy under `plugins/core/src/test/groovy`; persistence and service integration coverage is in `examples/app1/src/integration-test/groovy` using H2/GreenMail-style application fixtures. Keep changes aligned with existing `*Spec.groovy` naming and package paths.
- Preserve `@CompileStatic`/`@GrailsCompileStatic`, constructor injection, GORM transaction annotations, and the existing closure DSL rather than introducing a separate API style.
- When changing message lifecycle, persistence queries, retry behavior, or configuration binding, update both the focused core spec and the relevant `example-app1` integration spec; verify MongoDB branches in the `example-app3` integration specs when touching persistence code. With MongoDB, transactions don't isolate tests (those specs empty the collections in `setup()`) and orphaned associations aren't deleted automatically.

## Backwards compatibility

- The pre 5.0.0 `AsynchronousMail*` names of the public API are kept as `@Deprecated(since = '5.0.0', forRemoval = true)` subclasses or delegates (`AsynchronousMailService`, `AsynchronousMailMessageBuilder`, `AsynchronousMailMessageBuilderFactory`, `AsynchronousMailConfigService`, `grails.plugin.asyncmail.Validator`). The auto-configuration creates the service and factory beans as the deprecated subclasses so that both the old and new types can be injected; places to change in 7.0.0 are marked `TODO 7.0.0`.
- Don't add new behaviour to the deprecated classes; add it to the `AsyncMail*` classes.

## Database migrations

- The Liquibase change logs are in `plugins/core/src/main/resources/grails-async-mail/migrations` and use the Grails Groovy DSL, which requires `databaseChangeLog = { ... }`. `001` is the 4.x schema as Hibernate creates it, followed by change sets that bring the schemas of versions 1.0 to 3.1.1 up to it; later files contain the changes of each version.
- Guard every change set with a precondition (`onFail: 'MARK_RAN'`), so that the change logs work for databases created by Hibernate or by the application's own change log. New columns on existing tables must be nullable, because existing rows have no value and `dbCreate: update` can't add a `NOT NULL` column to them.
- Use the column type properties of `changelog.groovy` (`asyncMailBlobType`, `asyncMailDateTimeType`, `asyncMailBooleanType`) instead of `BLOB`, `TIMESTAMP` and `BOOLEAN`: Liquibase maps those to types that don't match Hibernate on PostgreSQL or MySQL (and MySQL's `TIMESTAMP` can't store the year 3000 used as the default end date).
- When the mapping of a domain class changes, add a change set and run `./gradlew :example-app4:check`.

## Documentation

- The reference documentation is Asciidoc in `docs/src/docs` (project `grails-async-mail-docs`); `README.md` is only a short entry point that links to it. `./gradlew docs` generates the reference documentation and the Groovy API documentation of both plugins (`gapi/`) into `build/docs`, which the workflows publish to GitHub Pages (`snapshot/` from CI, `latest/` and the version from releases). `docs/src/docs/index.tmpl` becomes the index page of the `gh-pages` branch (as `build/docs/ghpages.html`, which the `deploy-github-pages` action publishes as `index.html`).
- Code examples are included from the tested example apps with `include::{examples}/...[tags=...]`, so they are compiled and tested; mark them with `// tag::name[]` and `// end::name[]` (or `# tag::name[]` in YAML). Missing includes fail the build.
- Update the documentation together with the code when behaviour, configuration or the upgrade path changes.
