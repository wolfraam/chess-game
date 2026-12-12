chess-game - A Chess Java Library
===
chess-game is a java chess library which can
- generate the legal chess moves of a position 
- determine check / mate / stalemate / draw, and the result when a side runs out of time
- read and write positions in FEN notation, compose positions from pieces and check that they are legal
- flip the colours of a game
- generate the moves of a game in SAN, FAN, LAN and UCI notation in different languages, with move numbers
- parse moves in SAN, FAN, LAN and UCI notation in different languages
- determine the chess opening of a game or a position, transpositions included
- import and export games in PGN notation, with dates, time controls and clock times

## Code Quality
![LINE](https://img.shields.io/badge/line--coverage-99.95%25-brightgreen.svg)
![BRANCH](https://img.shields.io/badge/branch--coverage-96.71%25-brightgreen.svg)
![COMPLEXITY](https://img.shields.io/badge/complexity-2.86-brightgreen.svg)

## Gradle
```
repositories {
    mavenCentral()
}

dependencies {
    implementation("io.github.wolfraam:chessgame:3.0")
}
```

## Maven
```
<dependency>
  <groupId>io.github.wolfraam</groupId>
  <artifactId>chessgame</artifactId>
  <version>3.0</version>
</dependency>
```

## Versions
| Version | JRE          |
|---------|--------------|
| 1.x     | 8 or higher  |
| 2.x     | 21 or higher |
| 3.x     | 21 or higher |

### Changes in 3.0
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

## Playing moves

```java
import io.github.wolfraam.chessgame.ChessGame;

ChessGame chessGame = new ChessGame();
Move move = new Move(Square.E2, Square.E4);

// Check whether move is allowed:
if(chessGame.isLegalMove(move)) {
  // Execute the move on the board:
  chessGame.playMove(move);
}

// Or play a move by supplying the move notation:
chessGame.playMove(NotationType.SAN, "c5");

// Play several moves, seperate the moves by spaces or commas:
chessGame.playMoves(NotationType.SAN, "Nf3 d6");
```

## Get board info

```java
// print ASCII representation of the board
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

// Get FEN diagram
System.out.println(chessGame.getFen());
// output:
// rnbqkbnr/pppp1ppp/8/4p3/4P3/2N5/PPPP1PPP/R1BQKBNR b KQkq - 1 2
    
// Get the piece on A1 
System.out.println(chessGame.getPiece(Square.A1));
// ouput: WHITE_ROOK

// The fields of the FEN
chessGame.getCastlingRights();   // [BLACK_KING_SIDE, BLACK_QUEEN_SIDE, WHITE_KING_SIDE, WHITE_QUEEN_SIDE]
chessGame.getEnPassantSquare();  // null
chessGame.getHalfMoveClock();    // 1
chessGame.getFullMoveCount();    // 2

// The positions of the game, as FEN or small FEN (only the pieces and the side to move)
List<String> fens = chessGame.getFenSmallList();
```

## Positions
```java
// A FEN may leave out the move counters, as EPD does:
ChessGame chessGame = new ChessGame("k7/8/8/8/8/8/8/R6K w - -");
// The FEN is only parsed, this checks whether the position can occur in a game:
System.out.println(chessGame.getIllegalPositionReason());
// output: the black king is in check while it is white to move

// Compose a position; castling is allowed where the kings and rooks are on their squares:
ChessGame composed = ChessGame.fromPieces(Map.of(
        Square.E1, Piece.WHITE_KING, Square.H1, Piece.WHITE_ROOK, Square.E8, Piece.BLACK_KING), Side.WHITE);
System.out.println(composed.getFen()); // output: 4k3/8/8/8/8/8/8/4K2R w K - 0 1
Map<Square, Piece> pieces = composed.getPieces();

// Small questions:
composed.isCheckmate();
composed.isStalemate();
composed.isCapture(move);
ChessGame next = composed.withMove(move);           // composed itself stays as it is
ChessGame passed = composed.getNullMovePosition();  // the other side to move, null when not legal
```

## Flipping colours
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

## Move numbers
```java
ChessGame chessGame = new ChessGame("rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2");
chessGame.playMoves(NotationType.SAN, "Nc6 Bb5 a6");
System.out.println(chessGame.getMoveText(NotationType.SAN, 0, 3)); // output: 2... Nc6 3. Bb5 a6
System.out.println(chessGame.getMoveNumberText(1, false));         // output: 3.
System.out.println(chessGame.getMoveNumberText(2, true));          // output: 3...
```

## Get game result
```java
ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "e4 f6 Nc3 g5");
System.out.println(chessGame.getGameResultType()); // output: null
chessGame.playMove(NotationType.SAN, "Qh5");
System.out.println(chessGame.getGameResultType()); // output: WHITE_WINS

// The result when a side runs out of time, by the FIDE rules: a draw when the opponent can not mate at all
ChessGame endgame = new ChessGame("4k3/4p3/8/8/8/8/8/3NK3 b - -");
ChessGameResult result = endgame.getResultOnTimeout(Side.BLACK);
System.out.println(result.chessGameResultType + " " + result.winType); // output: WHITE_WINS TIMEOUT
```

## Move notation
chess-game supports 4 move notation types:
- Short algebraic notation (SAN). For example: Nc3
- Long algebraic notation (LAN). For example: Nb1-c3
- Figurine algebraic notation (FAN). For example: ♞c3
- The notation used in the UCI (Universal Chess Interface) protocol, which is
  used to communicate with chess engines. For example: b1c3

```java
// Find all legal moves and get SAN notation of them:
System.out.println(chessGame.getLegalMoves().stream()
    .map(move -> chessGame.getNotation(NotationType.SAN, move))
    .sorted().collect(Collectors.joining(",")));

// output:
// Ba3,Bb4,Bc5,Bd6,Be7,Ke7,Na6,Nc6,Ne7,Nf6,Nh6,Qe7,Qf6,Qg5,Qh4,a5,a6,b5,b6,c5,c6,d5,d6,f5,f6,g5,g6,h5,h6
```

## Move notation in other languages

The SAN en LAN notations support different languages. For example in French (language code: "fr") the notation for the 
knight (which is "N" in english) is "C":

```java
ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "Nc3 e5");
System.out.println(chessGame.getNotationList(NotationType.LAN, "fr"));
// output:
// [Cb1-c3, e7-e5]
```

## Chess Opening
Determining the opening name of a game:
```java
ChessGame chessGame = new ChessGame();
chessGame.playMoves(NotationType.SAN, "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6");
ChessOpening chessOpening = chessGame.getChessOpening();
System.out.println(chessOpening.getEco()); // output: B90
System.out.println(chessOpening.getName()); // output: Sicilian Defense: Najdorf Variation
System.out.println(chessOpening.getFamily()); // output: Sicilian Defense
System.out.println(chessOpening.getVariation()); // output: Najdorf Variation
System.out.println(chessOpening.getFullName()); // output: Sicilian Defense: Najdorf Variation (B90)

// The opening after the first 4 moves:
System.out.println(chessGame.getChessOpening(4)); // output: Sicilian Defense: Modern Variations (B50)

// The opening of a single position:
ChessOpeningBook.getInstance().getChessOpening(chessGame.getFenSmall());
```
Openings are looked up by position (the pieces and the side to move), so a game that transposes into an opening gets
its name: `c4 e6 Nc3 Nf6 d4 Bb4` is the Nimzo-Indian Defense (E20). `getChessOpening()` returns the last named position
the game reaches, or null when there is none; `isEndOfVariation()` tells whether the game has left the opening book.

The opening data is the public domain (CC0) data of [lichess-org/chess-openings](https://github.com/lichess-org/chess-openings).

## Export PGN games
To export games in Portable Game Notation (PGN):

```java
import io.github.wolfraam.chessgame.pgn.PGNExporter;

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
A game from a position gets the tags `SetUp` and `FEN`, and its move numbers count from that position.

## PGN tag values and comment commands
```java
PGNData pgnData = chessGame.getPGNData();
pgnData.setResult(ChessGameResultType.WHITE_WINS);      // [Result "1-0"], null writes "*"
pgnData.getDate();                                       // PGNDate, "1972.??.??" has an unknown month and day
pgnData.setTimeControl(TimeControl.ofSeconds(180, 2));  // [TimeControl "180+2"]
pgnData.setClock(0, Duration.ofSeconds(179));            // {[%clk 0:02:59]} after the first move
pgnData.getClock(0);                                     // PT2M59S
pgnData.getCommand(0, "eval");                           // the value of [%eval ...], or null
```

## Import PGN games
To import games in PGN:

```java
import io.github.wolfraam.chessgame.pgn.PGNImporter;

PGNImporter pgnImporter = new PGNImporter();
pgnImporter.setOnGame((game) -> {
  System.out.println("Imported a game with moves:" + game.getMoves());
});
pgnImporter.setOnError((message, runtimeException) -> System.out.println(message));
pgnImporter.setOnWarning(System.out::println);

pgnImporter.run(new File("/temp/games.pgn"));
```

