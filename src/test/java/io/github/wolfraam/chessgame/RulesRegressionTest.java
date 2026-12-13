package io.github.wolfraam.chessgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.wolfraam.chessgame.board.Board;
import io.github.wolfraam.chessgame.board.Piece;
import io.github.wolfraam.chessgame.board.Square;
import io.github.wolfraam.chessgame.move.IllegalMoveException;
import io.github.wolfraam.chessgame.move.Move;
import io.github.wolfraam.chessgame.notation.NotationType;
import io.github.wolfraam.chessgame.result.DrawType;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Regression tests for rules, move parsing and board edge cases.
 */
class RulesRegressionTest {

    @ParameterizedTest
    @ValueSource(strings = {
            // a white pawn on the first rank, a black pawn on the last rank
            "4k3/8/8/8/8/8/8/P3K3 w - - 0 1",
            "4k3/8/8/8/8/8/8/P3K3 b - - 0 1",
            "p3k3/8/8/8/8/8/8/4K3 w - - 0 1",
            "P3k3/8/8/8/8/8/8/4K3 b - - 0 1"})
    void testPawnOnBackRankDoesNotCrash(final String fen) {
        final ChessGame chessGame = new ChessGame(fen);
        chessGame.getLegalMoves();
        chessGame.getGameResult();
        // the position is reported as illegal instead of crashing
        assertEquals("there is a", chessGame.getIllegalPositionReason().substring(0, 10));
    }

    @Test
    void testCastleNotationIsNotAKingMove() {
        // the king on f1 can step to g1, but that is not castling
        final ChessGame chessGame = new ChessGame("4k3/8/8/8/8/8/8/5K1R w - - 0 1");
        assertThrows(IllegalMoveException.class, () -> chessGame.playMove(NotationType.SAN, "O-O"));
        assertThrows(IllegalMoveException.class, () -> chessGame.playMove(NotationType.FAN, "O-O"));
    }

    @Test
    void testPawnPushNotationIsNotACapture() {
        final ChessGame chessGame = new ChessGame("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1");
        assertThrows(IllegalMoveException.class, () -> chessGame.playMove(NotationType.SAN, "d5"));
        assertThrows(IllegalMoveException.class, () -> chessGame.playMove(NotationType.SAN, "cxd5"));
        chessGame.playMove(NotationType.SAN, "exd5");
        assertEquals(new Move(Square.E4, Square.D5), chessGame.getLastMove());
    }

    @Test
    void testWrongDisambiguationIsIllegal() {
        final ChessGame chessGame = new ChessGame("4k3/8/8/8/8/5N2/8/4K3 w - - 0 1");
        assertThrows(IllegalMoveException.class, () -> chessGame.playMove(NotationType.SAN, "Nbd2"));
        assertThrows(IllegalMoveException.class, () -> chessGame.playMove(NotationType.SAN, "N1d2"));
        chessGame.playMove(NotationType.SAN, "Nfd2");
        assertEquals(new Move(Square.F3, Square.D2), chessGame.getLastMove());
    }

    @Test
    void testRussianKingMove() {
        // the king "Кр" starts with the letter of the knight "К"
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "ru", "e4 e5 Крe2");
        assertEquals("Ke2", chessGame.getNotationList(NotationType.SAN).get(2));
        chessGame.playMoves(NotationType.LAN, "ru", "Крe8-e7");
        assertEquals("Ke7", chessGame.getNotationList(NotationType.SAN).get(3));
    }

    @Test
    void testThreefoldRepetitionIgnoresEnPassantSquareThatCanNotBeTaken() {
        // after 1. e4 the FEN has the en passant square e3, but no black pawn can take on it: the position is the
        // same as after 3. Ng1 and 5. Ng1
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4 Nf6 Nf3 Ng8 Ng1 Nf6 Nf3 Ng8");
        assertNull(chessGame.getGameResult());
        chessGame.playMove(NotationType.SAN, "Ng1");
        assertEquals(DrawType.THREEFOLD_REPETITION, chessGame.getGameResult().drawType);
    }

    @Test
    void testThreefoldRepetitionKeepsEnPassantSquareThatCanBeTaken() {
        // after 3... d5 white can take en passant on d6, after the knight moves it can not
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4 Nf6 e5 Ng8 Nf3 d5 Ng1 Nf6 Nf3 Ng8 Ng1 Nf6 Nf3 Ng8");
        assertNull(chessGame.getGameResult());
        chessGame.playMoves(NotationType.SAN, "Ng1 Nf6 Nf3 Ng8");
        assertEquals(DrawType.THREEFOLD_REPETITION, chessGame.getGameResult().drawType);
    }

    @Test
    void testReturnedSquaresCanNotChangeTheBoard() {
        final ChessGame chessGame = new ChessGame();
        final Set<Square> occupiedSquares = chessGame.getOccupiedSquares();
        final Set<Square> pawnSquares = chessGame.getSquares(Piece.WHITE_PAWN);
        try {
            occupiedSquares.clear();
            pawnSquares.clear();
        } catch (final UnsupportedOperationException e) {
            // also fine
        }
        assertEquals(32, chessGame.getOccupiedSquares().size());
        assertEquals(8, chessGame.getSquares(Piece.WHITE_PAWN).size());
        assertEquals(20, chessGame.getLegalMoves().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // two ranks without a slash between them, which leaves 7 ranks
            "rnbqkbnrpppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w - - 0 1",
            "rnbqkbnr8/8/8/8/8/PPPPPPPP/RNBQKBNR w - - 0 1"})
    void testFenWithWrongRanksIsIllegal(final String fen) {
        assertThrows(IllegalArgumentException.class, () -> Board.fromFen(fen));
    }
}
