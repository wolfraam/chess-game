package io.github.wolfraam.chessgame;

import io.github.wolfraam.chessgame.board.Board;
import io.github.wolfraam.chessgame.board.Piece;
import io.github.wolfraam.chessgame.board.PieceType;
import io.github.wolfraam.chessgame.board.Side;
import io.github.wolfraam.chessgame.board.Square;
import io.github.wolfraam.chessgame.board.SquareColor;
import io.github.wolfraam.chessgame.move.IllegalMoveException;
import io.github.wolfraam.chessgame.move.KingState;
import io.github.wolfraam.chessgame.move.Move;
import io.github.wolfraam.chessgame.move.MoveHelper;
import io.github.wolfraam.chessgame.move.castle.CastleMoveType;
import io.github.wolfraam.chessgame.notation.LanguageSettings;
import io.github.wolfraam.chessgame.notation.NotationHelper;
import io.github.wolfraam.chessgame.notation.NotationMapping;
import io.github.wolfraam.chessgame.notation.NotationType;
import io.github.wolfraam.chessgame.opening.ChessOpening;
import io.github.wolfraam.chessgame.opening.ChessOpeningBook;
import io.github.wolfraam.chessgame.pgn.PGNData;
import io.github.wolfraam.chessgame.pgn.PGNTag;
import io.github.wolfraam.chessgame.result.ChessGameResult;
import io.github.wolfraam.chessgame.result.ChessGameResultType;
import io.github.wolfraam.chessgame.result.DrawType;
import io.github.wolfraam.chessgame.result.WinType;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringTokenizer;

/**
 * A Chess Game.
 */
public class ChessGame implements Serializable, Cloneable {
    @Serial
    private static final long serialVersionUID = 1L;


    private static final String DEFAULT_LANGUAGE_CODE = "en";
    private static final NotationMapping DEFAULT_NOTATION_MAPPING = LanguageSettings.getNotationMapping(DEFAULT_LANGUAGE_CODE);
    public static final String STANDARD_INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    // not final, clone() replaces them in the copy
    private Board board;
    private MoveHelper moveHelper;
    private List<Move> moves = new ArrayList<>();
    private PGNData pgnData = new PGNData();

    /**
     * Constructs a chess game with the initial position.
     */
    public ChessGame() {
        this(STANDARD_INITIAL_FEN);
    }

    /**
     * Constructs a chess game with the starting position of the fen argument. The fields at the end may be left out:
     * the halfmove clock and the fullmove number are then 0 and 1, the castling rights and the en passant square
     * "-".
     *
     * @throws IllegalArgumentException when the fen can not be parsed
     */
    public ChessGame(final String fen) {
        this(STANDARD_INITIAL_FEN.equals(fen) ? Board.fromInitialPosition() : Board.fromFen(fen));
    }

    /**
     * Constructs a chess game with the given board.
     */
    private ChessGame(final Board board) {
        this.board = board;
        moveHelper = new MoveHelper(board);
    }

    /**
     * Constructs a chess game with the given pieces, for a position that is composed rather than played: the
     * halfmove clock is 0, the fullmove number is 1, and castling is allowed wherever the kings and the rooks are
     * on their squares.
     *
     * @param square2Piece the pieces by their square
     * @param sideToMove   the side to move
     */
    public static ChessGame fromPieces(final Map<Square, Piece> square2Piece, final Side sideToMove) {
        return new ChessGame(Board.fromPieces(square2Piece, sideToMove, EnumSet.allOf(CastleMoveType.class), null, 0, 1));
    }

    private static Board flipColors(final Board board) {
        final Map<Square, Piece> square2Piece = new EnumMap<>(Square.class);
        for (final Square square : board.getOccupiedSquares()) {
            square2Piece.put(square.flipRank(), board.getPiece(square).flipSide());
        }
        final Set<CastleMoveType> castleMoveTypes = EnumSet.noneOf(CastleMoveType.class);
        for (final CastleMoveType castleMoveType : board.getCastlingRights()) {
            castleMoveTypes.add(castleMoveType.flipSide());
        }
        final Square enPassantTarget = board.getEnPassantTarget() == null ? null : board.getEnPassantTarget().flipRank();
        return Board.fromPieces(square2Piece, board.getSideToMove().flip(), castleMoveTypes, enPassantTarget,
                board.getHalfMoveCount(), board.getFullMoveCount());
    }

    private static String getSideName(final Side side) {
        return side == Side.WHITE ? "white" : "black";
    }

    /**
     * Whether the side can mate with the pieces on the board, by any series of legal moves, as the FIDE rules ask
     * when its opponent runs out of time. It can not with only its king, with a king and a single knight against
     * a lone king, or with a king and bishops on squares of one colour against a king with at most bishops on
     * squares of that same colour.
     */
    public boolean canMate(final Side side) {
        int knights = 0;
        final Set<SquareColor> bishopSquareColors = EnumSet.noneOf(SquareColor.class);
        boolean opponentHasPieces = false;
        boolean opponentHasOtherThanBishops = false;
        final Set<SquareColor> opponentBishopSquareColors = EnumSet.noneOf(SquareColor.class);
        for (final Square square : getOccupiedSquares()) {
            final Piece piece = getPiece(square);
            if (piece.pieceType == PieceType.KING) {
                continue;
            }
            if (piece.side == side) {
                switch (piece.pieceType) {
                    case KNIGHT -> knights++;
                    case BISHOP -> bishopSquareColors.add(square.squareColor);
                    default -> {
                        // a pawn, a rook or a queen
                        return true;
                    }
                }
            } else {
                opponentHasPieces = true;
                if (piece.pieceType == PieceType.BISHOP) {
                    opponentBishopSquareColors.add(square.squareColor);
                } else {
                    opponentHasOtherThanBishops = true;
                }
            }
        }
        if (knights > 1 || (knights == 1 && !bishopSquareColors.isEmpty()) || bishopSquareColors.size() > 1) {
            return true;
        }
        if (knights == 1) {
            return opponentHasPieces;
        }
        if (bishopSquareColors.isEmpty()) {
            return false;
        }
        // only bishops on squares of one colour: a mate needs a piece of the opponent to block its king in
        return opponentHasOtherThanBishops || !bishopSquareColors.containsAll(opponentBishopSquareColors);
    }

    /**
     * Clones the chess game. The clone of a subclass of ChessGame is an instance of that subclass.
     */
    @Override
    public ChessGame clone() {
        final ChessGame chessGame;
        try {
            chessGame = (ChessGame) super.clone();
        } catch (final CloneNotSupportedException e) {
            throw new AssertionError("ChessGame implements Cloneable", e);
        }
        chessGame.board = board.clone();
        chessGame.moveHelper = new MoveHelper(chessGame.board);
        chessGame.moves = new ArrayList<>(moves);
        chessGame.pgnData = new PGNData();
        chessGame.pgnData.copyFrom(pgnData);
        return chessGame;
    }

    /**
     * @return an ascii representation of the board
     */
    public String getASCII() {
        return board.getASCII();
    }

    /**
     * @return a set of all the PGN tags available. These are filled when a PGN import has been done.
     */
    public Set<PGNTag> getAvailablePGNTags() {
        return pgnData.getAvailablePGNTags();
    }

    /**
     * @return a list of all captured pieces in the order in which they were captured.
     */
    public List<Piece> getCapturedPieces() {
        final List<Piece> capturedPieces = new ArrayList<>();
        final ChessGame replayChessGame = new ChessGame(getInitialFen());
        for (final Move move : moves) {
            final Piece capturedPiece = replayChessGame.playMove(move);
            if (capturedPiece != null) {
                capturedPieces.add(capturedPiece);
            }
        }
        return capturedPieces;
    }

    /**
     * The castle moves the position still allows, whether or not they can be played right now: the third field of
     * the FEN.
     */
    public Set<CastleMoveType> getCastlingRights() {
        return board.getCastlingRights();
    }

    /**
     * The opening of the game: that of the last position the game reaches that has a name in the opening book,
     * starting from its initial position. A position is looked up by its pieces and the side to move only, so a
     * game that transposes into an opening gets its name.
     *
     * @return the opening, or null when no position of the game has a name. {@link ChessOpening#isEndOfVariation()}
     * tells whether the game has left the opening book.
     * @see ChessOpeningBook
     */
    public ChessOpening getChessOpening() {
        return ChessOpeningBook.getInstance().getLastChessOpening(getFenSmallList());
    }

    /**
     * The opening of the game after its first moves: that of the last position up to there that has a name in the
     * opening book.
     *
     * @param ply the number of moves played, from 0 to the number of moves of the game
     * @return the opening, or null before the first named position, and once the game has left the opening: when no
     * position from there to the end of the game has a name
     */
    public ChessOpening getChessOpening(final int ply) {
        checkPly(ply);
        return ChessOpeningBook.getInstance().getChessOpening(getFenSmallList(), ply);
    }

    /**
     * The same game with the colours flipped: the ranks of the initial position flipped (a1 becomes a8), every
     * piece of the other colour, the other side to move, the castling rights and the en passant square flipped
     * along, and the flipped moves played on it. The PGN tags and comments are kept; the tag FEN, when there is
     * one, gets the flipped initial position.
     */
    public ChessGame getColorFlipped() {
        final ChessGame chessGame = new ChessGame(flipColors(Board.fromFen(getInitialFen())));
        for (final Move move : moves) {
            chessGame.playMove(move.flipRank());
        }
        chessGame.pgnData.copyFrom(pgnData);
        if (pgnData.getPGNTagValue(PGNTag.FEN) != null) {
            chessGame.pgnData.setPGNTag(PGNTag.FEN, chessGame.getInitialFen());
        }
        return chessGame;
    }

    /**
     * @return the square behind a pawn that just moved two squares (the fourth field of the FEN), or null.
     */
    public Square getEnPassantSquare() {
        return board.getEnPassantTarget();
    }

    /**
     * @return the current board in FEN notation (Forsyth-Edwards Notation)
     */
    public String getFen() {
        return board.getFen();
    }

    /**
     * @return the FEN of every position of the game, the initial position first, then one after every move.
     */
    public List<String> getFenList() {
        final List<String> list = new ArrayList<>(moves.size() + 1);
        final Board replayBoard = Board.fromFen(getInitialFen());
        list.add(replayBoard.getFen());
        for (final Move move : moves) {
            replayBoard.playMove(move.from, move.to, move.promotion, false);
            list.add(replayBoard.getFen());
        }
        return list;
    }

    /**
     * A shorter version of FEN, without new lines and slashes and which combines empty squares
     * across files. It holds only the pieces and the side to move, so positions reached by different move orders
     * are the same.
     */
    public String getFenSmall() {
        return board.getFenSmall();
    }

    /**
     * @return the small FEN (see {@link #getFenSmall()}) of every position of the game, the initial position first,
     * then one after every move.
     */
    public List<String> getFenSmallList() {
        final List<String> list = new ArrayList<>(moves.size() + 1);
        final Board replayBoard = Board.fromFen(getInitialFen());
        list.add(replayBoard.getFenSmall());
        for (final Move move : moves) {
            replayBoard.playMove(move.from, move.to, move.promotion, false);
            list.add(replayBoard.getFenSmall());
        }
        return list;
    }

    /**
     * The number of the full moves. It starts at 1 and is incremented after Black's move.
     */
    public int getFullMoveCount() {
        return board.getFullMoveCount();
    }

    /**
     * The number of the full move in the position after the first moves of the game, counted from the fullmove
     * number of the initial position.
     *
     * @param ply the number of moves played, from 0
     */
    public int getFullMoveCount(final int ply) {
        return getInitialFullMoveCount() + (ply + (getInitialSideToMove() == Side.BLACK ? 1 : 0)) / 2;
    }

    /**
     * The result of the game as determined by the board. This does NOT take the "Result" tag of an PGN import
     * into account.
     * Returns null if there is no result yet.
     */
    public ChessGameResult getGameResult() {
        if (moveHelper.getKingState(board.getSideToMove(), true) == KingState.MATE) {
            return new ChessGameResult(ChessGameResultType.fromWinningSide(board.getSideToMove().flip()), WinType.CHECKMATE);
        } else if (board.isDrawInsufficientMaterial()) {
            return new ChessGameResult(ChessGameResultType.DRAW, DrawType.INSUFFICIENT_MATERIAL);
        } else if (board.isDrawFiftyMoveRule()) {
            return new ChessGameResult(ChessGameResultType.DRAW, DrawType.FIFTY_MOVE_RULE);
        } else if (board.isDrawThreefoldRepetition()) {
            return new ChessGameResult(ChessGameResultType.DRAW, DrawType.THREEFOLD_REPETITION);
        } else if (!moveHelper.hasLegalMoves()) {
            return new ChessGameResult(ChessGameResultType.DRAW, DrawType.STALE_MATE);
        }
        return null;
    }

    /**
     * The result of the game as determined by the board. This does NOT take the "Result" tag of an PGN import
     * into account.
     * Returns null if there is no result yet.
     */
    public ChessGameResultType getGameResultType() {
        final ChessGameResult chessGameResult = getGameResult();
        if (chessGameResult != null) {
            return chessGameResult.chessGameResultType;
        }
        return null;
    }

    /**
     * The number of halfmoves since the last capture or pawn move, for the fifty move rule: the fifth field of the
     * FEN.
     */
    public int getHalfMoveClock() {
        return board.getHalfMoveCount();
    }

    /**
     * Why the position can not occur in a game, or null when it can. A FEN is accepted as long as it can be parsed,
     * this checks what it can not tell: that each side has one king, that the side that is not to move is not in
     * check, that there are no pawns on the first or the last rank, and that a side does not have more pawns and
     * pieces than promotions can give.
     */
    public String getIllegalPositionReason() {
        for (final Side side : Side.values()) {
            final int kings = getSquares(Piece.fromPieceTypeAndSide(PieceType.KING, side)).size();
            if (kings != 1) {
                return "there are " + kings + " " + getSideName(side) + " kings, there must be one";
            }
        }
        for (final Side side : Side.values()) {
            for (final Square square : getSquares(Piece.fromPieceTypeAndSide(PieceType.PAWN, side))) {
                if (square.y == 0 || square.y == 7) {
                    return "there is a " + getSideName(side) + " pawn on " + square.name;
                }
            }
            final int pawns = getSquares(Piece.fromPieceTypeAndSide(PieceType.PAWN, side)).size();
            if (pawns > 8) {
                return getSideName(side) + " has " + pawns + " pawns, there can be at most 8";
            }
            final int promotedPieces = getPromotedPieceCount(side, PieceType.QUEEN, 1)
                    + getPromotedPieceCount(side, PieceType.ROOK, 2)
                    + getPromotedPieceCount(side, PieceType.BISHOP, 2)
                    + getPromotedPieceCount(side, PieceType.KNIGHT, 2);
            if (promotedPieces > 8 - pawns) {
                return getSideName(side) + " has more pieces than promotions of its pawns can give";
            }
        }
        final Side sideNotToMove = getSideToMove().flip();
        if (moveHelper.getKingState(sideNotToMove, false) != KingState.NORMAL) {
            return "the " + getSideName(sideNotToMove) + " king is in check while it is " + getSideName(getSideToMove())
                    + " to move";
        }
        return null;
    }

    /**
     * The fen of the board before move 1.
     */
    public String getInitialFen() {
        return board.getInitialFen();
    }

    /**
     * The fullmove number of the initial position.
     */
    public int getInitialFullMoveCount() {
        final String[] fenParts = getInitialFen().split(" ");
        return Integer.parseInt(fenParts[5]);
    }

    /**
     * The side to move in the initial position.
     */
    public Side getInitialSideToMove() {
        return "w".equals(getInitialFen().split(" ")[1]) ? Side.WHITE : Side.BLACK;
    }

    /**
     * The last played move, or null if no moves have been played.
     */
    public Move getLastMove() {
        if (!moves.isEmpty()) {
            return moves.get(moves.size() - 1);
        } else {
            return null;
        }
    }

    /**
     * @return all legal moves for the current position.
     */
    public Set<Move> getLegalMoves() {
        return moveHelper.getLegalMoves();
    }

    /**
     * @return all legal moves for the piece on the square.
     */
    public Set<Move> getLegalMoves(final Square from) {
        return moveHelper.getLegalMoves(from);
    }

    /**
     * @return the Move parsed by the rules of the notationType
     * @throws IllegalMoveException if the notation is not correct
     */
    public Move getMove(final NotationType notationType, final String move) throws IllegalMoveException {
        return getMove(notationType, DEFAULT_LANGUAGE_CODE, move);
    }

    /**
     * @return the Move parsed by the rules of the notationType and the given language
     * @throws IllegalMoveException if the notation is not correct
     */
    public Move getMove(final NotationType notationType, final String languageCode, final String move) throws IllegalMoveException {
        final NotationMapping notationMapping = getNotationMapping(languageCode);
        return new NotationHelper().getMove(notationMapping, board, notationType, move);
    }

    /**
     * The move number written before a move in a line of moves, the way PGN does it: "9." before a move of white,
     * and "9..." before a move of black when it starts the line (or follows a comment); otherwise an empty string.
     * The number is counted from the initial position, its side to move and fullmove number.
     *
     * @param ply         the index of the move, the first move of the game is 0
     * @param firstOfLine whether the move starts the line
     */
    public String getMoveNumberText(final int ply, final boolean firstOfLine) {
        if (getSideToMove(ply) == Side.WHITE) {
            return getFullMoveCount(ply) + ".";
        }
        return firstOfLine ? getFullMoveCount(ply) + "..." : "";
    }

    /**
     * The moves from one ply up to another as a line with move numbers, the way PGN writes it: "23... e6 24. c4".
     *
     * @param notationType the notation of the moves
     * @param fromPly      the index of the first move, inclusive
     * @param toPly        the index of the last move, exclusive
     */
    public String getMoveText(final NotationType notationType, final int fromPly, final int toPly) {
        if (fromPly < 0 || toPly > moves.size() || fromPly > toPly) {
            throw new IndexOutOfBoundsException("Invalid range " + fromPly + " - " + toPly + " for " + moves.size() + " moves");
        }
        final List<String> notationList = getNotationList(notationType);
        final StringBuilder stringBuilder = new StringBuilder();
        for (int ply = fromPly; ply < toPly; ply++) {
            final String moveNumberText = getMoveNumberText(ply, ply == fromPly);
            if (!moveNumberText.isEmpty()) {
                stringBuilder.append(moveNumberText).append(' ');
            }
            stringBuilder.append(notationList.get(ply));
            if (ply < toPly - 1) {
                stringBuilder.append(' ');
            }
        }
        return stringBuilder.toString();
    }

    /**
     * @return all played moves of this game.
     */
    public List<Move> getMoves() {
        return Collections.unmodifiableList(moves);
    }

    /**
     * @return the notation of the move in the given notationType
     */
    public String getNotation(final NotationType notationType, final Move move) {
        return getNotation(notationType, DEFAULT_LANGUAGE_CODE, move);
    }

    /**
     * @return the notation of the move in the given notationType and language
     */
    public String getNotation(final NotationType notationType, final String languageCode, final Move move) {
        final NotationMapping notationMapping = getNotationMapping(languageCode);
        return new NotationHelper().getMoveNotation(notationMapping, board, notationType, move);
    }

    /**
     * @return all played moves of this game in the given notationType
     */
    public List<String> getNotationList(final NotationType notationType) {
        return getNotationList(notationType, DEFAULT_LANGUAGE_CODE);
    }

    /**
     * @return all played moves of this game in the given notationType and language
     */
    public List<String> getNotationList(final NotationType notationType, final String languageCode) {
        final List<String> list = new ArrayList<>(moves.size());
        final NotationMapping notationMapping = getNotationMapping(languageCode);
        final ChessGame replayChessGame = new ChessGame(getInitialFen());
        final NotationHelper notationHelper = new NotationHelper();
        for (final Move move : moves) {
            list.add(notationHelper.getMoveNotation(notationMapping, replayChessGame.board, notationType, move));
            replayChessGame.playMove(move);
        }
        return list;
    }

    /**
     * The same pieces with the other side to move, as if the side to move could pass: what a threat is looked for
     * in. The castling rights stay, the en passant square is gone, the halfmove clock counts the pass as a move.
     *
     * @return the position, or null when it is not a legal position (see {@link #getIllegalPositionReason()}),
     * which it is not when the side to move is in check
     */
    public ChessGame getNullMovePosition() {
        final Side sideToMove = getSideToMove();
        final ChessGame chessGame = new ChessGame(Board.fromPieces(getPieces(), sideToMove.flip(), getCastlingRights(),
                null, getHalfMoveClock() + 1, getFullMoveCount() + (sideToMove == Side.BLACK ? 1 : 0)));
        return chessGame.getIllegalPositionReason() == null ? chessGame : null;
    }

    /**
     * @return the occupied squares of the current board, a copy
     */
    public Set<Square> getOccupiedSquares() {
        return copyOf(board.getOccupiedSquares());
    }

    /**
     * @return the PGNData.
     */
    public PGNData getPGNData() {
        return pgnData;
    }

    /**
     * @return piece on the square of the current board.
     */
    public Piece getPiece(final Square square) {
        return board.getPiece(square);
    }

    /**
     * @return the pieces of the current board by their square.
     */
    public Map<Square, Piece> getPieces() {
        final Map<Square, Piece> square2Piece = new EnumMap<>(Square.class);
        for (final Square square : board.getOccupiedSquares()) {
            square2Piece.put(square, board.getPiece(square));
        }
        return square2Piece;
    }

    /**
     * @return the pieces of one side of the current board by their square.
     */
    public Map<Square, Piece> getPieces(final Side side) {
        final Map<Square, Piece> square2Piece = getPieces();
        square2Piece.values().removeIf(piece -> piece.side != side);
        return square2Piece;
    }

    /**
     * The result when a side runs out of time, by the FIDE rules: its opponent wins, unless the opponent can not mate
     * by any series of legal moves (see {@link #canMate(Side)}), which makes it a draw.
     *
     * @param outOfTime the side that ran out of time
     */
    public ChessGameResult getResultOnTimeout(final Side outOfTime) {
        final Side opponent = outOfTime.flip();
        if (canMate(opponent)) {
            return new ChessGameResult(ChessGameResultType.fromWinningSide(opponent), WinType.TIMEOUT);
        }
        return new ChessGameResult(ChessGameResultType.DRAW, DrawType.TIMEOUT_VS_INSUFFICIENT_MATERIAL);
    }

    /**
     * The current score. Returns a positive integer when white has captured more, negative when black has captured more
     * and 0 when black and white have captured the same. pawn = 1, knight = 3, bishop = 3, rook = 5, queen = 9
     */
    public int getScore() {
        int white = 0;
        int black = 0;

        for (final Square square : getOccupiedSquares()) {
            final Piece piece = getPiece(square);
            switch (piece) {
                case WHITE_PAWN:
                    white++;
                    break;
                case WHITE_KNIGHT:
                case WHITE_BISHOP:
                    white += 3;
                    break;
                case WHITE_ROOK:
                    white += 5;
                    break;
                case WHITE_QUEEN:
                    white += 9;
                    break;
                case BLACK_PAWN:
                    black++;
                    break;
                case BLACK_KNIGHT:
                case BLACK_BISHOP:
                    black += 3;
                    break;
                case BLACK_ROOK:
                    black += 5;
                    break;
                case BLACK_QUEEN:
                    black += 9;
                    break;
                case WHITE_KING:
                case BLACK_KING:
                    break;
            }
        }
        return white - black;
    }

    /**
     * @return the side whose turn it is to move.
     */
    public Side getSideToMove() {
        return board.getSideToMove();
    }

    /**
     * The side to move in the position after the first moves of the game: the side that plays the move with this
     * index.
     *
     * @param ply the number of moves played, from 0
     */
    public Side getSideToMove(final int ply) {
        return ply % 2 == 0 ? getInitialSideToMove() : getInitialSideToMove().flip();
    }

    /**
     * @return all the squares where the given piece is on the board, a copy
     */
    public Set<Square> getSquares(final Piece piece) {
        return copyOf(board.getSquares(piece));
    }

    /**
     * @return all the squares of pieces which are checking the opposing king
     */
    public Set<Square> getSquaresAttackingKing() {
        return moveHelper.getSquaresAttackingKing(getSideToMove());
    }

    /**
     * @return a new chess game with the first moves of this game, its PGN tags, and the comments of those moves.
     */
    public ChessGame getSubset(final int moveCount) {
        final ChessGame chessGame = new ChessGame(getInitialFen());
        int i = 0;
        for (final Move move : getMoves()) {
            if (i >= moveCount) {
                break;
            }
            chessGame.playMove(move);
            i++;
        }
        chessGame.pgnData.copyFrom(pgnData, moveCount);
        return chessGame;
    }

    /**
     * @return whether the move takes a piece, en passant included. The move is not checked for being legal.
     */
    public boolean isCapture(final Move move) {
        final Piece piece = board.getPiece(move.from);
        if (piece == null) {
            return false;
        }
        final Piece target = board.getPiece(move.to);
        return (target != null && target.side != piece.side) || board.isEnPassant(move.from, move.to);
    }

    /**
     * @return whether the side to move is mated.
     */
    public boolean isCheckmate() {
        return isKingAttacked() && !moveHelper.hasLegalMoves();
    }

    /**
     * @return is the king checked?
     */
    public boolean isKingAttacked() {
        return moveHelper.getKingState(board.getSideToMove(), false) == KingState.CHECK;
    }

    /**
     * @return whether the move is legal.
     */
    public boolean isLegalMove(final Move move) {
        return moveHelper.isLegalMove(move);
    }

    /**
     * @return whether the side to move is not in check and has no legal move.
     */
    public boolean isStalemate() {
        return !isKingAttacked() && !moveHelper.hasLegalMoves();
    }

    /**
     * @return plays the move. Does NOT check whether the move is legal.
     */
    public Piece playMove(final Move move) {
        final Piece capturedPiece = board.playMove(move.from, move.to, move.promotion, true);
        moves.add(move);
        return capturedPiece;
    }

    /**
     * Plays the move given in the notation type.
     *
     * @throws IllegalMoveException if the notation is not correct
     */
    public void playMove(final NotationType notationType, final String move) throws IllegalMoveException {
        playMove(notationType, DEFAULT_LANGUAGE_CODE, move);
    }

    /**
     * Plays the move given in the language and notation type.
     *
     * @throws IllegalMoveException if the notation is not correct
     */
    public void playMove(final NotationType notationType, final String languageCode, final String move) throws IllegalMoveException {
        playMove(getMove(notationType, languageCode, move));
    }

    /**
     * Plays the moves given in notation type.
     *
     * @param movesArgument the moves space or comma seperated
     * @throws IllegalMoveException if a notation is not correct
     */
    public void playMoves(final NotationType notationType, final String movesArgument) throws IllegalMoveException {
        playMoves(notationType, DEFAULT_LANGUAGE_CODE, movesArgument);
    }

    /**
     * Plays the moves given in the notation type.
     *
     * @throws IllegalMoveException if a notation is not correct
     */
    public void playMoves(final NotationType notationType, final List<String> moveList) throws IllegalMoveException {
        playMoves(DEFAULT_LANGUAGE_CODE, notationType, moveList);
    }

    /**
     * Plays the moves given in the notation type and language.
     *
     * @param movesArgument the moves space or comma seperated
     * @throws IllegalMoveException if a notation is not correct
     */
    public void playMoves(final NotationType notationType, final String languageCode, final String movesArgument) throws IllegalMoveException {
        playMoves(languageCode, notationType, stringToList(movesArgument));
    }

    /**
     * Plays the moves given in the notation type and language.
     *
     * @throws IllegalMoveException if a notation is not correct
     */
    public void playMoves(final String languageCode, final NotationType notationType, final List<String> moveList) throws IllegalMoveException {
        for (final String move : moveList) {
            playMove(notationType, languageCode, move);
        }
    }

    /**
     * @return a copy of this game with the move played on it, this game itself stays as it is. Like
     * {@link #playMove(Move)} it does NOT check whether the move is legal.
     */
    public ChessGame withMove(final Move move) {
        final ChessGame chessGame = clone();
        chessGame.playMove(move);
        return chessGame;
    }

    private void checkPly(final int ply) {
        if (ply < 0 || ply > moves.size()) {
            throw new IndexOutOfBoundsException("Invalid ply " + ply + " for " + moves.size() + " moves");
        }
    }

    private NotationMapping getNotationMapping(final String languageCode) {
        if (DEFAULT_LANGUAGE_CODE.equals(languageCode)) {
            return DEFAULT_NOTATION_MAPPING;
        }
        NotationMapping notationMapping = LanguageSettings.getNotationMapping(languageCode);
        if (notationMapping == null) {
            notationMapping = DEFAULT_NOTATION_MAPPING;
        }
        return notationMapping;
    }

    private static Set<Square> copyOf(final Set<Square> squares) {
        final Set<Square> copy = EnumSet.noneOf(Square.class);
        copy.addAll(squares);
        return copy;
    }

    private int getPromotedPieceCount(final Side side, final PieceType pieceType, final int initialCount) {
        return Math.max(0, getSquares(Piece.fromPieceTypeAndSide(pieceType, side)).size() - initialCount);
    }

    private List<String> stringToList(final String movesArgument) {
        final List<String> list = new ArrayList<>();
        final StringTokenizer stringTokenizer = new StringTokenizer(movesArgument, " ,");
        while (stringTokenizer.hasMoreTokens()) {
            list.add(stringTokenizer.nextToken());
        }
        return list;
    }
}
