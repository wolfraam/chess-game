package io.github.wolfraam.chessgame.opening;

import io.github.wolfraam.chessgame.ChessGame;
import io.github.wolfraam.chessgame.notation.NotationType;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * The openings named by the public domain (CC0) data of
 * <a href="https://github.com/lichess-org/chess-openings">lichess-org/chess-openings</a>, looked up by position
 * instead of by the order of the moves, so a game that transposes into an opening gets its name.
 *
 * <p>A position is the small FEN ({@link ChessGame#getFenSmall()}): the pieces and the side to move, without the
 * castling rights, the en passant square and the move counters, which would keep transpositions apart. Of two lines
 * in the data that reach the same position, the first one names it.
 *
 * <p>The book is read the first time it is used, which takes a few hundred milliseconds.
 */
public final class ChessOpeningBook {

    private static final List<String> FILES = List.of("a", "b", "c", "d", "e");

    private static final class Holder {
        private static final ChessOpeningBook INSTANCE = new ChessOpeningBook(readLines(
                file -> ChessOpeningBook.class.getResourceAsStream("/io/github/wolfraam/chessgame/opening/" + file + ".tsv")));
    }

    public static ChessOpeningBook getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * @return the lines of the files of the book, without their header
     */
    static List<String> readLines(final Function<String, InputStream> file2InputStream) {
        final List<String> lines = new ArrayList<>();
        for (final String file : FILES) {
            try (final InputStream inputStream = file2InputStream.apply(file)) {
                final List<String> fileLines = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
                lines.addAll(fileLines.subList(1, fileLines.size()));
            } catch (final IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return lines;
    }

    private final Set<String> bookFenSmalls = new HashSet<>();
    private final Map<String, ChessOpening> fenSmall2ChessOpening = new HashMap<>();

    /**
     * @param lines the openings, a line each: the ECO code, the name and the moves in PGN, separated by tabs
     */
    ChessOpeningBook(final List<String> lines) {
        for (final String line : lines) {
            final String[] fields = line.split("\t");
            final ChessGame chessGame = new ChessGame();
            bookFenSmalls.add(chessGame.getFenSmall());
            for (final String token : fields[2].split(" ")) {
                if (!token.endsWith(".")) {
                    chessGame.playMove(NotationType.SAN, token);
                    bookFenSmalls.add(chessGame.getFenSmall());
                }
            }
            fenSmall2ChessOpening.putIfAbsent(chessGame.getFenSmall(), new ChessOpening(fields[0], fields[1], false));
        }
    }

    /**
     * @return the opening that names the current position of the game, or null when it has no name of its own. The
     * moves that led to it do not matter.
     */
    public ChessOpening getChessOpening(final ChessGame position) {
        return getChessOpening(position.getFenSmall());
    }

    /**
     * @param fenSmall a position as {@link ChessGame#getFenSmall()} writes it
     * @return the opening that names the position, or null when it has no name of its own
     */
    public ChessOpening getChessOpening(final String fenSmall) {
        return fenSmall2ChessOpening.get(fenSmall);
    }

    /**
     * @param fenSmall a position as {@link ChessGame#getFenSmall()} writes it
     * @return whether the position is on one of the lines of the book, named or not
     */
    public boolean isInBook(final String fenSmall) {
        return bookFenSmalls.contains(fenSmall);
    }

    /**
     * The opening of a game after its first moves, see {@link ChessGame#getChessOpening(int)}.
     *
     * @param fenSmalls the positions of the game, the initial position first
     * @param ply       the number of moves played
     */
    public ChessOpening getChessOpening(final List<String> fenSmalls, final int ply) {
        ChessOpening chessOpening = null;
        for (int i = 0; i <= ply; i++) {
            final ChessOpening named = fenSmall2ChessOpening.get(fenSmalls.get(i));
            if (named != null) {
                chessOpening = named;
            }
        }
        if (chessOpening == null) {
            return null;
        }
        for (int i = ply; i < fenSmalls.size(); i++) {
            if (fenSmall2ChessOpening.containsKey(fenSmalls.get(i))) {
                return withEndOfVariation(chessOpening, fenSmalls.get(ply));
            }
        }
        return null;
    }

    /**
     * The opening of a game, see {@link ChessGame#getChessOpening()}.
     *
     * @param fenSmalls the positions of the game, the initial position first
     */
    public ChessOpening getLastChessOpening(final List<String> fenSmalls) {
        for (int i = fenSmalls.size() - 1; i >= 0; i--) {
            final ChessOpening named = fenSmall2ChessOpening.get(fenSmalls.get(i));
            if (named != null) {
                return withEndOfVariation(named, fenSmalls.getLast());
            }
        }
        return null;
    }

    private ChessOpening withEndOfVariation(final ChessOpening chessOpening, final String fenSmall) {
        return new ChessOpening(chessOpening.getEco(), chessOpening.getName(), !isInBook(fenSmall));
    }
}
