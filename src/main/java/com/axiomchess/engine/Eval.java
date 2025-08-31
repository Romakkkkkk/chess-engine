package com.axiomchess.engine;

import com.axiomchess.core.*;

public final class Eval {
    public static int material(Board b) {
        int wp = Long.bitCount(b.WP), wn = Long.bitCount(b.WN), wb = Long.bitCount(b.WB), wr = Long.bitCount(b.WR),
                wq = Long.bitCount(b.WQ);
        int bp = Long.bitCount(b.BP), bn = Long.bitCount(b.BN), bb = Long.bitCount(b.BB), br = Long.bitCount(b.BR),
                bq = Long.bitCount(b.BQ);
        int white = 100 * wp + 320 * wn + 330 * wb + 500 * wr + 900 * wq;
        int black = 100 * bp + 320 * bn + 330 * bb + 500 * br + 900 * bq;
        return white - black;
    }
}