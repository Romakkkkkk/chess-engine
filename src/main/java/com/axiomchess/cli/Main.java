package com.axiomchess.cli;

import com.axiomchess.core.Board;
import com.axiomchess.core.Move;
import com.axiomchess.core.MoveGen;
import com.axiomchess.engine.Search;

import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Board b = Board.fromFEN("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1");
        Scanner sc = new Scanner(System.in);
        System.out.println("AxiomChess — type moves like e2e4, or 'ai' for engine move, 'quit' to exit.");
        printBoard(b);

        while (true) {
            if (announceAndIsTerminal(b))
                break; // terminal before input

            System.out.print((b.whiteToMove ? "White" : "Black") + "> ");
            String in = sc.nextLine().trim();

            if (in.equals("quit"))
                break;

            if (in.equals("ai")) {
                List<Move> legals = MoveGen.legal(b);
                if (legals.isEmpty()) {
                    announceAndIsTerminal(b);
                    break;
                }

                Move best = Search.bestMove(b, 3);
                if (best == null || !containsMove(legals, best))
                    best = legals.get(0);

                System.out.println("AI plays: " + sq(best.from()) + sq(best.to()));
                b = b.makeMove(best);
                if (MoveGen.isInCheck(b, b.whiteToMove))
                    System.out.println("Check!");
                printBoard(b);

                if (announceAndIsTerminal(b))
                    break;
                continue;
            }

            if (in.matches("[a-h][1-8][a-h][1-8]")) {
                int from = Board.algebraicToSq(in.substring(0, 2));
                int to = Board.algebraicToSq(in.substring(2, 4));
                Move userMove = new Move(from, to, 0, 0);

                // CHANGED: handle terminal here instead of “illegal move”
                Board nb = applyIfLegalOrError(b, userMove, /* echoErr */ true);
                if (nb == null)
                    break; // game ended (mate/stalemate)
                b = nb;

                printBoard(b);
                if (announceAndIsTerminal(b))
                    break;
            } else {
                System.out.println("Invalid input. Use e.g. e2e4, 'ai', or 'quit'.");
            }
        }
    }

    /**
     * Checks userMove against LEGAL moves. If none exist, declares mate/stalemate
     * and returns null.
     */
    static Board applyIfLegalOrError(Board b, Move userMove, boolean echoErr) {
        List<Move> legal = MoveGen.legal(b);

        // NEW: if there are no legal moves, end the game right now (mate or stalemate)
        if (legal.isEmpty()) {
            announceAndIsTerminal(b); // prints “Checkmate!” or “Stalemate.”
            return null; // signal caller to end loop
        }

        Move found = findMatching(legal, userMove);
        if (found == null) {
            if (echoErr)
                System.out.println("❌ Illegal move for the current piece/side. Try again.");
            return b;
        }

        Board nb = b.makeMove(found);
        if (MoveGen.isInCheck(nb, nb.whiteToMove))
            System.out.println("Check!");
        return nb;
    }

    /**
     * Print mate/stalemate if the side-to-move has no legal moves. Returns true if
     * terminal.
     */
    static boolean announceAndIsTerminal(Board b) {
        List<Move> legals = MoveGen.legal(b);
        if (!legals.isEmpty())
            return false;
        boolean inCheck = MoveGen.isInCheck(b, b.whiteToMove);
        if (inCheck) {
            String winner = b.whiteToMove ? "Black" : "White";
            System.out.println("Checkmate! " + winner + " wins.");
        } else {
            System.out.println("Stalemate. Draw.");
        }
        return true;
    }

    static Move findMatching(List<Move> moves, Move target) {
        for (Move m : moves) {
            if (m.from() == target.from() && m.to() == target.to())
                return m;
        }
        return null;
    }

    static boolean containsMove(List<Move> moves, Move target) {
        return findMatching(moves, target) != null;
    }

    static void printBoard(Board b) {
        for (int r = 7; r >= 0; r--) {
            StringBuilder line = new StringBuilder((r + 1) + " ");
            for (int f = 0; f < 8; f++) {
                int sq = r * 8 + f;
                long m = 1L << sq;
                String g = "·";
                if ((b.WP & m) != 0)
                    g = "♙";
                else if ((b.WN & m) != 0)
                    g = "♘";
                else if ((b.WB & m) != 0)
                    g = "♗";
                else if ((b.WR & m) != 0)
                    g = "♖";
                else if ((b.WQ & m) != 0)
                    g = "♕";
                else if ((b.WK & m) != 0)
                    g = "♔";
                else if ((b.BP & m) != 0)
                    g = "♟";
                else if ((b.BN & m) != 0)
                    g = "♞";
                else if ((b.BB & m) != 0)
                    g = "♝";
                else if ((b.BR & m) != 0)
                    g = "♜";
                else if ((b.BQ & m) != 0)
                    g = "♛";
                else if ((b.BK & m) != 0)
                    g = "♚";
                line.append(g).append(' ');
            }
            System.out.println(line);
        }
        System.out.println("  a b c d e f g h\n");
    }

    static String sq(int i) {
        return "abcdefgh".charAt(i % 8) + "" + ("12345678".charAt(i / 8));
    }
}
