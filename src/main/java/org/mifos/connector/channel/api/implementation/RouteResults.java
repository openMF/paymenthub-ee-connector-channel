package org.mifos.connector.channel.api.implementation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.camunda.zeebe.client.api.command.ClientStatusException;
import io.grpc.Status;
import org.apache.camel.Exchange;
import org.json.JSONObject;
import org.mifos.connector.channel.camel.UnknownTenantException;
import org.mifos.connector.channel.gsma_api.GsmaP2PResponseDto;
import org.mifos.connector.exceptionmapper.RouteFailedException;

/**
 * Turns the exchange a payment route left behind into the API's answer.
 *
 * <p>
 * The controllers only checked for a Zeebe rejection, then parsed whatever body the exchange held, with unknown fields
 * ignored, and answered 200. So a request the route rejected (bean validation, a bad format, an unknown tenant, any
 * other failure) got 200 with a null {@code transactionId}, and the caller couldn't tell it from an accepted one
 * (PHEE-509).
 * </p>
 */
final class RouteResults {

    private RouteResults() {}

    /**
     * The started transaction's id, or an exception for the API to answer with:
     * <ul>
     * <li>a Zeebe rejection: {@link ClientStatusException} (412), as before;</li>
     * <li>a status the route set (400 for validation): {@link RouteFailedException} with that status and body;</li>
     * <li>an unknown tenant: 400;</li>
     * <li>any other route failure, or a body without a {@code transactionId}: 500.</li>
     * </ul>
     */
    static GsmaP2PResponseDto transactionStarted(Exchange exchange, ObjectMapper objectMapper) throws JsonProcessingException {
        Exception failure = exchange.getException() != null ? exchange.getException()
                : exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class);
        if (failure instanceof ClientStatusException) {
            throw new ClientStatusException(Status.FAILED_PRECONDITION, failure);
        }
        Integer status = exchange.getIn().getHeader(Exchange.HTTP_RESPONSE_CODE, Integer.class);
        String body = exchange.getIn().getBody(String.class);
        if (status != null && status >= 400) {
            throw new RouteFailedException(status, body);
        }
        if (failure instanceof UnknownTenantException) {
            throw new RouteFailedException(400, error(failure.getMessage()));
        }
        if (failure != null) {
            throw new RouteFailedException(500, error("The request failed: " + failure.getClass().getSimpleName()));
        }
        GsmaP2PResponseDto response = body == null ? null : objectMapper.readValue(body, GsmaP2PResponseDto.class);
        if (response == null || response.transactionId == null || response.transactionId.isBlank()) {
            throw new RouteFailedException(500, error("The request started no transaction"));
        }
        return response;
    }

    private static String error(String message) {
        return new JSONObject().put("error", message).toString();
    }
}
