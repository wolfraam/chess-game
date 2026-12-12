package io.github.wolfraam.chessgame.result;

import io.github.wolfraam.chessgame.board.Side;

/**
 * Possible result types of a chess game.
 */
public enum ChessGameResultType {
    WHITE_WINS("1-0"), BLACK_WINS("0-1"), DRAW("1/2-1/2");

    /**
     * The PGN result of a game that is not finished, or whose result is not known.
     */
    public static final String PGN_UNKNOWN = "*";

    public static ChessGameResultType fromWinningSide(final Side side) {
        if (side == Side.BLACK) {
            return BLACK_WINS;
        } else {
            return WHITE_WINS;
        }
    }

    /**
     * @return the result type of a PGN result ("1-0", "0-1" or "1/2-1/2", spaces are ignored), or null for "*" and
     * anything else.
     */
    public static ChessGameResultType fromPgn(final String pgnResult) {
        if (pgnResult != null) {
            final String result = pgnResult.replace(" ", "");
            for (final ChessGameResultType chessGameResultType : values()) {
                if (chessGameResultType.pgn.equals(result)) {
                    return chessGameResultType;
                }
            }
        }
        return null;
    }

    /**
     * @return the PGN result of the result type, "*" for null.
     */
    public static String toPgn(final ChessGameResultType chessGameResultType) {
        return chessGameResultType == null ? PGN_UNKNOWN : chessGameResultType.pgn;
    }

    private final String pgn;

    ChessGameResultType(final String pgn) {
        this.pgn = pgn;
    }

    /**
     * @return the result as PGN writes it: "1-0", "0-1" or "1/2-1/2".
     */
    public String toPgn() {
        return pgn;
    }
}
