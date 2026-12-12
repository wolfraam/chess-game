package io.github.wolfraam.chessgame.move;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.wolfraam.chessgame.board.PieceType;
import io.github.wolfraam.chessgame.board.Square;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MoveTest {

    @Test
    void testEquals() {
        assertEquals(new Move(Square.A1, Square.A2, PieceType.KNIGHT), new Move(Square.A1, Square.A2, PieceType.KNIGHT));
        assertEquals(new Move(Square.A1, Square.A2), new Move(Square.A1, Square.A2));

        final Move m = new Move(Square.A1, Square.A2);
        assertTrue(m.equals(m));
    }

    @Test
    void testNotEquals() {
        assertFalse(new Move(Square.A1, Square.A2).equals(null));
        assertFalse(new Move(Square.A1, Square.A2).equals("A"));
        assertNotEquals(new Move(Square.A1, Square.A2, PieceType.KNIGHT), new Move(Square.A1, Square.A2, PieceType.BISHOP));
        assertNotEquals(new Move(Square.A1, Square.A2, PieceType.KNIGHT), new Move(Square.A1, Square.A2));
        assertNotEquals(new Move(Square.A1, Square.A2), new Move(Square.A1, Square.A2, PieceType.BISHOP));
        assertNotEquals(new Move(Square.A1, Square.A2), new Move(Square.A1, Square.A3));
    }

    @Test
    void testFromUci() {
        assertEquals(new Move(Square.E2, Square.E4), Move.fromUci("e2e4"));
        assertEquals(new Move(Square.E7, Square.E8, PieceType.QUEEN), Move.fromUci("e7e8q"));
        assertEquals(new Move(Square.E7, Square.E8, PieceType.KNIGHT), Move.fromUci("e7e8N"));
        assertEquals(new Move(Square.B2, Square.A1, PieceType.ROOK), Move.fromUci("b2a1r"));
        assertEquals(new Move(Square.B2, Square.A1, PieceType.BISHOP), Move.fromUci("b2a1b"));
        // castling as the king taking its own rook can only be recognised with a position
        assertEquals(new Move(Square.E1, Square.H1), Move.fromUci("e1h1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "e2", "e2e", "e2e4qq", "i2e4", "e2e9", "e7e8k", "e7e8x", "e2e2"})
    void testFromUciIllegal(final String uci) {
        Assertions.assertThrows(IllegalMoveException.class, () -> Move.fromUci(uci));
    }

    @Test
    void testFromUciNull() {
        Assertions.assertThrows(IllegalMoveException.class, () -> Move.fromUci(null));
    }

    @Test
    void testToUci() {
        assertEquals("e2e4", new Move(Square.E2, Square.E4).toUci());
        for (final String uci : new String[]{"e7e8q", "e7e8r", "e7e8b", "e7e8n"}) {
            assertEquals(uci, Move.fromUci(uci).toUci());
        }
    }

    @Test
    void testFlipRank() {
        assertEquals(new Move(Square.E7, Square.E5), new Move(Square.E2, Square.E4).flipRank());
        assertEquals(new Move(Square.A2, Square.A1, PieceType.KNIGHT), new Move(Square.A7, Square.A8, PieceType.KNIGHT).flipRank());
    }

    @Test
    void testToString() {
        assertEquals("e2-e4", new Move(Square.E2, Square.E4).toString());
        assertEquals("e7-e8 QUEEN", new Move(Square.E7, Square.E8, PieceType.QUEEN).toString());
    }
}
