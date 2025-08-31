package com.axiomchess.core;

import java.util.*;

public final class MoveGen {

    // ----- constants -----
    private static final long FILE_A = 0x0101010101010101L;
    private static final long FILE_H = FILE_A << 7;

    // Knight deltas
    private static final int[] KNIGHT_DELTAS = { 17, 15, 10, 6, -6, -10, -15, -17 };
    // King deltas
    private static final int[] KING_DELTAS = { -9, -8, -7, -1, +1, +7, +8, +9 };
    // Bishop rays
    private static final int[] BISHOP_DIRS = { -9, -7, +7, +9 };
    // Rook rays
    private static final int[] ROOK_DIRS = { -8, -1, +1, +8 };
    // Queen rays
    private static final int[] QUEEN_DIRS = { -9, -8, -7, -1, +1, +7, +8, +9 };

    // ===== PUBLIC API =====

    /** Generate PSEUDO-LEGAL moves (no self-check filtering). */
    public static List<Move> pseudoLegal(Board b) {
        List<Move> ms = new ArrayList<>();
        long occ = b.occ();
        boolean white = b.whiteToMove;
        long friends = white ? b.whiteOcc() : b.blackOcc();
        long enemies = white ? b.blackOcc() : b.whiteOcc();

        // --- PAWNS ---
        if (white) {
            long one = (b.WP << 8) & ~occ;
            addShifts(ms, one, -8, false, b, white);

            long capsL = ((b.WP & ~FILE_A) << 7) & enemies; // up-left
            addCaptures(ms, capsL, -7, b, white);
            long capsR = ((b.WP & ~FILE_H) << 9) & enemies; // up-right
            addCaptures(ms, capsR, -9, b, white);
        } else {
            long one = (b.BP >>> 8) & ~occ;
            addShifts(ms, one, +8, false, b, white);

            long capsL = ((b.BP & ~FILE_A) >>> 9) & enemies; // down-left (black POV)
            addCaptures(ms, capsL, +9, b, white);
            long capsR = ((b.BP & ~FILE_H) >>> 7) & enemies; // down-right
            addCaptures(ms, capsR, +7, b, white);
        }

        // --- KNIGHTS ---
        long knights = white ? b.WN : b.BN;
        while (knights != 0) {
            int from = Long.numberOfTrailingZeros(knights);
            knights &= knights - 1;
            for (int s : KNIGHT_DELTAS) {
                int to = from + s;
                if (to < 0 || to > 63)
                    continue;
                if (!knightSameBoard(from, to))
                    continue;
                long toMask = 1L << to;
                if ((friends & toMask) != 0)
                    continue;
                if (hitsEnemyKing(b, white, toMask))
                    continue; // no king captures
                int flag = ((enemies & toMask) != 0) ? Move.CAPTURE : Move.QUIET;
                ms.add(new Move(from, to, 0, flag));
            }
        }

        // --- SLIDERS ---
        long bishops = white ? b.WB : b.BB;
        long rooks = white ? b.WR : b.BR;
        long queens = white ? b.WQ : b.BQ;

        // NOTE: pass 'b' into slide(...)
        slide(ms, bishops, friends, enemies, b, white, BISHOP_DIRS);
        slide(ms, rooks, friends, enemies, b, white, ROOK_DIRS);
        slide(ms, queens, friends, enemies, b, white, QUEEN_DIRS);

        // --- KING (one step) ---
        long king = white ? b.WK : b.BK;
        if (king != 0) {
            int from = Long.numberOfTrailingZeros(king);
            for (int d : KING_DELTAS) {
                int to = from + d;
                if (to < 0 || to > 63)
                    continue;
                if (!sameFileRankDiag(from, to, d))
                    continue; // wrap guard
                long toMask = 1L << to;
                if ((friends & toMask) != 0)
                    continue;
                if (hitsEnemyKing(b, white, toMask))
                    continue; // no king captures
                int flag = ((enemies & toMask) != 0) ? Move.CAPTURE : Move.QUIET;
                ms.add(new Move(from, to, 0, flag));
            }
            // (Castling omitted)
        }

        return ms;
    }

    /**
     * Generate fully LEGAL moves (filters out moves that leave own king in check).
     */
    public static List<Move> legal(Board b) {
        List<Move> out = new ArrayList<>();
        boolean moverIsWhite = b.whiteToMove;
        for (Move m : pseudoLegal(b)) {
            Board b2 = b.makeMove(m);
            if (!isInCheck(b2, moverIsWhite)) {
                out.add(m);
            }
        }
        return out;
    }

    /** Is the given side's king in check in this position? */
    public static boolean isInCheck(Board b, boolean whiteKing) {
        long kBB = whiteKing ? b.WK : b.BK;
        if (kBB == 0)
            return true; // king missing -> illegal / treat as in check
        int kSq = Long.numberOfTrailingZeros(kBB);
        return isSquareAttacked(b, kSq, !whiteKing);
    }

    /** Is square `sq` attacked by side `byWhite`? */
    public static boolean isSquareAttacked(Board b, int sq, boolean byWhite) {
        long targetMask = 1L << sq;

        // --- Pawn attacks ---
        if (byWhite) {
            long pawnAtt = ((b.WP << 7) & ~FILE_H) | ((b.WP << 9) & ~FILE_A);
            if ((pawnAtt & targetMask) != 0)
                return true;
        } else {
            long pawnAtt = ((b.BP >>> 7) & ~FILE_A) | ((b.BP >>> 9) & ~FILE_H);
            if ((pawnAtt & targetMask) != 0)
                return true;
        }

        // --- Knight attacks ---
        long knights = byWhite ? b.WN : b.BN;
        if (knights != 0) {
            for (int d : KNIGHT_DELTAS) {
                int from = sq + d;
                if (from < 0 || from > 63)
                    continue;
                if (!knightSameBoard(from, sq))
                    continue;
                if (((knights >>> from) & 1L) != 0)
                    return true;
            }
        }

        // --- King attacks (adjacent) ---
        long k = byWhite ? b.WK : b.BK;
        if (k != 0) {
            int from = Long.numberOfTrailingZeros(k);
            for (int d : KING_DELTAS) {
                int to = from + d;
                if (to < 0 || to > 63)
                    continue;
                if (!sameFileRankDiag(from, to, d))
                    continue;
                if (to == sq)
                    return true;
            }
        }

        long occ = b.occ();

        // --- Sliding attacks: bishops/queens on diagonals ---
        long bishopLike = (byWhite ? b.WB : b.BB) | (byWhite ? b.WQ : b.BQ);
        if (bishopLike != 0) {
            if (rayHitsPiece(occ, bishopLike, sq, -9) ||
                    rayHitsPiece(occ, bishopLike, sq, -7) ||
                    rayHitsPiece(occ, bishopLike, sq, +7) ||
                    rayHitsPiece(occ, bishopLike, sq, +9)) {
                return true;
            }
        }

        // --- Sliding attacks: rooks/queens on ranks/files ---
        long rookLike = (byWhite ? b.WR : b.BR) | (byWhite ? b.WQ : b.BQ);
        if (rookLike != 0) {
            if (rayHitsPiece(occ, rookLike, sq, -8) ||
                    rayHitsPiece(occ, rookLike, sq, -1) ||
                    rayHitsPiece(occ, rookLike, sq, +1) ||
                    rayHitsPiece(occ, rookLike, sq, +8)) {
                return true;
            }
        }

        return false;
    }

    // ===== INTERNAL HELPERS =====

    /** Prevent generating moves that "capture" the enemy king. */
    private static boolean hitsEnemyKing(Board b, boolean whiteMover, long toMask) {
        long enemyKing = whiteMover ? b.BK : b.WK;
        return (enemyKing & toMask) != 0;
    }

    private static void addShifts(List<Move> ms, long bitset, int deltaFromTo, boolean capture, Board b,
            boolean whiteMover) {
        while (bitset != 0) {
            int to = Long.numberOfTrailingZeros(bitset);
            int from = to + deltaFromTo;
            long toMask = 1L << to;
            if (!capture || !hitsEnemyKing(b, whiteMover, toMask)) {
                ms.add(new Move(from, to, 0, capture ? Move.CAPTURE : Move.QUIET));
            }
            bitset &= bitset - 1;
        }
    }

    private static void addCaptures(List<Move> ms, long bitset, int deltaFromTo, Board b, boolean whiteMover) {
        addShifts(ms, bitset, deltaFromTo, true, b, whiteMover);
    }

    // CHANGED: added Board b parameter
    private static void slide(List<Move> ms, long pieces, long friends, long enemies, Board b, boolean whiteMover,
            int... dirs) {
        while (pieces != 0) {
            int from = Long.numberOfTrailingZeros(pieces);
            pieces &= pieces - 1;

            for (int d : dirs) {
                int cur = from;
                while (true) {
                    int to = cur + d;
                    if (to < 0 || to > 63)
                        break;
                    if (!slideNoWrap(cur, to, d))
                        break;
                    long toMask = 1L << to;
                    if ((friends & toMask) != 0)
                        break; // blocked by own
                    if (hitsEnemyKing(b, whiteMover, toMask))
                        break; // do not generate king-captures
                    int flag = ((enemies & toMask) != 0) ? Move.CAPTURE : Move.QUIET;
                    ms.add(new Move(from, to, 0, flag));
                    if ((enemies & toMask) != 0)
                        break; // stop after capture
                    cur = to;
                }
            }
        }
    }

    // Knight wrap check
    private static boolean knightSameBoard(int from, int to) {
        int fr = from / 8, ff = from % 8;
        int tr = to / 8, tf = to % 8;
        int dr = Math.abs(tr - fr), df = Math.abs(tf - ff);
        return (dr == 2 && df == 1) || (dr == 1 && df == 2);
    }

    // Prevent wrapping for king/slider one-step checks
    private static boolean sameFileRankDiag(int from, int to, int d) {
        int ff = from % 8, tf = to % 8;
        int fr = from / 8, tr = to / 8;
        int df = Math.abs(tf - ff), dr = Math.abs(tr - fr);
        if (d == -1 || d == +1)
            return dr == 0 && df == 1; // same rank
        if (d == -8 || d == +8)
            return df == 0 && dr == 1; // same file
        return df == 1 && dr == 1; // diagonals
    }

    private static boolean slideNoWrap(int from, int to, int d) {
        int ff = from % 8, tf = to % 8;
        int fr = from / 8, tr = to / 8;
        if (d == -1 || d == +1)
            return fr == tr; // same rank
        if (d == -8 || d == +8)
            return ff == tf; // same file
        return Math.abs(tf - ff) == Math.abs(tr - fr); // diagonals
    }

    /**
     * Walk a ray from `sq` by step `d` until blocked; return true iff the first
     * piece
     * encountered belongs to `rayPieces` (e.g., bishop/queen for diagonals).
     */
    private static boolean rayHitsPiece(long occ, long rayPieces, int sq, int d) {
        int cur = sq;
        while (true) {
            int to = cur + d;
            if (to < 0 || to > 63)
                return false;
            if (!slideNoWrap(cur, to, d))
                return false;
            long m = 1L << to;
            if ((occ & m) != 0) {
                return (rayPieces & m) != 0;
            }
            cur = to;
        }
    }
}
