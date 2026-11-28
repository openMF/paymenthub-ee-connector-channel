package org.mifos.connector.channel.camel;

/**
 * A request named a tenant this connector isn't configured for. A client error: the API answers 400 (PHEE-509;
 * it was a RuntimeException, and some endpoints answered 200 for it).
 */
public class UnknownTenantException extends RuntimeException {

    public UnknownTenantException(String tenantId) {
        super("Requested tenant " + tenantId + " not configured in the connector!");
    }
}
