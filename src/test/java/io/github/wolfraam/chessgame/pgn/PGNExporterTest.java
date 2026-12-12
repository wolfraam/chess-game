package io.github.wolfraam.chessgame.pgn;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.wolfraam.chessgame.ChessGame;
import io.github.wolfraam.chessgame.notation.NotationType;
import io.github.wolfraam.chessgame.result.ChessGameResultType;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PGNExporterTest {

    private static final String TAGS = """
            [Event "World \\" Championship 28th"]
            [Site "Reykjavik \\\\ Reykjavik"]
            [Date "1972.??.??"]
            [Round "18"]
            [White "Fischer, Robert James"]
            [Black "Spassky, Boris V"]
            [Result "1/2-1/2"]
            [BlackElo "2660"]
            [WhiteElo "2785"]
            [ECO "B69"]
            """;
    private static final String PGN_IMPORT = TAGS + """

            1. e4 1... c5 2. Nf3 2... d6 3. Nc3 3... Nc6 4. d4 4... cxd4 5. Nxd4 5... Nf6
            6. Bg5 6... e6 7. Qd2 7... a6 8. O-O-O 8... Bd7 9. f4 9... Be7 10. Nf3 10...
            b5 11. Bxf6 11... gxf6 12. Bd3 12... Qa5 13. Kb1 13... b4 14. Ne2 14... Qc5
            15. f5 15... a5 16. Nf4 16... a4 17. Rc1 17... Rb8 18. c3 18... b3 19. a3
            19... Ne5 20. Rhf1 20... Nc4 21. Bxc4 21... Qxc4 22. Rce1 22... Kd8 23. Ka1
            23... Rb5 24. Nd4 24... Ra5 25. Nd3 25... Kc7 26. Nb4 26... h5 27. g3 27...
            Re5 28. Nd3 28... Rb8 29. Qe2 29... Ra5 30. fxe6 30... fxe6 31. Rf2 31... e5
            32. Nf5 32... Bxf5 33. Rxf5 33... d5 34. exd5 34... Qxd5 35. Nb4 35... Qd7 36.
            Rxh5 36... Bxb4 37. cxb4 37... Rd5 38. Rc1+ 38... Kb7 39. Qe4 39... Rc8 40.
            Rb1 40... Kb6 41. Rh7 41... Rd4 42. Qg6 42... Qc6 43. Rf7 43... Rd6 44. Qh6
            44... Qf3 45. Qh7 45... Qc6 46. Qh6 46... Qf3 47. Qh7 47... Qc6 1/2-1/2
            """;
    private static final String PGN = TAGS + """

            1. e4 c5 2. Nf3 d6 3. Nc3 Nc6 4. d4 cxd4 5. Nxd4 Nf6 6. Bg5 e6 7. Qd2 a6 8.
            O-O-O Bd7 9. f4 Be7 10. Nf3 b5 11. Bxf6 gxf6 12. Bd3 Qa5 13. Kb1 b4 14. Ne2
            Qc5 15. f5 a5 16. Nf4 a4 17. Rc1 Rb8 18. c3 b3 19. a3 Ne5 20. Rhf1 Nc4 21.
            Bxc4 Qxc4 22. Rce1 Kd8 23. Ka1 Rb5 24. Nd4 Ra5 25. Nd3 Kc7 26. Nb4 h5 27. g3
            Re5 28. Nd3 Rb8 29. Qe2 Ra5 30. fxe6 fxe6 31. Rf2 e5 32. Nf5 Bxf5 33. Rxf5 d5
            34. exd5 Qxd5 35. Nb4 Qd7 36. Rxh5 Bxb4 37. cxb4 Rd5 38. Rc1+ Kb7 39. Qe4 Rc8
            40. Rb1 Kb6 41. Rh7 Rd4 42. Qg6 Qc6 43. Rf7 Rd6 44. Qh6 Qf3 45. Qh7 Qc6 46.
            Qh6 Qf3 47. Qh7 Qc6 1/2-1/2
            """;
    private static final String PGN_2_GAMES = PGN + "\n" + PGN;
    private static final String PGN_COMMENTS = """
            [Event "Live Chess"]
            [Site "Chess.com"]
            [Date "2024.08.23"]
            [Round "?"]
            [White "a"]
            [Black "b"]
            [Result "1-0"]
            [ECO "D20"]

            1. {comment0} (variation0) d4 {comment1} (variation1) 1... {comment2} d5
            {comment3} 2. {variation2} c4 {variation3} 2... {comment4} dxc4 3. e4
            {comment4} 1-0
            """;

    static List<ChessGame> getGames(final String pgn) {
        final List<ChessGame> chessGames = new ArrayList<>();
        try (final InputStream inputStream = new ByteArrayInputStream(pgn.getBytes(StandardCharsets.UTF_8))) {
            final PGNImporter pgnImporter = new PGNImporter();
            pgnImporter.setOnGame(chessGames::add);
            pgnImporter.setOnError((string, e) -> {
                throw new IllegalStateException(string, e);
            });
            pgnImporter.setOnWarning(System.out::println);
            pgnImporter.run(inputStream);
            return chessGames;
        } catch (final IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static String export(final ChessGame... chessGames) {
        final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        final PGNExporter pgnExporter = new PGNExporter(byteArrayOutputStream);
        for (final ChessGame chessGame : chessGames) {
            pgnExporter.write(chessGame);
        }
        return byteArrayOutputStream.toString(StandardCharsets.UTF_8);
    }

    @Test
    void test2Games() {
        assertEquals(PGN_2_GAMES, export(getGames(PGN_IMPORT + "\n" + PGN_IMPORT).toArray(new ChessGame[0])));
    }

    @Test
    void testBlackMoveNumberOnlyWhereNeeded() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "d4 e6 c4");
        assertEquals("""
                [Event "?"]
                [Site "?"]
                [Date "????.??.??"]
                [Round "?"]
                [White "?"]
                [Black "?"]
                [Result "*"]

                1. d4 e6 2. c4 *
                """, export(chessGame));
    }

    @Test
    void testBlackMoveNumberAfterComment() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "d4 e6 c4 b6");
        chessGame.getPGNData().addPGNCommentAfter(0, new PGNComment("good"));
        chessGame.getPGNData().addPGNCommentBefore(3, new PGNComment("before"));
        chessGame.getPGNData().setPGNTag(PGNTag.RESULT, "*");
        final String pgn = export(chessGame);
        assertEquals("1. d4 {good} 1... e6 2. c4 2... {before} b6 *", pgn.lines().toList().getLast());
        // and it reads back the same
        assertEquals(pgn, export(getGames(pgn).getFirst()));
    }

    @Test
    void testComments() {
        assertEquals(PGN_COMMENTS, export(getGames(PGN_COMMENTS).getFirst()));
    }

    @Test
    void testFromPosition() {
        final String fen = "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 23";
        final ChessGame chessGame = new ChessGame(fen);
        chessGame.playMoves(NotationType.SAN, "Nc6 Nf3 Nf6");
        chessGame.getPGNData().setPGNTag(PGNTag.RESULT, "1-0");
        chessGame.getPGNData().setPGNTag(PGNTag.ECO, "C44");
        final String pgn = export(chessGame);
        assertEquals("""
                [Event "?"]
                [Site "?"]
                [Date "????.??.??"]
                [Round "?"]
                [White "?"]
                [Black "?"]
                [Result "1-0"]
                [SetUp "1"]
                [FEN "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 23"]
                [ECO "C44"]

                23... Nc6 24. Nf3 Nf6 1-0
                """, pgn);

        final ChessGame imported = getGames(pgn).getFirst();
        assertEquals(fen, imported.getInitialFen());
        assertEquals(chessGame.getMoves(), imported.getMoves());
        assertEquals(pgn, export(imported));
    }

    @Test
    void testStoredFenTagIsReplaced() {
        final ChessGame chessGame = new ChessGame();
        chessGame.getPGNData().setPGNTag(PGNTag.FEN, "8/8/8/8/8/8/8/8 w - - 0 1");
        chessGame.getPGNData().setPGNTag(PGNTag.SET_UP, "1");
        chessGame.playMoves(NotationType.SAN, "e4");
        assertEquals("1. e4 *", export(chessGame).lines().filter(line -> !line.startsWith("[")).toList().getLast());
        assertEquals(9, export(chessGame).lines().count());
    }

    @Test
    void testNullTagValue() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4 c5 Nf3");
        chessGame.getPGNData().setPGNTag(PGNTag.EVENT, "Test Event");
        chessGame.getPGNData().setPGNTag(PGNTag.ECO, "B27");
        chessGame.getPGNData().setPGNTag(PGNTag.ECO, null);
        chessGame.getPGNData().setPGNTag(PGNTag.WHITE_ELO, null);
        assertEquals("""
                [Event "Test Event"]
                [Site "?"]
                [Date "????.??.??"]
                [Round "?"]
                [White "?"]
                [Black "?"]
                [Result "*"]

                1. e4 c5 2. Nf3 *
                """, export(chessGame));
    }

    @Test
    void testUnknownResult() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4 c5 Nf3");
        chessGame.getPGNData().setPGNTag(PGNTag.EVENT, "Test Event");
        final String pgn = export(chessGame);
        assertEquals("1. e4 c5 2. Nf3 *", pgn.lines().toList().getLast());
        assertEquals(null, getGames(pgn).getFirst().getPGNData().getResult());
    }

    @Test
    void testClockRoundTrip() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4 e5");
        chessGame.getPGNData().setResult(ChessGameResultType.DRAW);
        chessGame.getPGNData().setClock(0, Duration.ofSeconds(179));
        chessGame.getPGNData().setClock(1, Duration.ofMillis(178_500));
        final String pgn = export(chessGame);
        assertEquals("1. e4 {[%clk 0:02:59]} 1... e5 {[%clk 0:02:58.5]} 1/2-1/2", pgn.lines().toList().getLast());
        final ChessGame imported = getGames(pgn).getFirst();
        assertEquals(Duration.ofSeconds(179), imported.getPGNData().getClock(0));
        assertEquals(Duration.ofMillis(178_500), imported.getPGNData().getClock(1));
        assertEquals(ChessGameResultType.DRAW, imported.getPGNData().getResult());
    }

    @Test
    void testColorFlippedRoundTrip() {
        final ChessGame chessGame = getGames(PGN_IMPORT).getFirst();
        final ChessGame flipped = chessGame.getColorFlipped();
        final String pgn = export(flipped);
        final ChessGame imported = getGames(pgn).getFirst();
        assertEquals(flipped.getMoves(), imported.getMoves());
        assertEquals(chessGame.getMoves(), imported.getColorFlipped().getMoves());
    }
}
