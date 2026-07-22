package com.dashboard.core.error;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * A feature needs a credential the deployment hasn't supplied — the TMDB key,
 * the IGDB client id/secret. Maps to 503 rather than 500 because nothing is
 * broken: the endpoint works as soon as the value is set. Only the features
 * that call out to a third party fail this way; the rest of the module (all of
 * its CRUD) keeps working, so a dashboard with no keys is still fully usable.
 *
 * <p>The message names the missing setting so the UI can tell the user what to
 * add. It must never contain the credential itself.
 */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class NotConfiguredException extends RuntimeException {

    public NotConfiguredException(String message) {
        super(message);
    }
}
