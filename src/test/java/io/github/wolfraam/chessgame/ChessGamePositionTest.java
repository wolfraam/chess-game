package io.github.wolfraam.chessgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.wolfraam.chessgame.board.Piece;
import io.github.wolfraam.chessgame.board.Side;
import io.github.wolfraam.chessgame.board.Square;
import io.github.wolfraam.chessgame.move.Move;
import io.github.wolfraam.chessgame.move.castle.CastleMoveType;
import io.github.wolfraam.chessgame.notation.NotationType;
import io.github.wolfraam.chessgame.pgn.PGNComment;
import io.github.wolfraam.chessgame.pgn.PGNTag;
import io.github.wolfraam.chessgame.result.ChessGameResult;
import io.github.wolfraam.chessgame.result.ChessGameResultType;
import io.github.wolfraam.chessgame.result.DrawType;
import io.github.wolfraam.chessgame.result.WinType;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChessGamePositionTest {

    // Item 7: colour flip

    @Test
    void testColorFlipped() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4 c5 Nf3");
        chessGame.getPGNData().setPGNTag(PGNTag.WHITE, "a");
        chessGame.getPGNData().addPGNCommentAfter(1, new PGNComment("Sicilian"));

        final ChessGame flipped = chessGame.getColorFlipped();
        // flipping the ranks and the colours of the starting position gives the starting position, with black to move
        assertEquals("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR b KQkq - 0 1", flipped.getInitialFen());
        assertEquals(List.of(new Move(Square.E7, Square.E5), new Move(Square.C2, Square.C4), new Move(Square.G8, Square.F6)),
                flipped.getMoves());
        assertEquals("e5 c4 Nf6", String.join(" ", flipped.getNotationList(NotationType.SAN)));
        assertEquals(Side.WHITE, flipped.getSideToMove());
        assertEquals("a", flipped.getPGNData().getPGNTagValue(PGNTag.WHITE));
        assertEquals("Sicilian", flipped.getPGNData().getPGNCommentsAfter(1).getFirst().getText());
        assertNull(flipped.getPGNData().getPGNTagValue(PGNTag.FEN));

        final ChessGame back = flipped.getColorFlipped();
        assertEquals(chessGame.getInitialFen(), back.getInitialFen());
        assertEquals(chessGame.getFen(), back.getFen());
        assertEquals(chessGame.getMoves(), back.getMoves());
    }

    @Test
    void testColorFlippedKeepsCastlingAndEnPassant() {
        final ChessGame chessGame = new ChessGame("r3k2r/8/8/8/3pP3/8/8/R3K2R b Kq e3 0 30");
        chessGame.getPGNData().setPGNTag(PGNTag.FEN, chessGame.getInitialFen());
        chessGame.playMoves(NotationType.SAN, "dxe3 O-O");
        final ChessGame flipped = chessGame.getColorFlipped();
        assertEquals("r3k2r/8/8/3Pp3/8/8/8/R3K2R w Qk e6 0 30", flipped.getInitialFen());
        assertEquals(flipped.getInitialFen(), flipped.getPGNData().getPGNTagValue(PGNTag.FEN));
        assertEquals("dxe6 O-O", String.join(" ", flipped.getNotationList(NotationType.SAN)));
        assertEquals(EnumSet.of(CastleMoveType.BLACK_KING_SIDE, CastleMoveType.WHITE_QUEEN_SIDE),
                chessGame.getColorFlipped().getSubset(0).getCastlingRights());
    }

    // Item 8: pieces

    @Test
    void testFromPieces() {
        final ChessGame chessGame = ChessGame.fromPieces(Map.of(
                Square.E1, Piece.WHITE_KING, Square.H1, Piece.WHITE_ROOK, Square.A1, Piece.WHITE_ROOK,
                Square.E8, Piece.BLACK_KING, Square.A8, Piece.BLACK_ROOK, Square.H7, Piece.BLACK_ROOK), Side.BLACK);
        assertEquals("r3k3/7r/8/8/8/8/8/R3K2R b KQq - 0 1", chessGame.getFen());
        assertEquals(chessGame.getFen(), chessGame.getInitialFen());
    }

    @Test
    void testGetPieces() {
        final ChessGame chessGame = new ChessGame();
        final Map<Square, Piece> pieces = chessGame.getPieces();
        assertEquals(32, pieces.size());
        assertEquals(Piece.WHITE_QUEEN, pieces.get(Square.D1));
        assertEquals(chessGame.getFen(), ChessGame.fromPieces(pieces, Side.WHITE).getFen());

        final Map<Square, Piece> blackPieces = chessGame.getPieces(Side.BLACK);
        assertEquals(16, blackPieces.size());
        assertTrue(blackPieces.values().stream().allMatch(piece -> piece.side == Side.BLACK));
        // a copy
        pieces.clear();
        assertEquals(32, chessGame.getPieces().size());
    }

    // Item 9: fen and position checks

    @Test
    void testShortFen() {
        assertEquals("4k3/8/8/8/8/8/8/4K3 w - - 0 1", new ChessGame("4k3/8/8/8/8/8/8/4K3 w - -").getFen());
        assertEquals("4k3/8/8/8/8/8/8/4K3 w - - 5 1", new ChessGame("4k3/8/8/8/8/8/8/4K3 w - - 5").getFen());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1;",
            "8/8/8/8/8/8/8/8 w - - 0 1;there are 0 black kings, there must be one",
            "4k3/8/8/8/8/8/8/4K3 w - - 0 1;",
            "4k3/8/8/8/8/8/8/3KK3 w - - 0 1;there are 2 white kings, there must be one",
            "8/8/8/8/8/8/8/4K3 w - - 0 1;there are 0 black kings, there must be one",
            "k7/8/8/8/8/8/8/R6K w - - 0 1;the black king is in check while it is white to move",
            "k7/8/8/8/8/8/8/R6K b - - 0 1;",
            "k7/8/8/8/8/8/8/r6K w - - 0 1;",
            "k7/8/8/8/8/8/8/r6K b - - 0 1;the white king is in check while it is black to move",
            "k6P/8/8/8/8/8/8/7K w - - 0 1;there is a white pawn on h8",
            "k7/8/8/8/8/8/8/p6K w - - 0 1;there is a black pawn on a1",
            "k7/8/pppppppp/p7/8/8/8/7K w - - 0 1;black has 9 pawns, there can be at most 8",
            "k7/8/8/8/8/8/PPPPPPPP/QQQQQQQK w - - 0 1;white has more pieces than promotions of its pawns can give",
            "k7/8/8/8/8/8/PPPPPPP1/QQ5K w - - 0 1;",
            "k7/8/8/8/8/8/PPPPPPP1/QQQ4K w - - 0 1;white has more pieces than promotions of its pawns can give",
            "k7/rrrbbbnn/8/8/8/8/8/7K w - - 0 1;",
            "kq6/rrrbbbnn/n7/8/8/8/8/7K w - - 0 1;",
    })
    void testIllegalPositionReason(final String fen, final String reason) {
        assertEquals(reason, new ChessGame(fen).getIllegalPositionReason());
    }

    @Test
    void testFenFields() {
        final ChessGame chessGame = new ChessGame();
        assertEquals(EnumSet.allOf(CastleMoveType.class), chessGame.getCastlingRights());
        assertNull(chessGame.getEnPassantSquare());
        assertEquals(0, chessGame.getHalfMoveClock());
        chessGame.playMoves(NotationType.SAN, "e4 Nf6 Ke2");
        assertEquals(EnumSet.of(CastleMoveType.BLACK_KING_SIDE, CastleMoveType.BLACK_QUEEN_SIDE), chessGame.getCastlingRights());
        assertEquals(2, chessGame.getHalfMoveClock());
        chessGame.playMoves(NotationType.SAN, "d5");
        assertEquals(Square.D6, chessGame.getEnPassantSquare());
        assertEquals(0, chessGame.getHalfMoveClock());
    }

    @Test
    void testNullMovePosition() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4");
        final ChessGame passed = chessGame.getNullMovePosition();
        assertEquals("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 1 2", passed.getFen());
        assertEquals("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 2 2", passed.getNullMovePosition().getFen());

        // the side to move is in check: passing would leave its king attacked
        final ChessGame check = new ChessGame();
        check.playMoves(NotationType.SAN, "e4 f6 Qh5+");
        assertNull(check.getNullMovePosition());
        // not a position to start with
        assertNull(new ChessGame("8/8/8/8/8/8/8/4K3 w - - 0 1").getNullMovePosition());
    }

    // Item 10: small position questions

    @Test
    void testCheckmateAndStalemate() {
        final ChessGame chessGame = new ChessGame();
        assertFalse(chessGame.isCheckmate());
        assertFalse(chessGame.isStalemate());
        chessGame.playMoves(NotationType.SAN, "f3 e5 g4 Qh4+");
        assertFalse(chessGame.getSubset(3).isCheckmate());
        final ChessGame check = new ChessGame();
        check.playMoves(NotationType.SAN, "e4 f6 Qh5+");
        assertFalse(check.isCheckmate());
        assertFalse(check.isStalemate());
        assertTrue(chessGame.isCheckmate());
        assertFalse(chessGame.isStalemate());

        final ChessGame stalemate = new ChessGame("k7/8/1Q6/8/8/8/8/7K b - - 0 1");
        assertTrue(stalemate.isStalemate());
        assertFalse(stalemate.isCheckmate());
    }

    @Test
    void testIsCapture() {
        final ChessGame chessGame = new ChessGame("4k3/8/8/3pP3/8/8/1p6/R3K3 w - d6 0 1");
        assertTrue(chessGame.isCapture(new Move(Square.E5, Square.D6)));
        assertFalse(chessGame.isCapture(new Move(Square.E5, Square.E6)));
        assertFalse(chessGame.isCapture(new Move(Square.A1, Square.A2)));
        assertFalse(chessGame.isCapture(new Move(Square.A1, Square.E1)));
        assertFalse(chessGame.isCapture(new Move(Square.A3, Square.A4)));
        final ChessGame capture = new ChessGame("4k3/8/8/8/8/8/1p6/R3K3 w - - 0 1");
        // the move is not checked for being legal
        assertTrue(capture.isCapture(new Move(Square.A1, Square.B2)));
        assertTrue(new ChessGame("4k3/8/8/8/8/8/8/Rp2K3 w - - 0 1").isCapture(new Move(Square.A1, Square.B1)));
    }

    @Test
    void testWithMove() {
        final ChessGame chessGame = new ChessGame();
        chessGame.getPGNData().setPGNTag(PGNTag.EVENT, "e");
        final ChessGame next = chessGame.withMove(new Move(Square.E2, Square.E4));
        assertEquals(ChessGame.STANDARD_INITIAL_FEN, chessGame.getFen());
        assertEquals(0, chessGame.getMoves().size());
        assertEquals("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1", next.getFen());
        assertEquals("e", next.getPGNData().getPGNTagValue(PGNTag.EVENT));
    }

    @Test
    void testInitialSideToMove() {
        assertEquals(Side.WHITE, new ChessGame().getInitialSideToMove());
        final ChessGame chessGame = new ChessGame("4k3/8/8/8/8/8/8/4K3 b - - 0 12");
        chessGame.playMoves(NotationType.SAN, "Kd8");
        assertEquals(Side.BLACK, chessGame.getInitialSideToMove());
        assertEquals(12, chessGame.getInitialFullMoveCount());
        assertEquals(13, chessGame.getFullMoveCount());
    }

    // Item 11: the positions of a game

    @Test
    void testFenLists() {
        final ChessGame chessGame = new ChessGame("4k3/8/8/8/8/8/4P3/4K3 w - - 0 1");
        chessGame.playMoves(NotationType.SAN, "e4 Kd7");
        assertEquals(3, chessGame.getFenSmallList().size());
        assertEquals(new ChessGame("4k3/8/8/8/8/8/4P3/4K3 w - - 0 1").getFenSmall(), chessGame.getFenSmallList().getFirst());
        assertEquals(chessGame.getFenSmall(), chessGame.getFenSmallList().getLast());
        assertEquals(List.of(
                "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1",
                "4k3/8/8/8/4P3/8/8/4K3 b - e3 0 1",
                "8/3k4/8/8/4P3/8/8/4K3 w - - 1 2"), chessGame.getFenList());
    }

    @Test
    void testGetSubsetKeepsTagsAndComments() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4 c5 Nf3 d6");
        chessGame.getPGNData().setPGNTag(PGNTag.EVENT, "e");
        chessGame.getPGNData().addPGNCommentBefore(0, new PGNComment("b0"));
        chessGame.getPGNData().addPGNCommentAfter(1, new PGNComment("a1"));
        chessGame.getPGNData().addPGNCommentAfter(2, new PGNComment("a2"));
        final ChessGame subset = chessGame.getSubset(2);
        assertEquals("e", subset.getPGNData().getPGNTagValue(PGNTag.EVENT));
        assertEquals("b0", subset.getPGNData().getPGNCommentsBefore(0).getFirst().getText());
        assertEquals("a1", subset.getPGNData().getPGNCommentsAfter(1).getFirst().getText());
        assertTrue(subset.getPGNData().getPGNCommentsAfter(2).isEmpty());
        // the comments are copied, not shared
        subset.getPGNData().addPGNCommentAfter(1, new PGNComment("extra"));
        assertEquals(1, chessGame.getPGNData().getPGNCommentsAfter(1).size());
    }

    @Test
    void testCloneCopiesComments() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "e4");
        chessGame.getPGNData().addPGNCommentAfter(0, new PGNComment("a"));
        final ChessGame clone = chessGame.clone();
        clone.getPGNData().addPGNCommentAfter(0, new PGNComment("b"));
        assertEquals(1, chessGame.getPGNData().getPGNCommentsAfter(0).size());
        assertEquals(2, clone.getPGNData().getPGNCommentsAfter(0).size());
    }

    // Item 12: mating material

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // fen; white can mate; black can mate
            "4k3/8/8/8/8/8/8/4K3 w - - 0 1;false;false",
            "4k3/8/8/8/8/8/8/3NK3 w - - 0 1;false;false",
            "4k3/8/8/8/8/8/8/3BK3 w - - 0 1;false;false",
            "4k3/4p3/8/8/8/8/8/3NK3 w - - 0 1;true;true",
            "4k3/8/8/8/8/8/8/2NNK3 w - - 0 1;true;false",
            "4k3/8/8/8/8/8/8/2NBK3 w - - 0 1;true;false",
            "4k3/8/8/8/8/8/8/2BBK3 w - - 0 1;true;false",
            "4k3/8/8/8/8/8/8/B1B1K3 w - - 0 1;false;false",
            "3bk3/8/8/8/8/8/8/2B1K3 w - - 0 1;false;false",
            "2b1k3/8/8/8/8/8/8/2B1K3 w - - 0 1;true;true",
            "3nk3/8/8/8/8/8/8/2B1K3 w - - 0 1;true;true",
            "3nk3/8/8/8/8/8/8/3NK3 w - - 0 1;true;true",
            "4k3/8/8/8/8/8/8/3RK3 w - - 0 1;true;false",
            "4k3/8/8/8/8/8/8/3QK3 w - - 0 1;true;false",
            "4k3/8/8/8/8/8/3P4/4K3 w - - 0 1;true;false",
            "3qk3/8/8/8/8/8/8/2B1K3 w - - 0 1;true;true",
    })
    void testCanMate(final String fen, final boolean whiteCanMate, final boolean blackCanMate) {
        final ChessGame chessGame = new ChessGame(fen);
        assertEquals(whiteCanMate, chessGame.canMate(Side.WHITE));
        assertEquals(blackCanMate, chessGame.canMate(Side.BLACK));
    }

    @Test
    void testResultOnTimeout() {
        // K+N vs K+P: the knight side wins on time, a mate exists
        final ChessGame chessGame = new ChessGame("4k3/4p3/8/8/8/8/8/3NK3 b - - 0 1");
        final ChessGameResult blackOutOfTime = chessGame.getResultOnTimeout(Side.BLACK);
        assertEquals(ChessGameResultType.WHITE_WINS, blackOutOfTime.chessGameResultType);
        assertEquals(WinType.TIMEOUT, blackOutOfTime.winType);
        assertNull(blackOutOfTime.drawType);

        final ChessGameResult whiteOutOfTime = chessGame.getResultOnTimeout(Side.WHITE);
        assertEquals(ChessGameResultType.BLACK_WINS, whiteOutOfTime.chessGameResultType);

        final ChessGame bareKing = new ChessGame("4k3/4p3/8/8/8/8/8/4K3 b - - 0 1");
        final ChessGameResult draw = bareKing.getResultOnTimeout(Side.BLACK);
        assertEquals(ChessGameResultType.DRAW, draw.chessGameResultType);
        assertEquals(DrawType.TIMEOUT_VS_INSUFFICIENT_MATERIAL, draw.drawType);
        assertNull(draw.winType);
    }

    @Test
    void testResultConstructors() {
        final ChessGameResult win = new ChessGameResult(ChessGameResultType.WHITE_WINS);
        assertNull(win.drawType);
        assertNull(win.winType);
        assertEquals(ChessGameResultType.WHITE_WINS, win.chessGameResultType);
    }

    @Test
    void testCheckmateWinType() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "f3 e5 g4 Qh4#");
        assertEquals(WinType.CHECKMATE, chessGame.getGameResult().winType);
        assertEquals(ChessGameResultType.BLACK_WINS, chessGame.getGameResult().chessGameResultType);
    }

    // Item 13: move numbers

    @Test
    void testMoveNumbers() {
        final ChessGame chessGame = new ChessGame();
        chessGame.playMoves(NotationType.SAN, "d4 e6 c4");
        assertEquals("1.", chessGame.getMoveNumberText(0, false));
        assertEquals("", chessGame.getMoveNumberText(1, false));
        assertEquals("1...", chessGame.getMoveNumberText(1, true));
        assertEquals("2.", chessGame.getMoveNumberText(2, true));
        assertEquals("1. d4 e6 2. c4", chessGame.getMoveText(NotationType.SAN, 0, 3));
        assertEquals("1... e6 2. c4", chessGame.getMoveText(NotationType.SAN, 1, 3));
        assertEquals("1... e7e6", chessGame.getMoveText(NotationType.UCI, 1, 2));
        assertEquals("", chessGame.getMoveText(NotationType.SAN, 2, 2));
        Assertions.assertThrows(IndexOutOfBoundsException.class, () -> chessGame.getMoveText(NotationType.SAN, 0, 4));
        Assertions.assertThrows(IndexOutOfBoundsException.class, () -> chessGame.getMoveText(NotationType.SAN, -1, 2));
        Assertions.assertThrows(IndexOutOfBoundsException.class, () -> chessGame.getMoveText(NotationType.SAN, 2, 1));
    }

    @Test
    void testMoveNumbersFromPosition() {
        final ChessGame chessGame = new ChessGame("rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 23");
        chessGame.playMoves(NotationType.SAN, "Nc6 Nf3 Nf6");
        assertEquals(Side.BLACK, chessGame.getSideToMove(0));
        assertEquals(Side.WHITE, chessGame.getSideToMove(1));
        assertEquals(23, chessGame.getFullMoveCount(0));
        assertEquals(24, chessGame.getFullMoveCount(1));
        assertEquals(24, chessGame.getFullMoveCount(2));
        assertEquals(25, chessGame.getFullMoveCount(3));
        assertEquals(chessGame.getFullMoveCount(), chessGame.getFullMoveCount(3));
        assertEquals("23... Nc6 24. Nf3 Nf6", chessGame.getMoveText(NotationType.SAN, 0, 3));
        assertEquals("24... Nf6", chessGame.getMoveText(NotationType.SAN, 2, 3));
    }

    @Test
    void testEngineLineFromCurrentPosition() {
        // the way to number an engine line: play it on a copy and take the moves after the game
        final ChessGame chessGame = new ChessGame("4k3/8/8/8/8/8/4P3/4K3 b - - 0 40");
        chessGame.playMoves(NotationType.SAN, "Kd7");
        final ChessGame line = chessGame.clone();
        line.playMoves(NotationType.UCI, "e2e4 d7e6 e1e2");
        assertEquals("41. e4 Ke6 42. Ke2", line.getMoveText(NotationType.SAN, chessGame.getMoves().size(), line.getMoves().size()));
        assertNotNull(line.getLastMove());
    }
}
