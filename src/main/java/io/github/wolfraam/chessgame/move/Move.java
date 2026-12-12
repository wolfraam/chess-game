package io.github.wolfraam.chessgame.move;

import io.github.wolfraam.chessgame.board.PieceType;
import io.github.wolfraam.chessgame.board.Square;
import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * A move for a chess player.
 */
public class Move implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;


    private static final String UCI_PROMOTIONS = "nbrq";
    private static final PieceType[] UCI_PROMOTION_TYPES = {PieceType.KNIGHT, PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN};

    /**
     * Parses a move in the notation of the UCI protocol, like "e2e4" or "e7e8q", without a position. The move is
     * not checked against a position, so castling as the king taking its own rook ("e1h1") is not recognised
     * here: use {@code ChessGame.getMove(NotationType.UCI, ...)} for that.
     *
     * @throws IllegalMoveException if the notation is not correct
     */
    public static Move fromUci(final String uci) {
        if (uci == null || uci.length() < 4 || uci.length() > 5) {
            throw new IllegalMoveException("Move " + uci + " is illegal");
        }
        final Square from = Square.fromName(uci.substring(0, 2));
        final Square to = Square.fromName(uci.substring(2, 4));
        PieceType promotion = null;
        if (uci.length() == 5) {
            final int index = UCI_PROMOTIONS.indexOf(Character.toLowerCase(uci.charAt(4)));
            if (index < 0) {
                throw new IllegalMoveException("Move " + uci + " is illegal");
            }
            promotion = UCI_PROMOTION_TYPES[index];
        }
        if (from == null || to == null || from == to) {
            throw new IllegalMoveException("Move " + uci + " is illegal");
        }
        return new Move(from, to, promotion);
    }

    public final Square from;
    public final PieceType promotion;
    public final Square to;

    public Move(final Square from, final Square to) {
        this(from, to, null);
    }

    public Move(final Square from, final Square to, final PieceType promotion) {
        this.from = from;
        this.to = to;
        this.promotion = promotion;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        final Move move = (Move) o;
        return from == move.from && promotion == move.promotion && to == move.to;
    }

    /**
     * @return the move with the ranks of its squares flipped (e2-e4 becomes e7-e5) and the same promotion: the
     * same move in the position with the colours flipped.
     */
    public Move flipRank() {
        return new Move(from.flipRank(), to.flipRank(), promotion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(from, promotion, to);
    }

    /**
     * @return the move in the notation of the UCI protocol, like "e2e4" or "e7e8q".
     */
    public String toUci() {
        final String fromTo = from.name + to.name;
        if (promotion == null) {
            return fromTo;
        }
        return fromTo + UCI_PROMOTIONS.charAt(promotion.ordinal() - PieceType.KNIGHT.ordinal());
    }

    @Override
    public String toString() {
        return from.name + "-" + to.name + (promotion == null ? "" : (" " + promotion.name()));
    }
}
