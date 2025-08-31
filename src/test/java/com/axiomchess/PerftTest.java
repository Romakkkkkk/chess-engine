package com.axiomchess;

import com.axiomchess.core.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PerftTest {
@Test void openingsPerftPawnsAndKnightsOnly(){
Board b = Board.fromFEN("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1");
int moves = MoveGen.pseudoLegal(b).size();
assertTrue(moves > 0);
}
}