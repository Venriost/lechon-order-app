package ph.lechon.backend.common;

/** Login / refresh / logout was refused. The API answers HTTP 401 with this message. */
public class AuthFailedException extends RuntimeException {
    public AuthFailedException(String message) {
        super(message);
    }
}
