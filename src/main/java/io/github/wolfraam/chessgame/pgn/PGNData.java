package io.github.wolfraam.chessgame.pgn;

import io.github.wolfraam.chessgame.result.ChessGameResultType;
import java.io.Serial;
import java.io.Serializable;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * PGN data belonging to the ChessGame: the tags and the comments. The comments are stored by the index of the move
 * (the ply, counted from 0) they are written before or after.
 */
public class PGNData implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * The command for the remaining clock time in a comment after a move: "[%clk 0:03:00]".
     */
    public static final String COMMAND_CLOCK = "clk";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final Map<Integer, List<PGNComment>> pgnMove2CommentAfter = new HashMap<>();
    private final Map<Integer, List<PGNComment>> pgnMove2CommentBefore = new HashMap<>();
    private final Map<PGNTag, String> pgnTag2Value = new EnumMap<>(PGNTag.class);

    private static void copyComments(final Map<Integer, List<PGNComment>> from,
                                     final Map<Integer, List<PGNComment>> to,
                                     final int plyCount) {
        for (final Map.Entry<Integer, List<PGNComment>> entry : from.entrySet()) {
            if (entry.getKey() < plyCount) {
                to.put(entry.getKey(), new LinkedList<>(entry.getValue()));
            }
        }
    }

    /**
     * adds the PGN Comments after the move
     */
    public void addPGNCommentAfter(final int moveIndex, final PGNComment pgnComment) {
        pgnMove2CommentAfter.computeIfAbsent(moveIndex, k -> new LinkedList<>()).add(pgnComment);
    }

    /**
     * adds the PGN Comments before the move
     */
    public void addPGNCommentBefore(final int moveIndex, final PGNComment pgnComment) {
        pgnMove2CommentBefore.computeIfAbsent(moveIndex, k -> new LinkedList<>()).add(pgnComment);
    }

    /**
     * Copies the tags and the comments of the other PGN data into this one.
     */
    public void copyFrom(final PGNData pgnData) {
        copyFrom(pgnData, Integer.MAX_VALUE);
    }

    /**
     * Copies the tags, and the comments of the first plies, of the other PGN data into this one.
     *
     * @param plyCount the number of moves of which the comments are copied
     */
    public void copyFrom(final PGNData pgnData, final int plyCount) {
        copyComments(pgnData.pgnMove2CommentAfter, pgnMove2CommentAfter, plyCount);
        copyComments(pgnData.pgnMove2CommentBefore, pgnMove2CommentBefore, plyCount);
        pgnTag2Value.putAll(pgnData.pgnTag2Value);
    }

    /**
     * @return the tags that have a value, a view that can not be changed
     */
    public Set<PGNTag> getAvailablePGNTags() {
        return Collections.unmodifiableSet(pgnTag2Value.keySet());
    }

    /**
     * @return the remaining clock time after the move, from the command "[%clk h:mm:ss]" in a comment after it; null
     * when there is none
     */
    public Duration getClock(final int moveIndex) {
        return PGNComment.parseDuration(getCommand(moveIndex, COMMAND_CLOCK));
    }

    /**
     * @return the value of the command with the name in the comments after the move ("0:03:00" for "[%clk 0:03:00]"),
     * or null when there is none
     */
    public String getCommand(final int moveIndex, final String name) {
        for (final PGNComment pgnComment : getPGNCommentsAfter(moveIndex)) {
            if (!(pgnComment instanceof PGNVariation)) {
                final String value = pgnComment.getCommand(name);
                if (value != null) {
                    return value;
                }
            }
        }
        return null;
    }

    /**
     * @return the tag "Date", or null when it is missing or is not a PGN date
     */
    public PGNDate getDate() {
        return PGNDate.parse(getPGNTagValue(PGNTag.DATE));
    }

    /**
     * @return the PGN Comments after the move
     */
    public List<PGNComment> getPGNCommentsAfter(final int moveIndex) {
        return Collections.unmodifiableList(pgnMove2CommentAfter.getOrDefault(moveIndex, List.of()));
    }

    /**
     * @return the PGN Comments before the move
     */
    public List<PGNComment> getPGNCommentsBefore(final int moveIndex) {
        return Collections.unmodifiableList(pgnMove2CommentBefore.getOrDefault(moveIndex, List.of()));
    }

    /**
     * @return the value of the PGN tag
     */
    public String getPGNTagValue(final PGNTag pgnTag) {
        return pgnTag2Value.get(pgnTag);
    }

    /**
     * @return the tag "Result", null when it is missing, "*" or anything else than the three results.
     */
    public ChessGameResultType getResult() {
        return ChessGameResultType.fromPgn(getPGNTagValue(PGNTag.RESULT));
    }

    /**
     * @return the tag "TimeControl", or null when it is missing or does not hold a single period, see
     * {@link TimeControl#parse}
     */
    public TimeControl getTimeControl() {
        return TimeControl.parse(getPGNTagValue(PGNTag.TIME_CONTROL));
    }

    /**
     * @return the tag "UTCDate", or null when it is missing or is not a PGN date
     */
    public PGNDate getUTCDate() {
        return PGNDate.parse(getPGNTagValue(PGNTag.UTC_DATE));
    }

    /**
     * @return the tag "UTCTime" ("hh:mm:ss"), or null when it is missing or can not be read
     */
    public LocalTime getUTCTime() {
        final String value = getPGNTagValue(PGNTag.UTC_TIME);
        if (value == null) {
            return null;
        }
        final String[] parts = value.trim().split(":");
        if (parts.length != 3) {
            return null;
        }
        try {
            return LocalTime.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        } catch (final NumberFormatException | DateTimeException e) {
            return null;
        }
    }

    /**
     * Sets the remaining clock time after the move, as the command "[%clk h:mm:ss]" in the comment after it. Null
     * removes it.
     */
    public void setClock(final int moveIndex, final Duration clock) {
        setCommand(moveIndex, COMMAND_CLOCK, clock == null ? null : PGNComment.formatDuration(clock));
    }

    /**
     * Sets the command in the first comment after the move, or in a new comment when there is none. A value of null
     * removes the command, and the comment when nothing else is left in it.
     */
    public void setCommand(final int moveIndex, final String name, final String value) {
        final List<PGNComment> comments = pgnMove2CommentAfter.get(moveIndex);
        if (comments != null) {
            for (int i = 0; i < comments.size(); i++) {
                final PGNComment pgnComment = comments.get(i);
                if (!(pgnComment instanceof PGNVariation)) {
                    final PGNComment newComment = pgnComment.withCommand(name, value);
                    if (newComment.getText().isEmpty()) {
                        comments.remove(i);
                    } else {
                        comments.set(i, newComment);
                    }
                    return;
                }
            }
        }
        if (value != null) {
            final List<PGNComment> list = pgnMove2CommentAfter.computeIfAbsent(moveIndex, k -> new LinkedList<>());
            list.add(0, new PGNComment("").withCommand(name, value));
        }
    }

    /**
     * Sets the tag "Date". Null removes it.
     */
    public void setDate(final PGNDate date) {
        setPGNTag(PGNTag.DATE, date == null ? null : date.toString());
    }

    /**
     * Sets the value of the PGN tag. A value of null removes the tag.
     */
    public void setPGNTag(final PGNTag pgnTag, final String value) {
        if (value == null) {
            pgnTag2Value.remove(pgnTag);
        } else {
            pgnTag2Value.put(pgnTag, value);
        }
    }

    /**
     * Sets the tag "Result": "1-0", "0-1", "1/2-1/2", or "*" for null.
     */
    public void setResult(final ChessGameResultType chessGameResultType) {
        setPGNTag(PGNTag.RESULT, ChessGameResultType.toPgn(chessGameResultType));
    }

    /**
     * Sets the tag "TimeControl". Null removes it.
     */
    public void setTimeControl(final TimeControl timeControl) {
        setPGNTag(PGNTag.TIME_CONTROL, timeControl == null ? null : timeControl.toString());
    }

    /**
     * Sets the tag "UTCDate". Null removes it.
     */
    public void setUTCDate(final PGNDate date) {
        setPGNTag(PGNTag.UTC_DATE, date == null ? null : date.toString());
    }

    /**
     * Sets the tag "UTCTime" ("hh:mm:ss"). Null removes it.
     */
    public void setUTCTime(final LocalTime time) {
        setPGNTag(PGNTag.UTC_TIME, time == null ? null : TIME_FORMATTER.format(time));
    }
}
