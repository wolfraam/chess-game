chess-game - A Chess Java Library
===
![LINE](https://img.shields.io/badge/line--coverage-99.69%25-brightgreen.svg)
![BRANCH](https://img.shields.io/badge/branch--coverage-96.72%25-brightgreen.svg)
![COMPLEXITY](https://img.shields.io/badge/complexity-2.83-brightgreen.svg)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

chess-game is a Java chess library without dependencies. It can:

- generate the legal moves of a position, and play and validate moves
- determine check, checkmate, stalemate, draws (repetition, 50 moves, insufficient material), and the result when a
  side runs out of time
- read and write positions in FEN notation, compose positions from pieces and check that they are legal
- flip the colours of a game
- write the moves of a game in SAN, FAN, LAN and UCI notation, in 10 languages, with move numbers
- parse moves in SAN, FAN, LAN and UCI notation, in those same languages
- determine the chess opening of a game or a position, transpositions included
- import and export games in PGN notation, with comments, variations, dates, time controls and clock times

## Contents
- [Installation](#installation)
- [Quick start](#quick-start)
- [Usage](#usage): [moves](#playing-moves) · [board](#board-info) · [positions](#positions) ·
  [flipping](#flipping-colours) · [move numbers](#move-numbers) · [results](#game-result) ·
  [notation](#move-notation) · [openings](#chess-opening) · [PGN](#pgn)
- [Upgrading to 3.0](#upgrading-to-30)
- [Building](#building)
- [License](#license)

## Installation
The library is published on Maven Central.

Gradle:
```groovy
repositories {
    mavenCentral()
}

dependencies {
    implementation("io.github.wolfraam:chessgame:3.0")
}
```

Maven:
```xml
<dependency>
  <groupId>io.github.wolfraam</groupId>
  <artifactId>chessgame</artifactId>
  <version>3.0</version>
</dependency>
```

| Version | Java         |
|---------|--------------|
| 1.x     | 8 or higher  |
| 2.x     | 21 or higher |
| 3.x     | 21 or higher |

## Quick start
```java
import io.github.wolfraam.chessgame.ChessGame;
import io.github.wolfraam.chessgame.notation.NotationType;

ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "e4 f6 Nc3 g5 Qh5");

System.out.println(chessGame.isCheckmate());       // output: true
System.out.println(chessGame.getGameResultType()); // output: WHITE_WINS
System.out.println(chessGame.getFen());
// output: rnbqkbnr/ppppp2p/5p2/6pQ/4P3/2N5/PPPP1PPP/R1B1KBNR b KQkq - 1 3
```

## Usage
The main class is `ChessGame`: a game with its initial position, the moves played and the PGN data. The examples
below leave out the imports; the classes are in the packages `io.github.wolfraam.chessgame`, `.board` (`Square`,
`Piece`, `Side`), `.move` (`Move`), `.notation` (`NotationType`), `.opening`, `.pgn` and `.result`.

### Playing moves
```java
ChessGame chessGame = new ChessGame();
Move move = new Move(Square.E2, Square.E4);

// Check whether the move is legal:
if (chessGame.isLegalMove(move)) {
    // Play the move on the board:
    chessGame.playMove(move);
}

// Or play a move by its notation, this checks that the move is legal:
chessGame.playMove(NotationType.SAN, "e5");

// Play several moves, separated by spaces or commas:
chessGame.playMoves(NotationType.SAN, "Nc3");
```
`playMove(Move)` does not check whether the move is legal, the methods which take a notation throw an
`IllegalMoveException` for an illegal move:
```java
chessGame.playMove(NotationType.SAN, "Ke3"); // throws IllegalMoveException: Move Ke3 is illegal
```

### Board info
```java
// An ASCII representation of the board:
System.out.println(chessGame.getASCII());
// output:
// rnbqkbnr
// pppp_ppp
// ________
// ____p___
// ____P___
// __N_____
// PPPP_PPP
// R_BQKBNR

// The position in FEN notation:
System.out.println(chessGame.getFen());
// output: rnbqkbnr/pppp1ppp/8/4p3/4P3/2N5/PPPP1PPP/R1BQKBNR b KQkq - 1 2

// The piece on a square, null for an empty square:
System.out.println(chessGame.getPiece(Square.A1)); // output: WHITE_ROOK

// The fields of the FEN:
chessGame.getSideToMove();       // BLACK
chessGame.getCastlingRights();   // [BLACK_KING_SIDE, BLACK_QUEEN_SIDE, WHITE_KING_SIDE, WHITE_QUEEN_SIDE]
chessGame.getEnPassantSquare();  // null
chessGame.getHalfMoveClock();    // 1
chessGame.getFullMoveCount();    // 2

// The positions of the game, as FEN or as small FEN (only the pieces and the side to move):
List<String> fens = chessGame.getFenList();
List<String> smallFens = chessGame.getFenSmallList();

// The legal moves of the position, or of one piece:
Set<Move> legalMoves = chessGame.getLegalMoves();
Set<Move> knightMoves = chessGame.getLegalMoves(Square.G8);
```

### Positions
```java
// A FEN may leave out the move counters, as EPD does:
ChessGame chessGame = new ChessGame("k7/8/8/8/8/8/8/R6K w - -");
// The FEN is only parsed, this checks whether the position can occur in a game (null when it can):
System.out.println(chessGame.getIllegalPositionReason());
// output: the black king is in check while it is white to move

// A FEN which can not be parsed throws an IllegalArgumentException:
new ChessGame("not a fen"); // throws IllegalArgumentException: Invalid fen: not a fen

// Compose a position; castling is allowed where the kings and rooks are on their squares:
ChessGame composed = ChessGame.fromPieces(Map.of(
        Square.E1, Piece.WHITE_KING, Square.H1, Piece.WHITE_ROOK, Square.E8, Piece.BLACK_KING), Side.WHITE);
System.out.println(composed.getFen()); // output: 4k3/8/8/8/8/8/8/4K2R w K - 0 1
Map<Square, Piece> pieces = composed.getPieces();

// Small questions:
Move castle = new Move(Square.E1, Square.G1);
composed.isCheckmate();
composed.isStalemate();
composed.isCapture(castle);
ChessGame next = composed.withMove(castle);         // composed itself stays as it is
ChessGame passed = composed.getNullMovePosition();  // the other side to move, null when that is not legal
ChessGame copy = composed.clone();                  // the clone of a subclass is an instance of that subclass
```

### Flipping colours
```java
ChessGame chessGame = new ChessGame("rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2");
chessGame.playMoves(NotationType.SAN, "Nc6 Bb5 a6");
ChessGame flipped = chessGame.getColorFlipped(); // ranks flipped (a1 <-> a8), colours swapped
System.out.println(flipped.getInitialFen());
// output: rnbqkb1r/pppp1ppp/5n2/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 1 2
System.out.println(flipped.getMoveText(NotationType.SAN, 0, 3));
// output: 2. Nc3 Bb4 3. a3
```
`Square.flipRank()`, `Square.mirror()`, `Piece.flipSide()` and `Move.flipRank()` flip single squares, pieces and moves.

### Move numbers
```java
ChessGame chessGame = new ChessGame("rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2");
chessGame.playMoves(NotationType.SAN, "Nc6 Bb5 a6");
System.out.println(chessGame.getMoveText(NotationType.SAN, 0, 3)); // output: 2... Nc6 3. Bb5 a6
System.out.println(chessGame.getMoveNumberText(1, false));         // output: 3.
System.out.println(chessGame.getMoveNumberText(2, true));          // output: 3...
```

### Game result
```java
ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "e4 f6 Nc3 g5");
System.out.println(chessGame.getGameResultType()); // output: null
chessGame.playMove(NotationType.SAN, "Qh5");
System.out.println(chessGame.getGameResultType()); // output: WHITE_WINS

// The result with the reason:
ChessGameResult result = chessGame.getGameResult();
System.out.println(result.chessGameResultType + " " + result.winType); // output: WHITE_WINS CHECKMATE

// Draws by repetition, the 50 move rule, stalemate and insufficient material are detected:
ChessGame repetition = new ChessGame();
repetition.playMoves(NotationType.SAN, "Nf3 Nf6 Ng1 Ng8 Nf3 Nf6 Ng1 Ng8");
System.out.println(repetition.getGameResult().drawType); // output: THREEFOLD_REPETITION

// The result when a side runs out of time, by the FIDE rules: a draw when the opponent can not mate at all
ChessGame endgame = new ChessGame("4k3/4p3/8/8/8/8/8/3NK3 b - -");
ChessGameResult timeout = endgame.getResultOnTimeout(Side.BLACK);
System.out.println(timeout.chessGameResultType + " " + timeout.winType); // output: WHITE_WINS TIMEOUT
```

### Move notation
chess-game supports 4 move notation types:

| `NotationType` | Name                           | Example  |
|----------------|--------------------------------|----------|
| `SAN`          | Standard algebraic notation    | `Nc3`    |
| `LAN`          | Long algebraic notation        | `Nb1-c3` |
| `FAN`          | Figurine algebraic notation    | `♞c3`    |
| `UCI`          | Universal Chess Interface      | `b1c3`   |

UCI is the notation used to communicate with chess engines.

```java
ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "e4 e5 Nc3");

System.out.println(chessGame.getNotationList(NotationType.LAN)); // output: [e2-e4, e7-e5, Nb1-c3]
System.out.println(chessGame.getNotationList(NotationType.UCI)); // output: [e2e4, e7e5, b1c3]

// All legal moves in SAN notation:
System.out.println(chessGame.getLegalMoves().stream()
        .map(move -> chessGame.getNotation(NotationType.SAN, move))
        .sorted().collect(Collectors.joining(",")));
// output:
// Ba3,Bb4,Bc5,Bd6,Be7,Ke7,Na6,Nc6,Ne7,Nf6,Nh6,Qe7,Qf6,Qg5,Qh4,a5,a6,b5,b6,c5,c6,d5,d6,f5,f6,g5,g6,h5,h6

// The notations can be mixed:
chessGame.playMove(NotationType.UCI, "g8f6");
```

#### Other languages
SAN and LAN support different languages, by their language code: `en` (the default), `de`, `es`, `fr`, `id`, `it`,
`nl`, `pt`, `ru` and `tr`. For example in French the knight (which is "N" in English) is "C":

```java
ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "Nc3 e5");
System.out.println(chessGame.getNotationList(NotationType.LAN, "fr")); // output: [Cb1-c3, e7-e5]

// Parsing works the same way:
chessGame.playMove(NotationType.SAN, "de", "Sf3"); // the German "Springer"
```
`LanguageSettings.addLanguage(...)` adds a language.

### Chess opening
Determining the opening name of a game:
```java
ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6");
ChessOpening chessOpening = chessGame.getChessOpening();
System.out.println(chessOpening.getEco());       // output: B90
System.out.println(chessOpening.getName());      // output: Sicilian Defense: Najdorf Variation
System.out.println(chessOpening.getFamily());    // output: Sicilian Defense
System.out.println(chessOpening.getVariation()); // output: Najdorf Variation
System.out.println(chessOpening.getFullName());  // output: Sicilian Defense: Najdorf Variation (B90)

// The opening after the first 4 moves:
System.out.println(chessGame.getChessOpening(4)); // output: Sicilian Defense: Modern Variations (B50)

// The opening of a single position:
ChessOpeningBook.getInstance().getChessOpening(chessGame.getFenSmall());
```
Openings are looked up by position (the pieces and the side to move), so a game that transposes into an opening gets
its name: `c4 e6 Nc3 Nf6 d4 Bb4` is the Nimzo-Indian Defense (E20). `getChessOpening()` returns the last named position
the game reaches, or null when there is none; `isEndOfVariation()` tells whether the game has left the opening book.

The opening data is the public domain (CC0) data of [lichess-org/chess-openings](https://github.com/lichess-org/chess-openings).

### PGN
#### Export
To export games in Portable Game Notation (PGN):

```java
ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "e4 c5 Nf3");
chessGame.getPGNData().setPGNTag(PGNTag.EVENT, "Test Event");
chessGame.getPGNData().setPGNTag(PGNTag.RESULT, "1/2-1/2");

PGNExporter pgnExporter = new PGNExporter(System.out);
pgnExporter.write(chessGame);
// output:
// [Event "Test Event"]
// [Site "?"]
// [Date "????.??.??"]
// [Round "?"]
// [White "?"]
// [Black "?"]
// [Result "1/2-1/2"]
//
// 1. e4 c5 2. Nf3 1/2-1/2

pgnExporter.write(chessGame2); // etc.
```
The export always writes the Seven Tag Roster. A game from a position gets the tags `SetUp` and `FEN`, and its move
numbers count from that position.

#### Tag values and comment commands
```java
PGNData pgnData = chessGame.getPGNData();
pgnData.setResult(ChessGameResultType.WHITE_WINS);     // [Result "1-0"], null writes "*"
pgnData.getDate();                                      // PGNDate, "1972.??.??" has an unknown month and day
pgnData.setTimeControl(TimeControl.ofSeconds(180, 2)); // [TimeControl "180+2"]
pgnData.setClock(0, Duration.ofSeconds(179));           // {[%clk 0:02:59]} after the first move
pgnData.getClock(0);                                    // PT2M59S
pgnData.getCommand(0, "eval");                          // the value of [%eval ...], or null
pgnData.setPGNTag(PGNTag.ANNOTATOR, null);              // removes the tag
```

#### Import
```java
PGNImporter pgnImporter = new PGNImporter();
pgnImporter.setOnGame(game -> System.out.println("Imported a game with moves: " + game.getMoves()));
pgnImporter.setOnError((message, exception) -> System.out.println(message));
pgnImporter.setOnWarning(System.out::println);

// Optional: only import the games with these tags
pgnImporter.setAcceptTagsPredicate(tags -> "Carlsen, Magnus".equals(tags.get(PGNTag.WHITE)));

pgnImporter.run(new File("/temp/games.pgn"));  // or run(InputStream)
```
The importer calls `onGame` for every game it reads, and `onError` for a game it can not read, after which it goes
on with the next game. Errors and warnings are ignored when no handler is set. `run(File)` closes the file,
`run(InputStream)` leaves closing the stream to the caller.

Comments can be `{...}` comments or rest of line comments (`; ...` up to the end of the line); both are read as a
`PGNComment`. The export writes a comment as `{...}`, unless its text has a `}`: then it writes a rest of line comment.

## Upgrading to 3.0
- `getChessOpening()` uses the opening data of Lichess and looks openings up by position: names are different
  ("Sicilian Defense: Najdorf Variation" instead of "Sicilian" / "Najdorf"), transpositions get the same name, and
  it returns null when no position of the game has a name. `ChessOpeningData`, `ChessOpeningElement` and
  `ChessOpeningHelper` are replaced by `ChessOpeningBook`.
- `playMove(NotationType.UCI, ...)` checks that the move is legal, and reads the king taking its own rook ("e1h1")
  as castling.
- The PGN export writes the Seven Tag Roster, `SetUp` and `FEN` for a game from a position, `*` when there is no
  result, numbers the moves from the initial position, and only numbers a move of black where the standard asks for it.
- `setPGNTag(tag, null)` removes the tag. `getSubset(n)` keeps the PGN tags and the comments of the first n moves.
- A FEN may leave out its last fields; an invalid FEN throws `IllegalArgumentException`.
- `PGNImporter` closes the file of `run(File)`, ignores errors and warnings when no handler is set (instead of a
  `NullPointerException`), reads a result marker in a comment (`{a * here}`) correctly, and throws an
  `UncheckedIOException` when reading fails.
- `clone()` of a subclass of `ChessGame` returns an instance of that subclass.
- `Square.FEN_SQUARE_LIST` can not be changed. `Board`, `BoardData` and `NotationMapping` are final.

## Building
```shell
./gradlew build
```
This compiles the library, runs the tests with [JaCoCo](https://www.jacoco.org/) coverage, and checks the code with
[PMD](https://pmd.github.io/) and [SpotBugs](https://spotbugs.github.io/). The build fails on any PMD violation or
SpotBugs bug. The checks also run on their own:

```shell
./gradlew pmdMain spotbugsMain
```

| Report          | Location                                 |
|-----------------|------------------------------------------|
| Tests           | `build/reports/tests/test/index.html`    |
| Coverage        | `build/reports/jacoco/test/html/index.html` |
| PMD             | `build/reports/pmd/main.html`            |
| SpotBugs        | `build/reports/spotbugs/main.html`       |

The PMD rules are in [`config/pmd/ruleset.xml`](config/pmd/ruleset.xml), the SpotBugs exclusions in
[`config/spotbugs/exclude.xml`](config/spotbugs/exclude.xml). `./gradlew generateJacocoBadge` updates the coverage
badges at the top of this README.

## License
[MIT](LICENSE)
