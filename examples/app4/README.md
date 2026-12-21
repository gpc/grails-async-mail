# App with integration tests for the database migrations of the Grails Async Mail Plugin

The app runs the Liquibase change logs of the plugin with the Database Migration Plugin on startup,
against PostgreSQL and MySQL in containers started by [Testcontainers](https://java.testcontainers.org/),
so it needs Docker. `./gradlew :example-app4:check` runs the integration tests in these scenarios:

| Scenario | PostgreSQL | MySQL |
|----------|------------|-------|
| A database of version 3.0, also used by 4.x, upgraded with the change logs | `integrationTest` | `integrationTestMySql` |
| A database of version 1.x, upgraded with the change logs | `integrationTestUpgradeFrom1x` | |
| An empty database, set up with the change logs | `integrationTestFreshInstall` | `integrationTestMySqlFreshInstall` |
| A database of version 4.x, upgraded by Hibernate (`dbCreate: update`) | `integrationTestDbCreateUpdate` | `integrationTestMySqlDbCreateUpdate` |

The app uses Hibernate 5. Run the same scenarios with Hibernate 7 with
`./gradlew :example-app4:check -PhibernateVersion=7`.

The databases of earlier versions are set up by the `legacy-*.sql` scripts in `src/main/resources`, which
describe how their schemas differ. The 3.0 schema is the one of 4.x, except that the `alternative` column
is a `varchar(255)` instead of a text column.
