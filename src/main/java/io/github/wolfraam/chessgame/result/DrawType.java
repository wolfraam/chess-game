package io.github.wolfraam.chessgame.result;

/**
 * Possible reasons for a draw.
 */
public enum DrawType {
    FIFTY_MOVE_RULE,
    INSUFFICIENT_MATERIAL,
    STALE_MATE,
    THREEFOLD_REPETITION,
    /**
     * The side that ran out of time can not be mated by its opponent (FIDE rule 6.9).
     */
    TIMEOUT_VS_INSUFFICIENT_MATERIAL
}
