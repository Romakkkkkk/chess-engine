package com.axiomchess.core;
import java.lang.reflect.Field;
import java.lang.reflect.Method;


import java.util.*;

public final class Board {
    
    // Bitboards for white/black pieces: P,N,B,R,Q,K / p,n,b,r,q,k
    public long WP, WN, WB, WR, WQ, WK, BP, BN, BB, BR, BQ, BK;
    public boolean whiteToMove = true;
    public boolean wkCastle = true, wqCastle = true, bkCastle = true, bqCastle = true;
    public int enPassantSq = -1; // 0..63 or -1
    public int halfmoveClock = 0, fullmove = 1;

    public static Board fromFEN(String fen) {
        Board b = new Board();
        String[] parts = fen.split(" ");
        String[] rows = parts[0].split("/");
        int sq = 56;
        for (String row : rows) {
            int file = 0;
            for (char c : row.toCharArray()) {
                if (Character.isDigit(c)) {
                    file += c - '0';
                } else {
                    int f = file;
                    int r = sq / 8;
                    int idx = r * 8 + f;
                    long mask = 1L << idx;
                    file++;
                    switch (c) {
                        case 'P' -> b.WP |= mask;
                        case 'N' -> b.WN |= mask;
                        case 'B' -> b.WB |= mask;
                        case 'R' -> b.WR |= mask;
                        case 'Q' -> b.WQ |= mask;
                        case 'K' -> b.WK |= mask;
                        case 'p' -> b.BP |= mask;
                        case 'n' -> b.BN |= mask;
                        case 'b' -> b.BB |= mask;
                        case 'r' -> b.BR |= mask;
                        case 'q' -> b.BQ |= mask;
                        case 'k' -> b.BK |= mask;
                    }
                }
            }
            sq -= 8;
        }
        b.whiteToMove = parts[1].equals("w");
        String cast = parts[2];
        b.wkCastle = cast.contains("K");
        b.wqCastle = cast.contains("Q");
        b.bkCastle = cast.contains("k");
        b.bqCastle = cast.contains("q");
        b.enPassantSq = parts[3].equals("-") ? -1 : algebraicToSq(parts[3]);
        b.halfmoveClock = Integer.parseInt(parts[4]);
        b.fullmove = Integer.parseInt(parts[5]);
        return b;
    }

    public long whiteOcc() {
        return WP | WN | WB | WR | WQ | WK;
    }

    public long blackOcc() {
        return BP | BN | BB | BR | BQ | BK;
    }

    public long occ() {
        return whiteOcc() | blackOcc();
    }

    public static int algebraicToSq(String a) {
        int file = a.charAt(0) - 'a';
        int rank = a.charAt(1) - '1';
        return rank * 8 + file;
    }

    public void removeBlackAt(long mask) {
        BP &= ~mask;
        BN &= ~mask;
        BB &= ~mask;
        BR &= ~mask;
        BQ &= ~mask;
        BK &= ~mask;
    }

    public void removeWhiteAt(long mask) {
        WP &= ~mask;
        WN &= ~mask;
        WB &= ~mask;
        WR &= ~mask;
        WQ &= ~mask;
        WK &= ~mask;
    }

    /** Deep copy of the board state. */
    public Board copy() {
        Board n = new Board();
        n.WP = WP; n.WN = WN; n.WB = WB; n.WR = WR; n.WQ = WQ; n.WK = WK;
        n.BP = BP; n.BN = BN; n.BB = BB; n.BR = BR; n.BQ = BQ; n.BK = BK;
        n.whiteToMove = whiteToMove;
        n.wkCastle = wkCastle; n.wqCastle = wqCastle; n.bkCastle = bkCastle; n.bqCastle = bqCastle;
        n.enPassantSq = enPassantSq;
        n.halfmoveClock = halfmoveClock;
        n.fullmove = fullmove;
        return n;
    }
    // ---- helpers to extract Move fields regardless of API (from(), getFrom(), or field) ----
private static int extractFrom(Move m) {
    Integer v = tryCallIntMethod(m, "from");
    if (v != null) return v;
    v = tryCallIntMethod(m, "getFrom");
    if (v != null) return v;
    v = tryGetIntField(m, "from");
    if (v != null) return v;
    v = tryGetIntField(m, "src");   // common alternative
    if (v != null) return v;
    throw new IllegalStateException("Move: cannot read 'from'");
}

private static int extractTo(Move m) {
    Integer v = tryCallIntMethod(m, "to");
    if (v != null) return v;
    v = tryCallIntMethod(m, "getTo");
    if (v != null) return v;
    v = tryGetIntField(m, "to");
    if (v != null) return v;
    v = tryGetIntField(m, "dst");   // common alternative
    if (v != null) return v;
    throw new IllegalStateException("Move: cannot read 'to'");
}

private static Integer tryCallIntMethod(Move m, String name) {
    try {
        Method meth = m.getClass().getMethod(name);
        Object res = meth.invoke(m);
        if (res instanceof Integer) return (Integer) res;
        if (res != null) return ((Number) res).intValue();
    } catch (Exception ignored) {}
    return null;
}

private static Integer tryGetIntField(Move m, String name) {
    try {
        Field f = m.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.getInt(m);
    } catch (Exception ignored) {}
    return null;
}


    // ---------- NEW: minimal makeMove (quiet/capture only; no ep/promo/castling execution) ----------
public Board makeMove(Move m) {
    Board nb = this.copy();

    // --- extract from/to regardless of Move API shape ---
    int from = extractFrom(m);
    int to   = extractTo(m);

    long fromMask = 1L << from;
    long toMask   = 1L << to;

    boolean white = nb.whiteToMove;

    // clear EP (not using doubles/EP yet)
    nb.enPassantSq = -1;

    // Determine capture by occupancy (don’t rely on m.flags)
    long enemyOccBefore = white ? nb.blackOcc() : nb.whiteOcc();
    boolean isCapture = (enemyOccBefore & toMask) != 0;

    // 0) Remove captured piece if any
    if (isCapture) {
        if (white) nb.removeBlackAt(toMask);
        else       nb.removeWhiteAt(toMask);
        nb.halfmoveClock = 0; // capture resets halfmove clock
    }

    // 1) Move the moving piece (detect by 'fromMask')
    boolean movedPawn = false;
    if (white) {
        if ((nb.WP & fromMask) != 0) { nb.WP ^= fromMask; nb.WP |= toMask; movedPawn = true; }
        else if ((nb.WN & fromMask) != 0) { nb.WN ^= fromMask; nb.WN |= toMask; }
        else if ((nb.WB & fromMask) != 0) { nb.WB ^= fromMask; nb.WB |= toMask; }
        else if ((nb.WR & fromMask) != 0) { nb.WR ^= fromMask; nb.WR |= toMask; }
        else if ((nb.WQ & fromMask) != 0) { nb.WQ ^= fromMask; nb.WQ |= toMask; }
        else if ((nb.WK & fromMask) != 0) { nb.WK ^= fromMask; nb.WK |= toMask; }
        else throw new IllegalStateException("No white piece on from-square " + from);
    } else {
        if ((nb.BP & fromMask) != 0) { nb.BP ^= fromMask; nb.BP |= toMask; movedPawn = true; }
        else if ((nb.BN & fromMask) != 0) { nb.BN ^= fromMask; nb.BN |= toMask; }
        else if ((nb.BB & fromMask) != 0) { nb.BB ^= fromMask; nb.BB |= toMask; }
        else if ((nb.BR & fromMask) != 0) { nb.BR ^= fromMask; nb.BR |= toMask; }
        else if ((nb.BQ & fromMask) != 0) { nb.BQ ^= fromMask; nb.BQ |= toMask; }
        else if ((nb.BK & fromMask) != 0) { nb.BK ^= fromMask; nb.BK |= toMask; }
        else throw new IllegalStateException("No black piece on from-square " + from);
    }

    // 2) Halfmove clock (pawn move resets; otherwise +1 if no capture)
    if (movedPawn) nb.halfmoveClock = 0;
    else if (!isCapture) nb.halfmoveClock++;

    // 3) Update castling rights when king/rooks move or corner rooks are captured/moved
    // (a1=0, h1=7, e1=4, a8=56, h8=63, e8=60)
    if (from == 4 || to == 4) { nb.wkCastle = false; nb.wqCastle = false; } // white king moved/landed on e1
    if (from == 60 || to == 60) { nb.bkCastle = false; nb.bqCastle = false; } // black king moved/landed on e8
    if (from == 7 || to == 7) nb.wkCastle = false;   // h1 rook moved/captured
    if (from == 0 || to == 0) nb.wqCastle = false;   // a1 rook moved/captured
    if (from == 63 || to == 63) nb.bkCastle = false; // h8 rook moved/captured
    if (from == 56 || to == 56) nb.bqCastle = false; // a8 rook moved/captured

    // 4) Toggle side and fullmove count
    nb.whiteToMove = !white;
    if (!white) nb.fullmove++; // increment after Black's move completes

    return nb;
}

}
