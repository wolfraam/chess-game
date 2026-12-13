package io.github.wolfraam.chessgame.notation.san;

import io.github.wolfraam.chessgame.board.Board;
import io.github.wolfraam.chessgame.board.Piece;
import io.github.wolfraam.chessgame.board.PieceType;
import io.github.wolfraam.chessgame.board.Side;
import io.github.wolfraam.chessgame.board.Square;
import io.github.wolfraam.chessgame.move.IllegalMoveException;
import io.github.wolfraam.chessgame.move.Move;
import io.github.wolfraam.chessgame.move.MoveHelper;
import io.github.wolfraam.chessgame.move.castle.CastleMoveType;
import io.github.wolfraam.chessgame.notation.NotationMapping;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses SAN moves.
 */
public class SanParser {
    private static final Pattern SAN_PATTERN = Pattern.compile("([a-h])?([1-8])?(x)?([a-h][1-8])");

    public Move convertToMove(final Board board, final NotationMapping notationMapping, final String moveNotation) {
        final SanParseResult sanParseResult = parse(notationMapping, moveNotation);

        final Square targetSquare;
        if (sanParseResult.isKingSideCastle) {
            targetSquare = board.getSideToMove() == Side.WHITE ? Square.G1 : Square.G8;
        } else if (sanParseResult.isQueenSideCastle) {
            targetSquare = board.getSideToMove() == Side.WHITE ? Square.C1 : Square.C8;
        } else {
            targetSquare = sanParseResult.targetSquare;
        }

        final Piece piece = Piece.fromPieceTypeAndSide(sanParseResult.pieceType, board.getSideToMove());
        final Set<Move> legalMoves = new MoveHelper(board).getLegalMoves(piece, targetSquare);

        if (sanParseResult.isKingSideCastle || sanParseResult.isQueenSideCastle) {
            // "O-O" is only castling, not a king that steps to the same square
            legalMoves.removeIf(move -> CastleMoveType.determine(move.from, move.to, piece) == null);
        }
        if (sanParseResult.pieceType == PieceType.PAWN) {
            // a pawn move without a file before the target square is a push, a capture always has the file
            final String fromFile = sanParseResult.disambiguationFile == null
                    ? targetSquare.file
                    : sanParseResult.disambiguationFile;
            legalMoves.removeIf(move -> !fromFile.equals(move.from.file));
        }
        if (sanParseResult.promotionPiece != null) {
            legalMoves.removeIf(move -> move.promotion != sanParseResult.promotionPiece);
        }
        if (sanParseResult.disambiguationFile != null) {
            legalMoves.removeIf(move -> !sanParseResult.disambiguationFile.equals(move.from.file));
        }
        if (sanParseResult.disambiguationRow != null) {
            legalMoves.removeIf(move -> !sanParseResult.disambiguationRow.equals(move.from.row));
        }

        if (legalMoves.size() != 1) {
            throw illegalMove(moveNotation);
        }
        return legalMoves.iterator().next();
    }

    /**
     * @return the notation of the piece the move starts with, the longest when more match: the Russian king "Кр"
     * starts with the knight "К"
     */
    private String getPieceString(final NotationMapping notationMapping, final String san) {
        String pieceString = null;
        for (final PieceType pieceType : PieceType.NON_PAWNS) {
            final String notation = notationMapping.getNotation(pieceType);
            if (san.startsWith(notation) && (pieceString == null || notation.length() > pieceString.length())) {
                pieceString = notation;
            }
        }
        return pieceString;
    }

    private String getPromotion(final NotationMapping notationMapping, final String san) {
        if (san.contains("=")) {
            for (final PieceType pieceType : PieceType.NON_PAWNS) {
                if (san.endsWith("=" + notationMapping.getNotation(pieceType))) {
                    return notationMapping.getNotation(pieceType);
                }
            }
        }
        return null;
    }

    private SanParseResult parse(final NotationMapping notationMapping, final String originalSan) {
        final SanParseResult sanParseResult = new SanParseResult();
        if (originalSan.length() == 2) {
            sanParseResult.targetSquare = Square.fromName(originalSan);
            if (sanParseResult.targetSquare == null) {
                throw illegalMove(originalSan);
            }
            sanParseResult.pieceType = PieceType.PAWN;
        } else {
            String san = originalSan;
            if (san.endsWith("+") || san.endsWith("#")) {
                san = san.substring(0, san.length() - 1);
            }
            if ("O-O".equals(san)) {
                sanParseResult.pieceType = PieceType.KING;
                sanParseResult.isKingSideCastle = true;
                return sanParseResult;
            }
            if ("O-O-O".equals(san)) {
                sanParseResult.pieceType = PieceType.KING;
                sanParseResult.isQueenSideCastle = true;
                return sanParseResult;
            }

            final String pieceString = getPieceString(notationMapping, san);
            if (pieceString != null) {
                san = san.substring(pieceString.length());
            }
            final String promotion = getPromotion(notationMapping, san);
            if (promotion != null) {
                san = san.substring(0, san.length() - promotion.length() - 1);
            }

            final Matcher matcher = SAN_PATTERN.matcher(san);
            if (!matcher.matches()) {
                throw illegalMove(originalSan);
            }

            sanParseResult.pieceType = pieceString == null ? PieceType.PAWN : notationMapping.getPieceType(pieceString);
            sanParseResult.disambiguationFile = matcher.group(1);
            sanParseResult.disambiguationRow = matcher.group(2);

            final String targetSquareString = matcher.group(4);
            sanParseResult.targetSquare = Square.fromName(targetSquareString);

            if (promotion != null) {
                sanParseResult.promotionPiece = notationMapping.getPieceType(promotion);
            }
        }
        return sanParseResult;
    }

    private static IllegalMoveException illegalMove(final String moveNotation) {
        return new IllegalMoveException("Move " + moveNotation + " is illegal");
    }
}
