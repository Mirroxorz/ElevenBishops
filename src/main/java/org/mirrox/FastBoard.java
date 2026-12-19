/// Made by Mirrox (https://github.com/Mirroxorz)

package org.mirrox;

import org.mirrox.exceptions.BoardAssemblyFail;

public class FastBoard {
    //<editor-fold desc="Description">
    /// # The main idea of this class is to do same thing normal board does but in a faster and more efficient way:
    /// List of things that will (probably) differ from original Board class:
    /// - everything is stored in a compact and efficient way (like board is going to be a list of pieces with their coordinates
    /// and maybe even relative coordinates).
    /// - Moves for sliding pieces will be calculated using something like magic bitboards or some kind of fast way (i want to
    /// invent something myself)
    /// - list of possible moves will be kept all the time, move and undo move will change the list of moves so we don't
    /// have to recalculate all the moves from the start. In most cases it will probably be the most efficient way.
    //</editor-fold>

    // 63 62 61 60 59 58 57 56
    // 55 54 53 52 51 50 49 48
    // 47 46 45 44 43 42 41 40
    // 39 38 37 36 35 34 33 32
    // 31 30 29 28 27 26 25 24
    // 23 22 21 20 19 18 17 16
    // 15 14 13 12 11 10  9  8
    //  7  6  5  4  3  2  1  0

    //<editor-fold desc="Bitboards">
    // All occupied squares
    long whiteOccupiedSquaresBoard = 0x00_00_00_00_00_00_FF_FFL;
    long blackOccupiedSquaresBoard = 0xFF_FF_00_00_00_00_00_00L;
    long occupancyBoard = whiteOccupiedSquaresBoard | blackOccupiedSquaresBoard;

    // Pawns
    long whitePawnsBoard = 0x00_00_00_00_00_00_FF_00L;
    long blackPawnsBoard = 0x00_FF_00_00_00_00_00_00L;

    // Rooks
    long whiteRooksBoard = 0x00_00_00_00_00_00_00_81L;
    long blackRooksBoard = 0x81_00_00_00_00_00_00_00L;

    // Bishops
    long whiteBishopsBoard = 0x00_00_00_00_00_00_00_24L;
    long blackBishopsBoard = 0x24_00_00_00_00_00_00_00L;

    // Queens
    long whiteQueensBoard = 0x00_00_00_00_00_00_00_10L;
    long blackQueensBoard = 0x10_00_00_00_00_00_00_00L;

    // Knights
    long whiteKnightsBoard = 0x00_00_00_00_00_00_00_42L;
    long blackKnightsBoard = 0x42_00_00_00_00_00_00_00L;

    // King positions
    byte whiteKingPosition = 3;
    byte blackKingPosition = 59;
    //</editor-fold>

    // Bitmasks

    // knight bitmask
    public static final long[] knightBitmasks = generateKnightBitmasks();
    public static  long[] generateKnightBitmasks(){
        long[] res = new long[64];
        for (int xy = 0; xy < 64; xy++){
            long knightMoves = 0;
            int x = xy % 8;
            int y = xy / 8;
            int[][] offsetList = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
            for (int[] offset : offsetList) {
                byte toX = (byte) (x + offset[0]);
                byte toY = (byte) (y + offset[1]);
                if (0 <= toY && toY <= 7 && 0 <= toX && toX <= 7) {
                    knightMoves |= (1L << (toX + 8*toY));
                }
            }
            res[xy] = knightMoves;
        }
        return res;
    }

    // Variables
    byte[] movesFrom = new byte[256];
    byte[] movesTo = new byte[256];
    byte[] codes = new byte[256];
    int moveCount = 0;

    boolean sideToMove = true;

    // Check if bitboards match
    private boolean validateBoards(){
        long whiteKingBoard = (long) 1<<whiteKingPosition;
        long blackKingBoard = (long) 1<<blackKingPosition;
        if (whiteOccupiedSquaresBoard != (whitePawnsBoard | whiteRooksBoard |
                whiteBishopsBoard | whiteQueensBoard | whiteKnightsBoard | whiteKingBoard)) {
            return false;
        }
        if (blackOccupiedSquaresBoard != (blackPawnsBoard | blackRooksBoard |
                blackBishopsBoard | blackQueensBoard | blackKnightsBoard | blackKingBoard))
            return false;
        return true;
    }

    public FastBoard() throws BoardAssemblyFail{
        if (!validateBoards()){
            throw new BoardAssemblyFail("Bitboards do not match");
        }
    }

    public FastBoard(int test){
        if (!validateBoards()){
            throw new BoardAssemblyFail("Bitboards do not match");
        }
    }

    public void getMoves(){
        moveCount = 0;
        if (sideToMove){
            long unoccupied = ~whiteOccupiedSquaresBoard;
            getKnightMoves(whiteKnightsBoard, unoccupied);
            getRookMoves(
                    whiteRooksBoard, occupancyBoard,
                    blackOccupiedSquaresBoard, unoccupied);
        }
    }

    // DONE
    public void getKnightMoves(long knightsBoard, long unoccupied){
        while (knightsBoard != 0){
            int lastKnightPos = Long.numberOfTrailingZeros(knightsBoard);
            long canJumpTo = knightBitmasks[lastKnightPos] & unoccupied;
            while (canJumpTo != 0){
                int position = Long.numberOfTrailingZeros(canJumpTo);
                movesFrom[moveCount] = (byte) lastKnightPos;
                movesTo[moveCount] = (byte) position;
                codes[moveCount++] = 0;
                canJumpTo &= canJumpTo - 1;
            }
            knightsBoard &= knightsBoard - 1;
        }
    }

    /** <p>Calculates moves for rook using bit tricks and puts moves into {@code movesFrom, movesTo, codes} lists
     * </p>
     * @param rooksBoard {@code long} is a bitboard where each {@code 1} represents a rook of a given color
     * @param occupied {@code long} is a bitboard where each {@code 1} represents a piece
     */
    public void getRookMoves(long rooksBoard, long occupied, long opponentOccupied, long friendlyUnoccupied){
        /// The principles and ideas of this method are described in my obsidian vault
        long horizontal;
        long vertical;
        while (rooksBoard != 0){
            int rookPos = Long.numberOfTrailingZeros(rooksBoard);

            /// The core of calculations of moves for rook

            horizontal = 0xFFL << (rookPos & -8L);
            vertical = 0x0101010101010101L << (rookPos % 8);

            occupied ^= 1L << rookPos;

            // Horizontal
            long mask = -(1L << rookPos);
            long a = (occupied & mask) ^ ((occupied & mask) - 1);
            long b = Long.MIN_VALUE >> Long.numberOfLeadingZeros((occupied & ~mask) | 1);
            long moves = a & b & horizontal;

            // Vertical
            occupied &= vertical;
            a = (occupied & mask) ^ ((occupied & mask) - 1);
            b = Long.MIN_VALUE >> Long.numberOfLeadingZeros((occupied & ~mask) | 1);
            moves ^= a & b & vertical;

            long takes = moves & opponentOccupied;
            moves &= friendlyUnoccupied;

            /// moves is a final result

            // extract moves
            while (moves != 0){
                int position = Long.numberOfTrailingZeros(moves);
                movesFrom[moveCount] = (byte) rookPos;
                movesTo[moveCount] = (byte) position;
                codes[moveCount++] = 0;
                moves &= moves - 1;
            }

            // extract takes
            while (takes != 0){
                int position = Long.numberOfTrailingZeros(takes);
                movesFrom[moveCount] = (byte) rookPos;
                movesTo[moveCount] = (byte) position;
                codes[moveCount++] = 1;
                takes &= takes - 1;
            }

            rooksBoard &= rooksBoard - 1;
        }
    }
}
