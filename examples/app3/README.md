# App with integration tests for the Grails Async Mail Plugin with MongoDB

The integration tests use `grails-testing-support-mongodb`, which starts MongoDB in a container with
[Testcontainers](https://java.testcontainers.org/), so they need Docker. If MongoDB is already running on
`localhost:27017`, the tests use that instance instead and delete the plugin's documents in its `app3` database.
Set the MongoDB version with `-DmongodbContainerVersion=<version>`.
