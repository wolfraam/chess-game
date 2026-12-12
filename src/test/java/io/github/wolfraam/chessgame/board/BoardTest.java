package io.github.wolfraam.chessgame.board;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.wolfraam.chessgame.move.castle.CastleMoveType;
import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BoardTest {

    @Test
    void testEnPassant() {
        final String testFen = "r1bqkbnr/ppp1pppp/2n5/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 3";
        assertTrue(Board.fromFen(testFen).isEnPassant(Square.E5, Square.D6));
    }

    @Test
    void testFen() {
        final String testFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
        assertEquals(testFen, Board.fromFen(testFen).getFen());
    }

    @Test
    void testIllegalFen() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> Board.fromFen("bla"));
    }

    @Test
    void testFixFen() {
        final String fen = "4rr2/2p1n1R1/pq1pkp2/1N6/BpppN1P1/b5B1/8/3K3Q w KQkq - 0 1";
        final String fixedFen = "4rr2/2p1n1R1/pq1pkp2/1N6/BpppN1P1/b5B1/8/3K3Q w - - 0 1";
        assertEquals(fixedFen, Board.fromFen(fen).getInitialFen());
        assertEquals(fixedFen, Board.fromFen(fen).getFen());
    }

    @Test
    void testGetFen() {
        final String fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
        assertEquals(fen, Board.fromFen(fen).getFen());
        assertEquals(fen, Board.fromFen(fen).getInitialFen());
        assertEquals(fen, Board.fromInitialPosition().getFen());
        assertEquals(fen, Board.fromInitialPosition().getInitialFen());
    }

    @Test
    void testFenWithoutCounters() {
        assertEquals("4k3/8/8/8/8/8/8/4K3 w - - 0 1", Board.fromFen("4k3/8/8/8/8/8/8/4K3 w - -").getFen());
        assertEquals("4k3/8/8/8/8/8/8/4K3 b - - 7 1", Board.fromFen("4k3/8/8/8/8/8/8/4K3 b - - 7").getFen());
        assertEquals("4k3/8/8/8/8/8/8/4K3 b - - 7 9", Board.fromFen("  4k3/8/8/8/8/8/8/4K3   b - -  7 9 ").getFen());
        assertEquals("4k3/8/8/8/8/8/8/4K3 b - - 0 1", Board.fromFen("4k3/8/8/8/8/8/8/4K3 b").getFen());
        assertEquals("r3k3/8/8/8/8/8/8/4K3 b q - 0 1", Board.fromFen("r3k3/8/8/8/8/8/8/4K3 b q").getFen());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "4k3/8/8/8/8/8/8/4K3",
            "4k3/8/8/8/8/8/8/4K3 w - - 0 1 x",
            "4k3/8/8/8/8/8/8/4K3 x - - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w - z9 0 1",
            "4k3/8/8/8/8/8/8/4K3 w - - a 1",
            "4k3/8/8/8/8/8/8/4K3 w - - 0 b",
            "4k3/8/8/8/8/8/8/4X3 w - - 0 1",
            "4k3/8/8/8/8/8/8/4K3/8 w - - 0 1",
            "4k3/8/8/8/8/8/8/4K w - - 0 1",
            "4k4/8/8/8/8/8/8/4K3 w - - 0 1",
            "4k3/8/8/8/8/8/8/4K3p w - - 0 1",
            "4k3/8/8/8/8/8/8/9 w - - 0 1"
    })
    void testInvalidFen(final String fen) {
        Assertions.assertThrows(IllegalArgumentException.class, () -> Board.fromFen(fen));
    }

    @Test
    void testFenFields() {
        final Board board = Board.fromFen("r3k2r/8/8/3pP3/8/8/8/R3K3 w Qk d6 3 20");
        assertEquals(EnumSet.of(CastleMoveType.WHITE_QUEEN_SIDE, CastleMoveType.BLACK_KING_SIDE), board.getCastlingRights());
        assertEquals(Square.D6, board.getEnPassantTarget());
        assertEquals(3, board.getHalfMoveCount());
        assertEquals(20, board.getFullMoveCount());
        assertNull(Board.fromInitialPosition().getEnPassantTarget());
        assertEquals(EnumSet.noneOf(CastleMoveType.class), Board.fromFen("4k3/8/8/8/8/8/8/4K3 w - -").getCastlingRights());
    }

    @Test
    void testPiecePlacement() {
        final String piecePlacement = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR";
        final Map<Square, Piece> square2Piece = Board.parsePiecePlacement(piecePlacement);
        assertEquals(32, square2Piece.size());
        assertEquals(Piece.WHITE_PAWN, square2Piece.get(Square.E4));
        assertEquals(Piece.BLACK_KING, square2Piece.get(Square.E8));
        assertEquals(piecePlacement, Board.getPiecePlacement(square2Piece));
        assertEquals("8/8/8/8/8/8/8/8", Board.getPiecePlacement(Map.of()));
        Assertions.assertThrows(IllegalArgumentException.class, () -> Board.parsePiecePlacement("8/8"));
    }

    @Test
    void testSquareFlip() {
        assertEquals(Square.A8, Square.A1.flipRank());
        assertEquals(Square.E7, Square.E2.flipRank());
        assertEquals(Square.H8, Square.A1.mirror());
        assertEquals(Square.D7, Square.E2.mirror());
        for (final Square square : Square.values()) {
            assertEquals(square, square.flipRank().flipRank());
            assertEquals(square, square.mirror().mirror());
            assertEquals(square.x, square.flipRank().x);
        }
    }

    @Test
    void testPieceFlipSide() {
        assertEquals(Piece.BLACK_KNIGHT, Piece.WHITE_KNIGHT.flipSide());
        assertEquals(Piece.WHITE_KING, Piece.BLACK_KING.flipSide());
        for (final Piece piece : Piece.values()) {
            assertEquals(piece.pieceType, piece.flipSide().pieceType);
            assertEquals(piece.side.flip(), piece.flipSide().side);
        }
    }

    @Test
    void testCastleMoveTypeFlipSide() {
        assertEquals(CastleMoveType.BLACK_KING_SIDE, CastleMoveType.WHITE_KING_SIDE.flipSide());
        assertEquals(CastleMoveType.BLACK_QUEEN_SIDE, CastleMoveType.WHITE_QUEEN_SIDE.flipSide());
        assertEquals(CastleMoveType.WHITE_KING_SIDE, CastleMoveType.BLACK_KING_SIDE.flipSide());
        assertEquals(CastleMoveType.WHITE_QUEEN_SIDE, CastleMoveType.BLACK_QUEEN_SIDE.flipSide());
    }
}
