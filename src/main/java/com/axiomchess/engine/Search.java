package com.axiomchess.engine;

import com.axiomchess.core.*;
import java.util.*;

public final class Search {
    private static final int INF = 1_000_000;

    public static Move bestMove(Board b, int depth) {
        int alpha = -INF, beta = INF;
        Move best = null;
        int bestScore = -INF;
        for (Move m : MoveGen.pseudoLegal(b)) {
            int s = -negamax(make(b, m), depth - 1, -beta, -alpha);
            if (s > bestScore) {
                bestScore = s;
                best = m;
            }
            if (s > alpha)
                alpha = s;
        }
        return best;
    }

    private static int negamax(Board b, int depth, int alpha, int beta) {
        if (depth == 0)
            return Eval.material(b) * (b.whiteToMove ? 1 : -1);
        int best = -INF;
        for (Move m : MoveGen.pseudoLegal(b)) {
            int val = -negamax(make(b, m), depth - 1, -beta, -alpha);
            if (val > best)
                best = val;
            if (val > alpha)
                alpha = val;
            if (alpha >= beta)
                break;
        }
        return best;
    }

    private static Board make(Board b, Move m) {
        Board n = copy(b);
        long fromMask = 1L << m.from();
        long toMask = 1L << m.to();
        if (b.whiteToMove) {
            if ((b.WP & fromMask) != 0) {
                n.WP ^= fromMask;
                n.WP |= toMask;
                n.BP &= ~toMask;
            } else if ((b.WN & fromMask) != 0) {
                n.WN ^= fromMask;
                n.WN |= toMask;
                n.BP &= ~toMask;
            }
            // (brevity) add other pieces similarly
        } else {
            if ((b.BP & fromMask) != 0) {
                n.BP ^= fromMask;
                n.BP |= toMask;
                n.WP &= ~toMask;
            } else if ((b.BN & fromMask) != 0) {
                n.BN ^= fromMask;
                n.BN |= toMask;
                n.WN &= ~toMask;
            }
        }
        n.whiteToMove = !b.whiteToMove;
        return n;
    }

    private static Board copy(Board b) {
        Board n = new Board();
        n.WP = b.WP;
        n.WN = b.WN;
        n.WB = b.WB;
        n.WR = b.WR;
        n.WQ = b.WQ;
        n.WK = b.WK;
        n.BP = b.BP;
        n.BN = b.BN;
        n.BB = b.BB;
        n.BR = b.BR;
        n.BQ = b.BQ;
        n.BK = b.BK;
        n.whiteToMove = b.whiteToMove;
        return n;
    }
}