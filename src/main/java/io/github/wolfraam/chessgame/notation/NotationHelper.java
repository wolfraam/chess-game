package io.github.wolfraam.chessgame.notation;

import io.github.wolfraam.chessgame.board.Board;
import io.github.wolfraam.chessgame.board.Piece;
import io.github.wolfraam.chessgame.board.PieceType;
import io.github.wolfraam.chessgame.board.Square;
import io.github.wolfraam.chessgame.move.IllegalMoveException;
import io.github.wolfraam.chessgame.move.KingState;
import io.github.wolfraam.chessgame.move.Move;
import io.github.wolfraam.chessgame.move.MoveHelper;
import io.github.wolfraam.chessgame.move.castle.CastleMoveType;
import io.github.wolfraam.chessgame.move.castle.CastleType;
import io.github.wolfraam.chessgame.notation.lan.LanParser;
import io.github.wolfraam.chessgame.notation.san.SanParser;
import java.util.HashSet;
import java.util.Set;

/**
 * Parses or formats a move in a notation type.
 */
public class NotationHelper {

    private static final NotationMapping NOTATION_MAPPING_FAN = new NotationMapping("♚", "♛", "♜", "♝", "♞");

    public Move getMove(final NotationMapping notationMapping, final Board board, final NotationType notationType, final String moveString) {
        return switch (notationType) {
            case SAN -> new SanParser().convertToMove(board, notationMapping, moveString);
            case UCI -> getUciMove(board, moveString);
            case LAN -> new LanParser().convertToMove(board, notationMapping, moveString);
            case FAN -> new SanParser().convertToMove(board, NOTATION_MAPPING_FAN, moveString);
        };
    }

    public String getMoveNotation(final NotationMapping notationMapping, final Board board, final NotationType notationType, final Move move) {
        if (!new MoveHelper(board).isLegalMove(move)) {
            throw new IllegalMoveException("Move " + move + " is illegal");
        }

        return switch (notationType) {
            case SAN -> getSanNotation(board, notationMapping, move);
            case UCI -> getUciNotation(move);
            case LAN -> getLanNotation(board, notationMapping, move);
            case FAN -> getSanNotation(board, NOTATION_MAPPING_FAN, move);
        };

    }

    /**
     * Parses a UCI move and checks it against the board. Castling written as the king taking its own rook, as
     * Lichess and engines in Chess960 mode do ("e1h1"), is read as castling.
     * Without a board the move is only parsed.
     */
    private Move getUciMove(final Board board, final String moveString) {
        final Move move = Move.fromUci(moveString);
        if (board == null) {
            return move;
        }
        final Move castleMove = getKingTakesOwnRookCastleMove(board, move);
        final Move legalMove = castleMove != null ? castleMove : move;
        if (!new MoveHelper(board).isLegalMove(legalMove)) {
            throw new IllegalMoveException("Move " + moveString + " is illegal");
        }
        return legalMove;
    }

    private Move getKingTakesOwnRookCastleMove(final Board board, final Move move) {
        final Piece piece = board.getPiece(move.from);
        final Piece target = board.getPiece(move.to);
        if (piece != null && piece.pieceType == PieceType.KING && move.promotion == null
                && target != null && target.pieceType == PieceType.ROOK && target.side == piece.side) {
            for (final CastleMoveType castleMoveType : CastleMoveType.values()) {
                if (castleMoveType.side == piece.side && castleMoveType.rookFrom == move.to && board.canCastle(castleMoveType)) {
                    final Square kingTo = Square.fromCoordinates(castleMoveType.castleType == CastleType.KING_SIDE ? 6 : 2, move.from.y);
                    return new Move(move.from, kingTo);
                }
            }
        }
        return null;
    }

    private void appendKingState(final Board board, final Move move, final StringBuilder stringBuilder) {
        final KingState kingState = new MoveHelper(board).getKingStateAfterMove(board.getSideToMove().flip(), move, true);
        if (kingState == KingState.CHECK) {
            stringBuilder.append('+');
        } else if (kingState == KingState.MATE) {
            stringBuilder.append('#');
        }
    }


    private boolean disambiguatesToOneMoveByFile(final Set<Move> legalMoves, final Square from) {
        final Set<Move> moves = new HashSet<>(legalMoves);
        moves.removeIf(move -> move.from.name.charAt(0) != from.name.charAt(0));
        return moves.size() == 1;
    }

    private boolean disambiguatesToOneMoveByRow(final Set<Move> legalMoves, final Square from) {
        final Set<Move> moves = new HashSet<>(legalMoves);
        moves.removeIf(move -> move.from.name.charAt(1) != from.name.charAt(1));
        return moves.size() == 1;
    }

    private String getLanNotation(final Board board, final NotationMapping notationMapping, final Move move) {
        final Piece piece = board.getPiece(move.from);
        final StringBuilder stringBuilder = new StringBuilder();
        final CastleMoveType castleMoveType = CastleMoveType.determine(move.from, move.to, piece);
        if (castleMoveType != null) {
            stringBuilder.append(castleMoveType.castleType.notation);
        } else {
            boolean isCapture = board.getPiece(move.to) != null;
            if (!isCapture && board.isEnPassant(move.from, move.to)) {
                // En passant
                isCapture = true;
            }

            stringBuilder.append(notationMapping.getNotation(piece.pieceType));
            stringBuilder.append(move.from.name);

            if (isCapture) {
                stringBuilder.append('x');
            } else {
                stringBuilder.append('-');
            }

            stringBuilder.append(move.to.name);

            if (move.promotion != null) {
                stringBuilder.append('=');
                stringBuilder.append(notationMapping.getNotation(move.promotion));
            }
        }

        appendKingState(board, move, stringBuilder);
        return stringBuilder.toString();
    }

    private String getSanNotation(final Board board, final NotationMapping notationMapping, final Move move) {
        final Piece piece = board.getPiece(move.from);
        final Set<Move> legalMoves = new MoveHelper(board).getLegalMoves(piece, move.to);
        final StringBuilder stringBuilder = new StringBuilder();

        final CastleMoveType castleMoveType = CastleMoveType.determine(move.from, move.to, piece);
        if (castleMoveType != null) {
            stringBuilder.append(castleMoveType.castleType.notation);
        } else {
            boolean isCapture = board.getPiece(move.to) != null;
            if (!isCapture && board.isEnPassant(move.from, move.to)) {
                // En passant
                isCapture = true;
            }

            if (piece.pieceType != PieceType.PAWN) {
                stringBuilder.append(notationMapping.getNotation(piece.pieceType));

                if (1 < legalMoves.size()) {
                    if (disambiguatesToOneMoveByFile(legalMoves, move.from)) {
                        stringBuilder.append(move.from.name.charAt(0));
                    } else if (disambiguatesToOneMoveByRow(legalMoves, move.from)) {
                        stringBuilder.append(move.from.name.charAt(1));
                    } else {
                        stringBuilder.append(move.from.name);
                    }
                }
            } else {
                if (isCapture) {
                    stringBuilder.append(move.from.name.charAt(0));
                }
            }

            if (isCapture) {
                stringBuilder.append('x');
            }

            stringBuilder.append(move.to.name);

            if (move.promotion != null) {
                stringBuilder.append('=');
                stringBuilder.append(notationMapping.getNotation(move.promotion));
            }
        }

        appendKingState(board, move, stringBuilder);
        return stringBuilder.toString();
    }

    private String getUciNotation(final Move move) {
        return move.toUci();
    }
}
