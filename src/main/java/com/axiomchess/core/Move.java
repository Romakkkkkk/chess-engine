package com.axiomchess.core;

public record Move(int from, int to, int promo, int flags) {
    public static final int QUIET = 0, CAPTURE = 1, KINGSIDE = 2, QUEENSIDE = 4, ENPASSANT = 8, PROMO = 16;

    public static Move of(int from, int to) {
        return new Move(from, to, 0, QUIET);
    }
}