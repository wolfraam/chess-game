package io.github.wolfraam.chessgame.pgn;

import java.io.Serial;

public class PGNVariation extends PGNComment {
    @Serial
    private static final long serialVersionUID = 1L;

    public PGNVariation(final String text) {
        super(text);
    }
}
