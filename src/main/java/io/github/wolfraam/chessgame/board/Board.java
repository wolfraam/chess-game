package io.github.wolfraam.chessgame.board;

import io.github.wolfraam.chessgame.move.castle.CastleMoveType;
import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The chess board.
 */
public final class Board implements Serializable, Cloneable {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final String INVALID_FEN = "Invalid fen: ";


    /**
     * Parses a FEN. The fields at the end may be left out, as EPD and many websites do: the halfmove clock and the
     * fullmove number are then 0 and 1, the castling rights and the en passant square "-".
     *
     * @throws IllegalArgumentException when the FEN can not be parsed
     */
    public static Board fromFen(final String fen) {
        final String[] fenParts = fen.trim().split("\\s+");
        if (fenParts.length < 2 || fenParts.length > 6) {
            throw new IllegalArgumentException(INVALID_FEN + fen);
        }
        final Map<Square, Piece> square2Piece = parsePiecePlacement(fenParts[0], fen);

        final Side sideToMove;
        if ("w".equals(fenParts[1])) {
            sideToMove = Side.WHITE;
        } else if ("b".equals(fenParts[1])) {
            sideToMove = Side.BLACK;
        } else {
            throw new IllegalArgumentException("Invalid side to move in fen: " + fen);
        }

        final String castling = fenParts.length > 2 ? fenParts[2] : "-";
        final Set<CastleMoveType> castleMoveTypes = EnumSet.noneOf(CastleMoveType.class);
        if (castling.contains("K")) {
            castleMoveTypes.add(CastleMoveType.WHITE_KING_SIDE);
        }
        if (castling.contains("Q")) {
            castleMoveTypes.add(CastleMoveType.WHITE_QUEEN_SIDE);
        }
        if (castling.contains("k")) {
            castleMoveTypes.add(CastleMoveType.BLACK_KING_SIDE);
        }
        if (castling.contains("q")) {
            castleMoveTypes.add(CastleMoveType.BLACK_QUEEN_SIDE);
        }

        Square enPassantTarget = null;
        if (fenParts.length > 3 && !"-".equals(fenParts[3])) {
            enPassantTarget = Square.fromName(fenParts[3]);
            if (enPassantTarget == null) {
                throw new IllegalArgumentException("Invalid en passant square in fen: " + fen);
            }
        }

        try {
            final int halfMoveCount = fenParts.length > 4 ? Integer.parseInt(fenParts[4]) : 0;
            final int fullMoveCount = fenParts.length > 5 ? Integer.parseInt(fenParts[5]) : 1;
            return fromPieces(square2Piece, sideToMove, castleMoveTypes, enPassantTarget, halfMoveCount, fullMoveCount);
        } catch (final NumberFormatException e) {
            throw new IllegalArgumentException("Invalid move counters in fen: " + fen, e);
        }
    }

    /**
     * Makes a board from its parts. Castling rights the position does not allow, because the king or the rook is not
     * on its square, are left out.
     */
    public static Board fromPieces(final Map<Square, Piece> square2Piece,
                                   final Side sideToMove,
                                   final Set<CastleMoveType> castleMoveTypes,
                                   final Square enPassantTarget,
                                   final int halfMoveCount,
                                   final int fullMoveCount) {
        final Board board = new Board(new BoardData());
        for (final Map.Entry<Square, Piece> entry : square2Piece.entrySet()) {
            board.boardData.putPieceOnSquare(entry.getKey(), entry.getValue());
        }
        board.sideToMove = sideToMove;
        for (final CastleMoveType castleMoveType : castleMoveTypes) {
            final Square kingSquare = castleMoveType.side == Side.WHITE ? Square.E1 : Square.E8;
            if (board.boardData.getPiece(kingSquare) == Piece.fromPieceTypeAndSide(PieceType.KING, castleMoveType.side)
                    && board.boardData.getPiece(castleMoveType.rookFrom) == castleMoveType.rookPiece) {
                board.allowedCastleMoveTypes.add(castleMoveType);
            }
        }
        board.enPassantTarget = enPassantTarget;
        board.halfMoveCount = halfMoveCount;
        board.fullMoveCount = fullMoveCount;
        board.initialFen = board.getFen();
        board.updateHistory();
        return board;
    }

    /**
     * @return the first field of a FEN for the pieces: the eighth rank first and within a rank the a-file first.
     */
    public static String getPiecePlacement(final Map<Square, Piece> square2Piece) {
        final StringBuilder stringBuilder = new StringBuilder();
        int blankCount = 0;
        for (final Square square : Square.FEN_SQUARE_LIST) {
            final Piece piece = square2Piece.get(square);
            if (piece != null) {
                if (blankCount != 0) {
                    stringBuilder.append(blankCount);
                    blankCount = 0;
                }
                stringBuilder.append(piece.fenCharacter);
            } else {
                blankCount++;
            }
            if (square.x == 7) {
                if (blankCount != 0) {
                    stringBuilder.append(blankCount);
                    blankCount = 0;
                }
                if (square.y != 0) {
                    stringBuilder.append('/');
                }
            }
        }
        return stringBuilder.toString();
    }

    /**
     * @return the pieces of the first field of a FEN.
     * @throws IllegalArgumentException when the field can not be parsed
     */
    public static Map<Square, Piece> parsePiecePlacement(final String piecePlacement) {
        return parsePiecePlacement(piecePlacement, piecePlacement);
    }

    private static Map<Square, Piece> parsePiecePlacement(final String piecePlacement, final String fen) {
        final Map<Square, Piece> square2Piece = new EnumMap<>(Square.class);
        int squareIndex = 0;
        int rankEnds = 0;
        for (final char c : piecePlacement.toCharArray()) {
            if (c == '/') {
                // every rank has exactly 8 squares
                rankEnds++;
                if (squareIndex != rankEnds * 8) {
                    throw new IllegalArgumentException(INVALID_FEN + fen);
                }
            } else if (c >= '1' && c <= '8') {
                squareIndex += c - '0';
            } else {
                final Piece piece = Piece.fromFenNotation(c);
                if (piece == null || squareIndex >= 64) {
                    throw new IllegalArgumentException(INVALID_FEN + fen);
                }
                square2Piece.put(Square.FEN_SQUARE_LIST.get(squareIndex), piece);
                squareIndex++;
            }
        }
        if (squareIndex != 64 || rankEnds != 7) {
            throw new IllegalArgumentException(INVALID_FEN + fen);
        }
        return square2Piece;
    }

    public static Board fromInitialPosition() {
        final Board board = new Board(new BoardData());

        board.boardData.putPieceOnSquare(Square.A1, Piece.WHITE_ROOK);
        board.boardData.putPieceOnSquare(Square.B1, Piece.WHITE_KNIGHT);
        board.boardData.putPieceOnSquare(Square.C1, Piece.WHITE_BISHOP);
        board.boardData.putPieceOnSquare(Square.D1, Piece.WHITE_QUEEN);
        board.boardData.putPieceOnSquare(Square.E1, Piece.WHITE_KING);
        board.boardData.putPieceOnSquare(Square.F1, Piece.WHITE_BISHOP);
        board.boardData.putPieceOnSquare(Square.G1, Piece.WHITE_KNIGHT);
        board.boardData.putPieceOnSquare(Square.H1, Piece.WHITE_ROOK);

        board.boardData.putPieceOnSquare(Square.A2, Piece.WHITE_PAWN);
        board.boardData.putPieceOnSquare(Square.B2, Piece.WHITE_PAWN);
        board.boardData.putPieceOnSquare(Square.C2, Piece.WHITE_PAWN);
        board.boardData.putPieceOnSquare(Square.D2, Piece.WHITE_PAWN);
        board.boardData.putPieceOnSquare(Square.E2, Piece.WHITE_PAWN);
        board.boardData.putPieceOnSquare(Square.F2, Piece.WHITE_PAWN);
        board.boardData.putPieceOnSquare(Square.G2, Piece.WHITE_PAWN);
        board.boardData.putPieceOnSquare(Square.H2, Piece.WHITE_PAWN);

        board.boardData.putPieceOnSquare(Square.A8, Piece.BLACK_ROOK);
        board.boardData.putPieceOnSquare(Square.B8, Piece.BLACK_KNIGHT);
        board.boardData.putPieceOnSquare(Square.C8, Piece.BLACK_BISHOP);
        board.boardData.putPieceOnSquare(Square.D8, Piece.BLACK_QUEEN);
        board.boardData.putPieceOnSquare(Square.E8, Piece.BLACK_KING);
        board.boardData.putPieceOnSquare(Square.F8, Piece.BLACK_BISHOP);
        board.boardData.putPieceOnSquare(Square.G8, Piece.BLACK_KNIGHT);
        board.boardData.putPieceOnSquare(Square.H8, Piece.BLACK_ROOK);

        board.boardData.putPieceOnSquare(Square.A7, Piece.BLACK_PAWN);
        board.boardData.putPieceOnSquare(Square.B7, Piece.BLACK_PAWN);
        board.boardData.putPieceOnSquare(Square.C7, Piece.BLACK_PAWN);
        board.boardData.putPieceOnSquare(Square.D7, Piece.BLACK_PAWN);
        board.boardData.putPieceOnSquare(Square.E7, Piece.BLACK_PAWN);
        board.boardData.putPieceOnSquare(Square.F7, Piece.BLACK_PAWN);
        board.boardData.putPieceOnSquare(Square.G7, Piece.BLACK_PAWN);
        board.boardData.putPieceOnSquare(Square.H7, Piece.BLACK_PAWN);

        board.sideToMove = Side.WHITE;
        board.allowedCastleMoveTypes.addAll(EnumSet.allOf(CastleMoveType.class));

        board.halfMoveCount = 0;
        board.fullMoveCount = 1;
        board.initialFen = board.getFen();

        board.updateHistory();

        return board;
    }

    private final Set<CastleMoveType> allowedCastleMoveTypes = EnumSet.noneOf(CastleMoveType.class);
    private final BoardData boardData;
    private Square enPassantTarget;
    private final Map<String, Integer> fen2Repetitions = new HashMap<>();
    private int fullMoveCount;
    private int halfMoveCount;
    private String initialFen;
    private Side sideToMove;

    private Board(final BoardData boardData) {
        this.boardData = boardData;
    }

    public boolean canCastle(final CastleMoveType castleMoveType) {
        return allowedCastleMoveTypes.contains(castleMoveType);
    }

    @Override
    public Board clone() {
        final Board board = new Board(boardData.clone());
        board.allowedCastleMoveTypes.addAll(allowedCastleMoveTypes);
        board.enPassantTarget = enPassantTarget;
        board.fullMoveCount = fullMoveCount;
        board.halfMoveCount = halfMoveCount;
        board.initialFen = initialFen;
        board.fen2Repetitions.putAll(fen2Repetitions);
        board.sideToMove = sideToMove;

        return board;
    }

    public String getASCII() {
        final StringBuilder stringBuilder = new StringBuilder();
        for (final Square square : Square.FEN_SQUARE_LIST) {
            final Piece piece = boardData.getPiece(square);
            if (piece != null) {
                stringBuilder.append(piece.fenCharacter);
            } else {
                stringBuilder.append('_');
            }
            if (square.x == 7) {
                stringBuilder.append('\n');
            }
        }
        return stringBuilder.toString();
    }

    /**
     * @return the castle moves that are still allowed, whether or not they can be played right now.
     */
    public Set<CastleMoveType> getCastlingRights() {
        return EnumSet.copyOf(allowedCastleMoveTypes);
    }

    /**
     * @return the square behind a pawn that just moved two squares, or null.
     */
    public Square getEnPassantTarget() {
        return enPassantTarget;
    }

    public String getFen() {
        return getFen(true);
    }

    public String getFenSmall() {
        final StringBuilder stringBuilder = new StringBuilder();
        int blankCount = 0;
        for (final Square square : Square.FEN_SQUARE_LIST) {
            final Piece piece = boardData.getPiece(square);
            if (piece != null) {
                if (blankCount != 0) {
                    stringBuilder.append(blankCount);
                    blankCount = 0;
                }
                stringBuilder.append(piece.fenCharacter);
            } else {
                blankCount++;
            }
        }
        if (sideToMove == Side.WHITE) {
            stringBuilder.append('w');
        }
        return stringBuilder.toString();
    }

    public int getFullMoveCount() {
        return fullMoveCount;
    }

    /**
     * @return the number of halfmoves since the last capture or pawn move, for the fifty move rule.
     */
    public int getHalfMoveCount() {
        return halfMoveCount;
    }

    public String getInitialFen() {
        return initialFen;
    }

    /**
     * @return the occupied squares, a view that follows the board and can not be changed
     */
    public Set<Square> getOccupiedSquares() {
        return Collections.unmodifiableSet(boardData.getOccupiedSquares());
    }

    public Piece getPiece(final Square square) {
        return boardData.getPiece(square);
    }

    public Side getSideToMove() {
        return sideToMove;
    }

    /**
     * @return the squares of the piece, a view that follows the board and can not be changed
     */
    public Set<Square> getSquares(final Piece piece) {
        return Collections.unmodifiableSet(boardData.getSquares(piece));
    }

    public boolean isDrawFiftyMoveRule() {
        return 100 <= halfMoveCount;
    }

    public boolean isDrawInsufficientMaterial() {
        if (getSquares(Piece.BLACK_PAWN).isEmpty() &&
                getSquares(Piece.WHITE_PAWN).isEmpty() &&
                getSquares(Piece.BLACK_ROOK).isEmpty() &&
                getSquares(Piece.WHITE_ROOK).isEmpty() &&
                getSquares(Piece.BLACK_QUEEN).isEmpty() &&
                getSquares(Piece.WHITE_QUEEN).isEmpty()) {
            final Set<Square> blackBishopSquares = getSquares(Piece.BLACK_BISHOP);
            final Set<Square> whiteBishopSquares = getSquares(Piece.WHITE_BISHOP);

            final int blackBishopsAndKnights = blackBishopSquares.size() + getSquares(Piece.BLACK_KNIGHT).size();
            final int whiteBishopsAndKnights = whiteBishopSquares.size() + getSquares(Piece.WHITE_KNIGHT).size();

            if (blackBishopsAndKnights < 2 && whiteBishopsAndKnights < 2) {
                if (blackBishopsAndKnights == 0 || whiteBishopsAndKnights == 0) {
                    // king against king,
                    // king against king and bishop,
                    // king against king and knight
                    return true;
                } else {
                    final int blackBishops = blackBishopSquares.size();
                    final int whiteBishops = whiteBishopSquares.size();

                    // king and bishop against king and bishop, with both bishops on squares of the same color
                    if (blackBishops == 1 && whiteBishops == 1) {
                        return blackBishopSquares.iterator().next().squareColor ==
                                whiteBishopSquares.iterator().next().squareColor;
                    }
                }
            }
        }
        return false;
    }

    public boolean isDrawThreefoldRepetition() {
        return 2 < fen2Repetitions.getOrDefault(getRepetitionKey(), 0);
    }

    public boolean isEnPassant(final Square from, final Square to) {
        if (to == enPassantTarget) {
            final Piece fromPiece = getPiece(from);
            if (fromPiece.pieceType == PieceType.PAWN) {
                if (from.x != to.x) {
                    return squareIsEmpty(to);
                }
            }
        }
        return false;
    }

    public Piece playMove(final Square from, final Square to, final PieceType promotion, final boolean updateHistory) {
        final boolean isEnPassant = isEnPassant(from, to);

        final Piece piece = boardData.getPiece(from);
        boardData.removePieceFromSquare(from);
        Piece capturedPiece = boardData.getPiece(to);

        if (isEnPassant) {
            final Square capturedPawnSquare = Square.fromCoordinates(to.x, from.y);
            capturedPiece = boardData.getPiece(capturedPawnSquare);
            boardData.removePieceFromSquare(capturedPawnSquare);
        } else if (capturedPiece != null) {
            boardData.removePieceFromSquare(to);
        }

        if (promotion != null) {
            boardData.putPieceOnSquare(to, Piece.fromPieceTypeAndSide(promotion, piece.side));
        } else {
            boardData.putPieceOnSquare(to, piece);
        }

        final CastleMoveType castleMoveType = CastleMoveType.determine(from, to, piece);
        if (castleMoveType != null) {
            final Piece rookPiece = boardData.getPiece(castleMoveType.rookFrom);
            boardData.removePieceFromSquare(castleMoveType.rookFrom);
            boardData.putPieceOnSquare(castleMoveType.rookTo, rookPiece);
        }

        if (piece.pieceType == PieceType.PAWN && Math.abs(from.y - to.y) == 2) {
            enPassantTarget = Square.fromCoordinates(to.x, to.y + (sideToMove == Side.WHITE ? -1 : 1));
        } else {
            enPassantTarget = null;
        }

        if ((piece == Piece.WHITE_ROOK && from == Square.A1) || (capturedPiece == Piece.WHITE_ROOK && to == Square.A1) || piece == Piece.WHITE_KING) {
            allowedCastleMoveTypes.remove(CastleMoveType.WHITE_QUEEN_SIDE);
        }
        if ((piece == Piece.WHITE_ROOK && from == Square.H1) || (capturedPiece == Piece.WHITE_ROOK && to == Square.H1) || piece == Piece.WHITE_KING) {
            allowedCastleMoveTypes.remove(CastleMoveType.WHITE_KING_SIDE);
        }
        if ((piece == Piece.BLACK_ROOK && from == Square.A8) || (capturedPiece == Piece.BLACK_ROOK && to == Square.A8) || piece == Piece.BLACK_KING) {
            allowedCastleMoveTypes.remove(CastleMoveType.BLACK_QUEEN_SIDE);
        }
        if ((piece == Piece.BLACK_ROOK && from == Square.H8) || (capturedPiece == Piece.BLACK_ROOK && to == Square.H8) || piece == Piece.BLACK_KING) {
            allowedCastleMoveTypes.remove(CastleMoveType.BLACK_KING_SIDE);
        }

        sideToMove = sideToMove.flip();
        if (sideToMove == Side.WHITE) {
            fullMoveCount++;
        }
        if (piece.pieceType == PieceType.PAWN || capturedPiece != null) {
            halfMoveCount = 0;
        } else {
            halfMoveCount++;
        }

        if (updateHistory) {
            if (piece.pieceType == PieceType.PAWN) {
                fen2Repetitions.clear();
            }
            updateHistory();
        }

        return capturedPiece;
    }

    public <T> T playMoveAndRollBack(final Square from, final Square to, final PieceType promotion, final Supplier<T> supplier) {

        // Store data
        final Set<CastleMoveType> currentAllowedCastleMoveTypes = EnumSet.copyOf(allowedCastleMoveTypes);

        final Square currentEnPassantTarget = enPassantTarget;
        final int currentFullMoveCount = fullMoveCount;
        final int currenHalfMoveCount = halfMoveCount;

        // Play Move
        final boolean isEnPassant = isEnPassant(from, to);
        final Piece piece = boardData.getPiece(from);
        final Piece capturedPiece = playMove(from, to, promotion, false);

        // Call supplier
        final T returnValue = supplier.get();

        // Roll Back
        boardData.removePieceFromSquare(to);
        boardData.putPieceOnSquare(from, piece);

        if (isEnPassant) {
            final Square capturedPawnSquare = Square.fromCoordinates(to.x, from.y);
            boardData.putPieceOnSquare(capturedPawnSquare, capturedPiece);
        } else {
            if (capturedPiece != null) {
                boardData.putPieceOnSquare(to, capturedPiece);
            }
        }

        final CastleMoveType castleMoveType = CastleMoveType.determine(from, to, piece);
        if (castleMoveType != null) {
            final Piece rookPiece = boardData.getPiece(castleMoveType.rookTo);
            boardData.removePieceFromSquare(castleMoveType.rookTo);
            boardData.putPieceOnSquare(castleMoveType.rookFrom, rookPiece);
        }

        sideToMove = sideToMove.flip();

        allowedCastleMoveTypes.clear();
        allowedCastleMoveTypes.addAll(currentAllowedCastleMoveTypes);
        enPassantTarget = currentEnPassantTarget;
        fullMoveCount = currentFullMoveCount;
        halfMoveCount = currenHalfMoveCount;

        return returnValue;
    }

    public boolean squareIsEmpty(final Square square) {
        return boardData.getPiece(square) == null;
    }

    private String getFen(final boolean includeCounters) {
        final StringBuilder stringBuilder = new StringBuilder(getPiecePlacement(boardData.getSquare2Piece()));
        stringBuilder.append(' ');
        if (sideToMove == Side.BLACK) {
            stringBuilder.append('b');
        } else if (sideToMove == Side.WHITE) {
            stringBuilder.append('w');
        }

        stringBuilder.append(' ');
        if (allowedCastleMoveTypes.contains(CastleMoveType.WHITE_KING_SIDE)) {
            stringBuilder.append('K');
        }
        if (allowedCastleMoveTypes.contains(CastleMoveType.WHITE_QUEEN_SIDE)) {
            stringBuilder.append('Q');
        }
        if (allowedCastleMoveTypes.contains(CastleMoveType.BLACK_KING_SIDE)) {
            stringBuilder.append('k');
        }
        if (allowedCastleMoveTypes.contains(CastleMoveType.BLACK_QUEEN_SIDE)) {
            stringBuilder.append('q');
        }
        if (allowedCastleMoveTypes.isEmpty()) {
            stringBuilder.append('-');
        }

        stringBuilder.append(' ');

        if (enPassantTarget == null) {
            stringBuilder.append('-');
        } else {
            stringBuilder.append(enPassantTarget.name);
        }

        if (includeCounters) {
            stringBuilder.append(' ').append(halfMoveCount).append(' ').append(fullMoveCount);
        }

        return stringBuilder.toString();
    }

    /**
     * The position as far as a repetition is concerned: the FEN without the move counters, where the en passant
     * square only counts when a pawn of the side to move stands next to the pawn that can be taken. After a double
     * step that no pawn can take, the position is the same as the one with the pawn on the same square that comes
     * up later.
     */
    private String getRepetitionKey() {
        final String fen = getFen(false);
        if (enPassantTarget == null || canTakeEnPassant()) {
            return fen;
        }
        return fen.substring(0, fen.length() - enPassantTarget.name.length()) + '-';
    }

    private boolean canTakeEnPassant() {
        final Piece pawn = Piece.fromPieceTypeAndSide(PieceType.PAWN, sideToMove);
        final int pawnY = enPassantTarget.y + (sideToMove == Side.WHITE ? -1 : 1);
        for (final int pawnX : new int[]{enPassantTarget.x - 1, enPassantTarget.x + 1}) {
            if (pawnX >= 0 && pawnX < 8 && pawnY >= 0 && pawnY < 8
                    && boardData.getPiece(Square.fromCoordinates(pawnX, pawnY)) == pawn) {
                return true;
            }
        }
        return false;
    }

    private void updateHistory() {
        fen2Repetitions.merge(getRepetitionKey(), 1, Integer::sum);
    }
}
