package org.mifos.connector.exceptionmapper;

/**
 * A Camel route behind an API endpoint failed: the endpoint answers with this status and body instead of a 200.
 */
public class RouteFailedException extends RuntimeException {

    private final int status;
    private final String body;

    public RouteFailedException(int status, String body) {
        super("route failed with HTTP " + status);
        this.status = status;
        this.body = body;
    }

    public int status() {
        return status;
    }

    public String body() {
        return body;
    }
}
