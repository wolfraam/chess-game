package io.github.wolfraam.chessgame.pgn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.wolfraam.chessgame.ChessGame;
import io.github.wolfraam.chessgame.notation.NotationType;
import io.github.wolfraam.chessgame.result.ChessGameResultType;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class PGNValuesTest {

    // Result

    @Test
    void testResultType() {
        assertEquals(ChessGameResultType.WHITE_WINS, ChessGameResultType.fromPgn("1-0"));
        assertEquals(ChessGameResultType.BLACK_WINS, ChessGameResultType.fromPgn("0-1"));
        assertEquals(ChessGameResultType.DRAW, ChessGameResultType.fromPgn("1/2 - 1/2"));
        assertNull(ChessGameResultType.fromPgn("*"));
        assertNull(ChessGameResultType.fromPgn(null));
        assertNull(ChessGameResultType.fromPgn("2-0"));
        assertEquals("1-0", ChessGameResultType.WHITE_WINS.toPgn());
        assertEquals("0-1", ChessGameResultType.toPgn(ChessGameResultType.BLACK_WINS));
        assertEquals("1/2-1/2", ChessGameResultType.DRAW.toPgn());
        assertEquals("*", ChessGameResultType.toPgn(null));
    }

    @Test
    void testPGNDataResult() {
        final PGNData pgnData = new PGNData();
        assertNull(pgnData.getResult());
        pgnData.setResult(ChessGameResultType.BLACK_WINS);
        assertEquals("0-1", pgnData.getPGNTagValue(PGNTag.RESULT));
        assertEquals(ChessGameResultType.BLACK_WINS, pgnData.getResult());
        pgnData.setResult(null);
        assertEquals("*", pgnData.getPGNTagValue(PGNTag.RESULT));
        assertNull(pgnData.getResult());
    }

    // Dates

    @Test
    void testPGNDate() {
        final PGNDate date = PGNDate.parse("1972.??.??");
        assertEquals(new PGNDate(1972, null, null), date);
        assertEquals("1972.??.??", date.toString());
        assertFalse(date.isComplete());
        assertNull(date.toLocalDate());
        assertEquals(LocalDate.of(1972, 1, 1), date.toLocalDateOrFirstDay());

        final PGNDate full = PGNDate.parse(" 2024.08.23 ");
        assertTrue(full.isComplete());
        assertEquals(LocalDate.of(2024, 8, 23), full.toLocalDate());
        assertEquals(LocalDate.of(2024, 8, 23), full.toLocalDateOrFirstDay());
        assertEquals(full, PGNDate.of(LocalDate.of(2024, 8, 23)));
        assertEquals("2024.08.23", full.toString());

        assertEquals(LocalDate.of(2024, 8, 1), PGNDate.parse("2024.08.??").toLocalDateOrFirstDay());
        assertFalse(PGNDate.parse("2024.08.??").isComplete());
        assertFalse(PGNDate.parse("????.08.01").isComplete());
        assertEquals("????.??.??", PGNDate.UNKNOWN.toString());
        assertEquals(PGNDate.UNKNOWN, PGNDate.parse("????.??.??"));
        assertNull(PGNDate.UNKNOWN.toLocalDateOrFirstDay());
        assertEquals("0800.01.02", new PGNDate(800, 1, 2).toString());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "2024", "2024.08", "2024.08.23.1", "2024.13.01", "2024.00.01", "2024.02.30",
            "2024.02.32", "2024.02.00", "abcd.01.01", "2024.-1.01", "2024..01"})
    void testPGNDateInvalid(final String text) {
        assertNull(PGNDate.parse(text));
    }

    @Test
    void testPGNDataDates() {
        final PGNData pgnData = new PGNData();
        assertNull(pgnData.getDate());
        assertNull(pgnData.getUTCDate());
        assertNull(pgnData.getUTCTime());
        pgnData.setDate(new PGNDate(2023, null, null));
        pgnData.setUTCDate(new PGNDate(2023, 5, 6));
        pgnData.setUTCTime(LocalTime.of(9, 5, 3));
        assertEquals("2023.??.??", pgnData.getPGNTagValue(PGNTag.DATE));
        assertEquals("2023.05.06", pgnData.getPGNTagValue(PGNTag.UTC_DATE));
        assertEquals("09:05:03", pgnData.getPGNTagValue(PGNTag.UTC_TIME));
        assertEquals(new PGNDate(2023, null, null), pgnData.getDate());
        assertEquals(new PGNDate(2023, 5, 6), pgnData.getUTCDate());
        assertEquals(LocalTime.of(9, 5, 3), pgnData.getUTCTime());

        pgnData.setPGNTag(PGNTag.UTC_TIME, "9:5");
        assertNull(pgnData.getUTCTime());
        pgnData.setPGNTag(PGNTag.UTC_TIME, "25:00:00");
        assertNull(pgnData.getUTCTime());
        pgnData.setPGNTag(PGNTag.UTC_TIME, "a:00:00");
        assertNull(pgnData.getUTCTime());

        pgnData.setDate(null);
        pgnData.setUTCDate(null);
        pgnData.setUTCTime(null);
        assertTrue(pgnData.getAvailablePGNTags().isEmpty());
    }

    // Time control

    @Test
    void testTimeControl() {
        final TimeControl timeControl = TimeControl.parse("180+2");
        assertEquals(Duration.ofMinutes(3), timeControl.initialTime());
        assertEquals(Duration.ofSeconds(2), timeControl.increment());
        assertEquals("180+2", timeControl.toString());
        assertEquals(TimeControl.ofSeconds(300, 0), TimeControl.parse(" 300 "));
        assertEquals("300", TimeControl.ofSeconds(300, 0).toString());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "?", "-", "40/7200:3600", "*60", "180+", "+2", "1e3", "12345678901"})
    void testTimeControlUnsupported(final String text) {
        assertNull(TimeControl.parse(text));
    }

    @Test
    void testTimeControlInvalid() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new TimeControl(null, Duration.ZERO));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new TimeControl(Duration.ofSeconds(-1), Duration.ZERO));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new TimeControl(Duration.ZERO, null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new TimeControl(Duration.ZERO, Duration.ofSeconds(-1)));
    }

    @Test
    void testPGNDataTimeControl() {
        final PGNData pgnData = new PGNData();
        assertNull(pgnData.getTimeControl());
        pgnData.setTimeControl(TimeControl.ofSeconds(600, 5));
        assertEquals("600+5", pgnData.getPGNTagValue(PGNTag.TIME_CONTROL));
        assertEquals(TimeControl.ofSeconds(600, 5), pgnData.getTimeControl());
        pgnData.setTimeControl(null);
        assertNull(pgnData.getPGNTagValue(PGNTag.TIME_CONTROL));
    }

    // Comment commands

    @Test
    void testCommentCommands() {
        final PGNComment pgnComment = new PGNComment("Good move [%eval 0.17] [%clk 0:02:59.9 ] and more [%clk 1:00:00]");
        assertEquals("0.17", pgnComment.getCommand("eval"));
        assertEquals("0:02:59.9", pgnComment.getCommand("clk"));
        assertNull(pgnComment.getCommand("emt"));
        assertEquals(Map.of("eval", "0.17", "clk", "0:02:59.9"), pgnComment.getCommands());
        assertEquals("Good move and more", pgnComment.getTextWithoutCommands());

        assertEquals("Good move [%eval 0.17] [%clk 0:01:00] and more [%clk 1:00:00]",
                pgnComment.withCommand("clk", "0:01:00").getText());
        assertEquals("Good move [%eval 0.17] and more [%clk 1:00:00]", pgnComment.withCommand("clk", null).getText());
        assertEquals("[%emt 0:00:03] Good move [%eval 0.17] [%clk 0:02:59.9 ] and more [%clk 1:00:00]",
                pgnComment.withCommand("emt", "0:00:03").getText());
        assertSame(pgnComment, pgnComment.withCommand("emt", null));
        assertEquals("[%clk 0:00:01]", new PGNComment(" ").withCommand("clk", "0:00:01").getText());
    }

    @Test
    void testDurations() {
        assertEquals("0:03:00", PGNComment.formatDuration(Duration.ofMinutes(3)));
        assertEquals("1:05:09", PGNComment.formatDuration(Duration.ofSeconds(3909)));
        assertEquals("0:00:09.5", PGNComment.formatDuration(Duration.ofMillis(9500)));
        assertEquals("0:00:09.25", PGNComment.formatDuration(Duration.ofMillis(9250)));
        assertEquals("0:00:09.001", PGNComment.formatDuration(Duration.ofMillis(9001)));

        assertEquals(Duration.ofMinutes(3), PGNComment.parseDuration("0:03:00"));
        assertEquals(Duration.ofMillis(179_900), PGNComment.parseDuration("0:02:59.9"));
        assertEquals(Duration.ofSeconds(3909), PGNComment.parseDuration(" 1:05:09 "));
        assertEquals(Duration.ofSeconds(65), PGNComment.parseDuration("1:05"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "5", "1:2:3:4", "a:00:00", "0:a:00", "0:00:", "0:00:a", "0:00:-1", ":00:00", "0:00:1.2.3", "12345678901:00:00"})
    void testDurationInvalid(final String text) {
        assertNull(PGNComment.parseDuration(text));
    }

    @Test
    void testPGNDataClock() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4 e5 Nf3");
        final PGNData pgnData = chessGame.getPGNData();
        assertNull(pgnData.getClock(0));

        // a variation is skipped, the comment gets the command
        pgnData.addPGNCommentAfter(0, new PGNVariation("1... c5"));
        pgnData.addPGNCommentAfter(0, new PGNComment("best by test"));
        pgnData.setClock(0, Duration.ofSeconds(178));
        assertEquals(Duration.ofSeconds(178), pgnData.getClock(0));
        assertEquals("[%clk 0:02:58] best by test", pgnData.getPGNCommentsAfter(0).get(1).getText());
        assertEquals(2, pgnData.getPGNCommentsAfter(0).size());

        // a new comment when there is none
        pgnData.setClock(1, Duration.ofSeconds(170));
        assertEquals("[%clk 0:02:50]", pgnData.getPGNCommentsAfter(1).getFirst().getText());

        // only variations: a new comment, before them
        pgnData.addPGNCommentAfter(2, new PGNVariation("2... d6"));
        pgnData.setCommand(2, "eval", "0.3");
        assertEquals("0.3", pgnData.getCommand(2, "eval"));
        assertEquals("[%eval 0.3]", pgnData.getPGNCommentsAfter(2).getFirst().getText());
        assertNull(pgnData.getCommand(2, "clk"));

        // removing: a comment with nothing left goes
        pgnData.setClock(1, null);
        assertTrue(pgnData.getPGNCommentsAfter(1).isEmpty());
        pgnData.setClock(0, null);
        assertEquals("best by test", pgnData.getPGNCommentsAfter(0).get(1).getText());
        // removing where there is nothing
        pgnData.setClock(5, null);
        assertTrue(pgnData.getPGNCommentsAfter(5).isEmpty());
    }
}
