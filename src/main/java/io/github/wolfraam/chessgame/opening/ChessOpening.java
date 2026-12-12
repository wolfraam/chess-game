package io.github.wolfraam.chessgame.opening;

import java.io.Serial;
import java.io.Serializable;

/**
 * A Chess Opening, as named by the Lichess opening data: an ECO code and a name like
 * "Sicilian Defense: Najdorf Variation".
 */
public class ChessOpening implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String eco;
    private final boolean endOfVariation;
    private final String name;

    public ChessOpening(final String eco, final String name, final boolean endOfVariation) {
        this.eco = eco;
        this.name = name;
        this.endOfVariation = endOfVariation;
    }

    public String getEco() {
        return eco;
    }

    /**
     * @return the part of the name before the colon: "Sicilian Defense" for "Sicilian Defense: Najdorf Variation"
     */
    public String getFamily() {
        final int colon = name.indexOf(':');
        return colon < 0 ? name : name.substring(0, colon).trim();
    }

    /**
     * @return the name with the ECO code: "Sicilian Defense: Najdorf Variation (B90)"
     */
    public String getFullName() {
        return name + " (" + eco + ")";
    }

    /**
     * @return the name: "Sicilian Defense: Najdorf Variation"
     */
    public String getName() {
        return name;
    }

    /**
     * @return the part of the name after the colon: "Najdorf Variation" for "Sicilian Defense: Najdorf Variation", or
     * null when the name has no colon
     */
    public String getVariation() {
        final int colon = name.indexOf(':');
        return colon < 0 ? null : name.substring(colon + 1).trim();
    }

    /**
     * @return whether the position this opening was found for is not in the opening book: the game has left the
     * known lines (it may still transpose back into them).
     */
    public boolean isEndOfVariation() {
        return endOfVariation;
    }

    @Override
    public String toString() {
        return getFullName();
    }
}
