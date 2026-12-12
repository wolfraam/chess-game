package io.github.wolfraam.chessgame.opening;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.wolfraam.chessgame.ChessGame;
import io.github.wolfraam.chessgame.notation.NotationType;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ChessOpeningBookTest {

    @Test
    void testIoException() {
        Assertions.assertThrows(UncheckedIOException.class, () -> ChessOpeningBook.readLines(file -> new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException();
            }
        }));
    }

    @Test
    void testReadLines() {
        final List<String> lines = ChessOpeningBook.readLines(file -> new ByteArrayInputStream(
                ("eco\tname\tpgn\n" + file + "\tx\t1. e4\n").getBytes(StandardCharsets.UTF_8)));
        assertEquals(List.of("a\tx\t1. e4", "b\tx\t1. e4", "c\tx\t1. e4", "d\tx\t1. e4", "e\tx\t1. e4"), lines);
    }

    @Test
    void testFirstLineNamesThePosition() {
        final ChessOpeningBook chessOpeningBook = new ChessOpeningBook(List.of(
                "A40\tFirst\t1. d4 e6 2. c4",
                "A13\tSecond\t1. c4 e6 2. d4"));
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "c4 e6 d4");
        assertEquals("First (A40)", chessOpeningBook.getChessOpening(chessGame).getFullName());
        assertTrue(chessOpeningBook.isInBook(new ChessGame().getFenSmall()));
        assertTrue(chessOpeningBook.isInBook(chessGame.getSubset(1).getFenSmall()));
        assertFalse(chessOpeningBook.isInBook(chessGame.withMove(chessGame.getMove(NotationType.SAN, "e5")).getFenSmall()));
        assertNull(chessOpeningBook.getChessOpening(chessGame.getSubset(1)));
    }

    @Test
    void testInstance() {
        final ChessOpeningBook chessOpeningBook = ChessOpeningBook.getInstance();
        assertSame(chessOpeningBook, ChessOpeningBook.getInstance());
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4");
        final ChessOpening chessOpening = chessOpeningBook.getChessOpening(chessGame.getFenSmall());
        assertEquals("King's Pawn Game (B00)", chessOpening.getFullName());
        assertFalse(chessOpening.isEndOfVariation());
        assertNull(chessOpeningBook.getChessOpening("nonsense"));
        assertNull(chessOpeningBook.getLastChessOpening(List.of("nonsense")));
    }
}
