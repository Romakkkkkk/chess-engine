
package com.axiomchess.core;

public final class Bitboards {
    public static final long FILE_A = 0x0101010101010101L;
    public static final long FILE_H = FILE_A << 7;
    public static final long RANK_1 = 0xFFL;
    public static final long RANK_8 = RANK_1 << 56;

    public static long north(long b) {
        return (b << 8) & ~0L;
    }

    public static long south(long b) {
        return (b >>> 8);
    }

    public static long east(long b) {
        return (b << 1) & ~FILE_A;
    }

    public static long west(long b) {
        return (b >>> 1) & ~FILE_H;
    }

    public static long ne(long b) {
        return north(east(b));
    }

    public static long nw(long b) {
        return north(west(b));
    }

    public static long se(long b) {
        return south(east(b));
    }

    public static long sw(long b) {
        return south(west(b));
    }
}