package io.github.wolfraam.chessgame.pgn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.wolfraam.chessgame.ChessGame;
import io.github.wolfraam.chessgame.notation.NotationType;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for the PGN import and export.
 */
class PGNRegressionTest {

    private final List<ChessGame> games = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    private void importPgn(final byte[] pgn) {
        final PGNImporter pgnImporter = new PGNImporter();
        pgnImporter.setOnGame(games::add);
        pgnImporter.setOnError((message, exception) -> errors.add(message));
        pgnImporter.run(new ByteArrayInputStream(pgn));
    }

    private void importPgn(final String pgn) {
        importPgn(pgn.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void testNagsAndAnnotationSymbols() {
        importPgn("""
                [Event "?"]

                1. e4! $1 e5?! 2. Nf3!! Nc6?? 3. Bb5 !? a6 $6 4. Ba4 $14 1-0
                """);
        assertEquals(List.of(), errors);
        assertEquals(1, games.size());
        assertEquals("e4 e5 Nf3 Nc6 Bb5 a6 Ba4", String.join(" ", games.getFirst().getNotationList(NotationType.SAN)));
    }

    @Test
    void testCommentWithParentheses() {
        importPgn("""
                [Event "?"]

                1. e4 {a smiley :) here} e5 {1) first 2) second} 2. Nf3 (2. Nc3 {see (this}) Nc6 *
                """);
        assertEquals(List.of(), errors);
        assertEquals(1, games.size());
        final ChessGame chessGame = games.getFirst();
        assertEquals("e4 e5 Nf3 Nc6", String.join(" ", chessGame.getNotationList(NotationType.SAN)));
        assertEquals("a smiley :) here", chessGame.getPGNData().getPGNCommentsAfter(0).getFirst().getText());
        assertEquals("1) first 2) second", chessGame.getPGNData().getPGNCommentsAfter(1).getFirst().getText());
        final PGNComment variation = chessGame.getPGNData().getPGNCommentsAfter(2).getFirst();
        assertTrue(variation instanceof PGNVariation);
        assertEquals("2. Nc3 {see (this}", variation.getText());
    }

    @Test
    void testInvalidFenTagIsAnError() {
        importPgn("""
                [Event "bad"]
                [SetUp "1"]
                [FEN "not a fen"]

                1. e4 *

                [Event "good"]

                1. d4 *
                """);
        assertEquals(1, errors.size());
        assertEquals(1, games.size());
        assertEquals("good", games.getFirst().getPGNData().getPGNTagValue(PGNTag.EVENT));
    }

    @Test
    void testByteOrderMark() {
        final byte[] pgn = "﻿[Event \"bom\"]\n\n1. e4 *\n".getBytes(StandardCharsets.UTF_8);
        importPgn(pgn);
        assertEquals(List.of(), errors);
        assertEquals(1, games.size());
        assertEquals("bom", games.getFirst().getPGNData().getPGNTagValue(PGNTag.EVENT));
    }

    @Test
    void testGameWithoutTerminationAtEndOfFile() {
        importPgn("""
                [Event "?"]

                1. e4 e5
                """);
        assertEquals(0, games.size());
        assertEquals(1, errors.size());
    }

    @Test
    void testTagValueWithBackslashAndQuoteRoundTrip() {
        final String value = "a \\\" b \\\\ c \"d\"";
        final ChessGame chessGame = new ChessGame();
        chessGame.getPGNData().setPGNTag(PGNTag.EVENT, value);
        final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        new PGNExporter(outputStream).write(chessGame);
        importPgn(outputStream.toByteArray());
        assertEquals(List.of(), errors);
        assertEquals(value, games.getFirst().getPGNData().getPGNTagValue(PGNTag.EVENT));
    }

    @Test
    void testFormattingDoesNotDependOnTheLocale() {
        final Locale locale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"));
            assertEquals("1:02:03.5", PGNComment.formatDuration(Duration.ofMillis(3_723_500)));
            assertEquals("2024.08.03", new PGNDate(2024, 8, 3).toString());
        } finally {
            Locale.setDefault(locale);
        }
    }
}
