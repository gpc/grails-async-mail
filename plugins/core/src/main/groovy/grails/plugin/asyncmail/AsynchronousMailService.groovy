package grails.plugin.asyncmail

import groovy.transform.CompileStatic

/**
 * The pre 5.0.0 name of {@link AsyncMailService}.
 *
 * <p>The plugin creates its mail service as an instance of this class, so it can be injected
 * as either type, by the bean name {@code asyncMailService} or {@code asynchronousMailService}.
 * In 7.0.0 this class will be removed and the bean will be a plain {@link AsyncMailService}.
 *
 * @deprecated since 5.0.0, use {@link AsyncMailService} instead. Will be removed in 7.0.0.
 */
@CompileStatic
@Deprecated(since = '5.0.0', forRemoval = true)
class AsynchronousMailService extends AsyncMailService {

    AsynchronousMailService(
            AsyncMailPersistenceService persistenceService,
            AsyncMailMessageBuilderFactory messageBuilderFactory,
            AsyncMailConfigProperties config
    ) {
        super(persistenceService, messageBuilderFactory, config)
    }
}
