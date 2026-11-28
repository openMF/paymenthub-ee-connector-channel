package org.mifos.connector.exceptionmapper;

import static org.mifos.connector.channel.utils.ConnectorChannelEnum.INTERNAL_SERVER_OCCURRED;
import static org.mifos.connector.channel.utils.ConnectorChannelEnum.PROCESS_DEFINITION_NOT_FOUND;

import io.camunda.zeebe.client.api.command.ClientStatusException;
import org.json.JSONObject;
import org.mifos.connector.channel.camel.UnknownTenantException;
import org.mifos.connector.channel.model.GlobalExceptionMapperDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionMapper {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionMapper.class);

    @ExceptionHandler(ClientStatusException.class)
    public ResponseEntity<GlobalExceptionMapperDTO> handleClientStatusException(ClientStatusException ex) {
        GlobalExceptionMapperDTO exceptionMapperDTO = new GlobalExceptionMapperDTO(PROCESS_DEFINITION_NOT_FOUND.getValue(),
                PROCESS_DEFINITION_NOT_FOUND.getMessage());
        return ResponseEntity.status(HttpStatus.PRECONDITION_FAILED).body(exceptionMapperDTO);
    }

    /** A request naming a tenant this connector isn't configured for: 400 (PHEE-509). */
    @ExceptionHandler(UnknownTenantException.class)
    public ResponseEntity<String> handleUnknownTenant(UnknownTenantException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                .body(new JSONObject().put("error", ex.getMessage()).toString());
    }

    /** A payment route's own failure: its status and body (PHEE-509). */
    @ExceptionHandler(RouteFailedException.class)
    public ResponseEntity<String> handleRouteFailed(RouteFailedException ex) {
        String body = ex.body() == null ? "" : ex.body();
        MediaType type = body.startsWith("{") || body.startsWith("[") ? MediaType.APPLICATION_JSON : MediaType.TEXT_PLAIN;
        return ResponseEntity.status(ex.status()).contentType(type).body(body);
    }

    /**
     * A body Spring couldn't read (broken JSON, a wrong type): 400, nothing was started. It fell to the handler below
     * and was a 500, which callers read as "outcome unknown" (PHEE-509).
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<GlobalExceptionMapperDTO> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new GlobalExceptionMapperDTO(INTERNAL_SERVER_OCCURRED.getValue(), "The request body isn't valid JSON for this API"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<GlobalExceptionMapperDTO> handleException(Exception ex) {
        // logged here, not returned: the message can name internal classes
        LOGGER.error("Request failed", ex);
        GlobalExceptionMapperDTO exceptionMapperDTO = new GlobalExceptionMapperDTO(INTERNAL_SERVER_OCCURRED.getValue(),
                "The request failed; its outcome is unknown");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(exceptionMapperDTO);
    }
}
