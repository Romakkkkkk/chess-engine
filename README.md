# AxiomChess (Java)
- Pure Java chess engine with bitboards, perft tests (partial), and iterative-deepening alpha-beta.
- CLI to play vs AI.

## Run
```bash
mvn -q -f pom.xml test
mvn -q -f pom.xml exec:java -Dexec.mainClass=com.axiomchess.cli.Main