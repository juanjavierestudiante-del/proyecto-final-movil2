package com.atajo.app.data.user;

/**
 * Error de validación de datos de usuario, con un motivo que la interfaz puede
 * traducir a un mensaje concreto.
 */
public final class UserValidationException extends IllegalArgumentException {

    public enum Reason {
        NAME,
        EMAIL,
        EMAIL_TAKEN,
        PASSWORD,
        PHONE
    }

    private final Reason reason;

    public UserValidationException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
