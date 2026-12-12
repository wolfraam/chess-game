package io.github.wolfraam.chessgame.pgn;

import java.io.Serial;

/**
 * Thrown when in illegal PGN is imported.
 */
public class IllegalPGNException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public IllegalPGNException(final String message) {
        super(message);
    }
}
