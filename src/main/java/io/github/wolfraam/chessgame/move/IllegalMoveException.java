package io.github.wolfraam.chessgame.move;

import java.io.Serial;

/**
 * Throws when an illegal move is attempted.
 */
public class IllegalMoveException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public IllegalMoveException(final String message) {
        super(message);
    }
}
