package ph.lechon.backend.common;

/** A problem with what the client sent. The API answers HTTP 400 with this message. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
