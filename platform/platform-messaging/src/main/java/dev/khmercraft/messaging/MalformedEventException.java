package dev.khmercraft.messaging;

/**
 * A message that cannot be read as an Appendix A envelope. Retrying cannot fix it, so the consumer
 * container sends it straight to the dead-letter queue instead of retrying.
 */
public class MalformedEventException extends RuntimeException {

    public MalformedEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
