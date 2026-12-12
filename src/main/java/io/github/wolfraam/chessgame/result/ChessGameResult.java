package io.github.wolfraam.chessgame.result;

/**
 * The result of a chess game.
 */
public class ChessGameResult {
    public final ChessGameResultType chessGameResultType;
    /**
     * Why the game is a draw, or null when it is not a draw.
     */
    public final DrawType drawType;
    /**
     * How the game was won, or null when it is a draw.
     */
    public final WinType winType;

    public ChessGameResult(final ChessGameResultType chessGameResultType) {
        this(chessGameResultType, (DrawType) null);
    }

    public ChessGameResult(final ChessGameResultType chessGameResultType, final DrawType drawType) {
        this.chessGameResultType = chessGameResultType;
        this.drawType = drawType;
        this.winType = null;
    }

    public ChessGameResult(final ChessGameResultType chessGameResultType, final WinType winType) {
        this.chessGameResultType = chessGameResultType;
        this.drawType = null;
        this.winType = winType;
    }
}
