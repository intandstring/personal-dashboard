package com.dashboard.core.error;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * An external service the backend proxies (e.g. Open-Meteo) failed or was
 * unreachable. Maps to 502 so the client can tell "the upstream is down"
 * apart from "the dashboard is broken" (500).
 */
@ResponseStatus(HttpStatus.BAD_GATEWAY)
public class UpstreamException extends RuntimeException {

    public UpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
