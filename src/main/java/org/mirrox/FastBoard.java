/// Made by Mirrox (https://github.com/Mirroxorz)

package org.mirrox;

import org.mirrox.exceptions.BoardAssemblyFail;

import java.util.logging.LogManager;

/**
 * Holds position on the board, does moves, undoes moves.
 */
public class FastBoard {
    //<editor-fold desc="Description">
    // TODO write this thing
    /// # The main idea of this class is to do same thing normal board does but in a faster and more efficient way:
    ///
    //</editor-fold>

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

    //<editor-fold desc="Bitmasks">
    // Knight bitmask
    public static final long[] knightBitmasks = Bitmasks.KNIGHT_BITMASKS;

    // Bishop bitmasks (also used for queens)
    public static final long[] bishopUpBitmasks = Bitmasks.BISHOP_UP_BITMASKS;
    public static final long[] bishopDownBitmasks = Bitmasks.BISHOP_DOWN_BITMASKS;

    // Variables for pawn moves
    // everything that can't promote in 1 move
    public static final long whitePromotionLine = -1L << 56;
    public static final long blackPromotionLine = 0xFF;

    // to simplify take a bit

    public static final long whitePawnsStartingPositions = 0x00_00_00_00_00_00_FF_00L;
    public static final long blackPawnsStartingPositions = 0x00_FF_00_00_00_00_00_00L;

    public static final long noLeftColumn = 0x7F_7F_7F_7F_7F_7F_7F_7FL;
    public static final long noRightColumn = 0xFE_FE_FE_FE_FE_FE_FE_FEL;

    public static final int queenPromotion = 0b1000_000000_000000;
    public static final int rookPromotion = 0b1001_000000_000000;
    public static final int bishopPromotion = 0b1010_000000_000000;
    public static final int knightPromotion = 0b1011_000000_000000;
    //</editor-fold>


    //<editor-fold desc="Variables">
    // Board state variables
    /** A List consisting of all moves possible for {@code side to move} moves in current board state
     * <p>Here is a list off all move codes:</p>
     * <p>c = code, from = f, to = t<p/>
     * <p>{@code cccc_ffffff_tttttt}</p>
     * <ul>
     *     <li>{@code 15} - normal move</li>
     *     <li>{@code 14} - rook move (to handle castling)</li>
     *     <li>{@code 0} - double pawn move</li>
     *     <li>{@code 12} - en passant</li>
     *     <li>{@code 8- 11} - promotion code, 8 is queen, might change it later though</li>
     *     <li>{@code 13} - castling</li>
     * </ul>
     */
    short[] moves = new short[256];
    int moveCount = 0;

    boolean sideToMove = true;

    // TODO find a good way to swap this to 1 list of booleans.
    boolean canCastle70 = true;
    boolean canCastle77 = true;
    boolean canCastle00 = true;
    boolean canCastle07 = true;

    byte enPassant = -1;

    //</editor-fold>

    //<editor-fold desc="Initialisers">
    /**<p>Checks if all bitboards for separate pieces match with combined bitboards match.
     * Checks if there are any overlaps.
     * </p>
     *
     * @return {@code boolean true} - if all bitboards match
     */
    private boolean validateBoards(){
        long whiteKingBoard = (long) 1<<whiteKingPosition;
        long blackKingBoard = (long) 1<<blackKingPosition;

        long[] whitePieces = {whiteKnightsBoard, whiteKingBoard, whiteRooksBoard,
                whiteQueensBoard, whiteBishopsBoard, whitePawnsBoard};
        long[] blackPieces = {blackKnightsBoard, blackKingBoard, blackRooksBoard,
                blackQueensBoard, blackBishopsBoard, blackPawnsBoard};
        // Check that bitboards match
        long sum = 0L;
        for (long bitboard : whitePieces) sum |= bitboard;
        if (sum != whiteOccupiedSquaresBoard) return false;
        sum = 0L;
        for (long bitboard : blackPieces) sum |= bitboard;
        if (sum != blackOccupiedSquaresBoard) return false;

        if ((blackOccupiedSquaresBoard | whiteOccupiedSquaresBoard) != occupancyBoard) return false;

        // Check overlaps
        for (int i = 0; i < 6; i++) for (int j = 0; j < 6; j++)
            if (i != j && (whitePieces[i] & whitePieces[j]) != 0) return false;
        for (int i = 0; i < 6; i++) for (int j = 0; j < 6; j++)
            if (i != j && (blackPieces[i] & blackPieces[j]) != 0) return false;

        return (blackOccupiedSquaresBoard & whiteOccupiedSquaresBoard) == 0;
    }

    /**
     *
     * @throws BoardAssemblyFail {@code Exception}. Occurs if a special test for the bitboards assembly fails
     */
    public FastBoard() throws BoardAssemblyFail{
        if (!validateBoards()){
            throw new BoardAssemblyFail("Bitboards do not match");
        }
    }

    // TODO add custom board constructor
    /**<p>Constructor with pre-made board positions (get a position you need with its code)
     * </p>
     *
     * @param test {@code int} a variable that represents a number of a pre-made position
     */
    public FastBoard(int test){
        if (!validateBoards()){
            throw new BoardAssemblyFail("Bitboards do not match");
        }
    }
    //</editor-fold>

    // TODO finish docks
    /**<p>This method goes through each piece type and forms 3 lists: {@code movesFrom, movesTo, moves}
     * </p>
     * These lists hod info about moves that are possible in a certain position
     */
    public void getMoves(){
        moveCount = 0;
        if (sideToMove){
            long unoccupied = ~whiteOccupiedSquaresBoard;
            getKnightMoves(whiteKnightsBoard, unoccupied);
            getRookMoves(whiteRooksBoard, occupancyBoard);
            getBishopMoves(whiteBishopsBoard, occupancyBoard);
            /*

            getPawnMoves();
            getQueenMoves();
            getKingMoves();

             */
        }
    }
    /**
     * Adds moves to the list using bit compression and given bitboard.
     * <p>Here is a list off all move codes:</p>
     * <p>c = code, from = f, to = t<p/>
     * <p>{@code cccc_ffffff_tttttt}</p>
     * <ul>
     *     <li>{@code 15} - normal move</li>
     *     <li>{@code 14} - rook move (to handle castling)</li>
     *     <li>{@code 0} - double pawn move</li>
     *     <li>{@code 12} - en passant</li>
     *     <li>{@code 8- 11} - promotion code, 8 is queen, might change it later though</li>
     *     <li>{@code 13} - castling</li>
     * </ul>
     */
    public void extractMoves(int from, long moveBoard, int moveCode){
        int addition = (moveCode << 12) | (from << 6);
        while (moveBoard != 0){
            moves[moveCount++] = (short) (addition | Long.numberOfTrailingZeros(moveBoard));
            moveBoard &= moveBoard - 1;
        }
    }

    public void getBishopMoves(long bishopsBoard, long occupied){
        /// The principles and ideas of this method are described in my obsidian vault
        long o;
        while (bishopsBoard != 0){
            int bishopPos = Long.numberOfTrailingZeros(bishopsBoard);

            /// The core of calculations of moves for bishop

            // Up
            long mask = -(1L << bishopPos);
            o = occupied & bishopUpBitmasks[bishopPos];
            long a = (o & mask) ^ ((o & mask) - 1);
            long b = Long.MIN_VALUE >> Long.numberOfLeadingZeros((o & ~mask) | 1);
            long moves = a & b & bishopUpBitmasks[bishopPos];

            // Down
            o = occupied & bishopDownBitmasks[bishopPos];
            a = (o & mask) ^ ((o & mask) - 1);
            b = Long.MIN_VALUE >> Long.numberOfLeadingZeros((o & ~mask) | 1);
            moves ^= a & b & bishopDownBitmasks[bishopPos];

            /// moves is a final result

            extractMoves(bishopPos, moves, 15);

            bishopsBoard &= bishopsBoard - 1;
        }
    }

    public void getRookMoves(long rooksBoard, long occupied) {
        /// The principles and ideas of this method are described in my obsidian vault
        long o;
        long vertical;
        long horizontal;
        while (rooksBoard != 0) {
            int rookPos = Long.numberOfTrailingZeros(rooksBoard);

            /// The core of calculations of moves for rook

            vertical = 0x01_01_01_01_01_01_01_01L << (rookPos & 7L);
            horizontal = 0xFFL << (rookPos & -8L);

            o = occupied ^ (1L << rookPos);

            // Horizontal
            long mask = -(1L << rookPos);
            long a = (o & mask) ^ ((o & mask) - 1);
            long b = Long.MIN_VALUE >> Long.numberOfLeadingZeros((o & ~mask) | 1);
            long moves = a & b & horizontal;

            // Vertical
            o &= vertical;
            a = (o & mask) ^ ((o & mask) - 1);
            b = Long.MIN_VALUE >> Long.numberOfLeadingZeros((o & ~mask) | 1);
            moves ^= a & b & vertical;

            /// moves is a final results

            // extract moves
            extractMoves(rookPos, moves, 14);

            rooksBoard &= rooksBoard - 1;
        }
    }

    public void getKnightMoves(long knightsBoard, long friendlyUnoccupied){
        while (knightsBoard != 0){
            int lastKnightPos = Long.numberOfTrailingZeros(knightsBoard);
            long moves = knightBitmasks[lastKnightPos] & friendlyUnoccupied;

            extractMoves(lastKnightPos, moves, 15);

            knightsBoard &= knightsBoard - 1;
        }
    }

    public void getWhitePawnMoves(long pawnsBoard, long occupied, long opponentOccupied){
        long movePromotions = whitePawnsNormalJump(pawnsBoard, occupied);
        whitePawnsDoubleJump(pawnsBoard, occupied);
        long takePromotions = whitePawnTakes(pawnsBoard, opponentOccupied);
        whitePawnPromotions(movePromotions, takePromotions);
        if (enPassant != -1){

        }
    }

    public void getBlackPawnMoves(long pawnsBoard, long occupied, long opponentOccupied){
        long movePromotions = blackPawnsNormalJump(pawnsBoard, occupied);
        blackPawnsDoubleJump(pawnsBoard, occupied);
        long takePromotions = blackPawnTakes(pawnsBoard, opponentOccupied);
        blackPawnPromotions(movePromotions, takePromotions);
        if (enPassant != -1){

        }
    }

    public void whiteEnPassant(long pawnsBoard, int enPassantLine){

    }

    //<editor-fold desc="Pawn essentials">
    public void whitePawnPromotions(long movePromotions, long takePromotions){
        // normal moves
        while(movePromotions != 0){
            int move = ((Long.numberOfTrailingZeros(movePromotions) - 8) << 6) | Long.numberOfTrailingZeros(movePromotions);
            moves[moveCount++] = (short) (queenPromotion | move);
            moves[moveCount++] = (short) (rookPromotion | move);
            moves[moveCount++] = (short) (bishopPromotion | move);
            moves[moveCount++] = (short) (knightPromotion | move);
            movePromotions &= movePromotions - 1;
        }
        // takes to the right
        long takesToTheRight = takePromotions & whitePromotionLine;
        takePromotions <<= 8;
        while(takesToTheRight != 0){
            int move = ((Long.numberOfTrailingZeros(takesToTheRight) - 9) << 6) | Long.numberOfTrailingZeros(takesToTheRight);
            moves[moveCount++] = (short) (queenPromotion | move);
            moves[moveCount++] = (short) (rookPromotion | move);
            moves[moveCount++] = (short) (bishopPromotion | move);
            moves[moveCount++] = (short) (knightPromotion | move);
            takesToTheRight &= takesToTheRight - 1;
        }
        // takes to the left
        while (takePromotions != 0){
            int move = ((Long.numberOfTrailingZeros(takePromotions) - 7) << 6) | Long.numberOfTrailingZeros(takePromotions);
            moves[moveCount++] = (short) (queenPromotion | move);
            moves[moveCount++] = (short) (rookPromotion | move);
            moves[moveCount++] = (short) (bishopPromotion | move);
            moves[moveCount++] = (short) (knightPromotion | move);
            takePromotions &= takePromotions - 1;
        }
    }

    public void blackPawnPromotions(long movePromotions, long takePromotions){
        // normal moves
        while(movePromotions != 0){
            int move = ((Long.numberOfTrailingZeros(movePromotions) + 8) << 6) | Long.numberOfTrailingZeros(movePromotions);
            moves[moveCount++] = (short) (queenPromotion | move);
            moves[moveCount++] = (short) (rookPromotion | move);
            moves[moveCount++] = (short) (bishopPromotion | move);
            moves[moveCount++] = (short) (knightPromotion | move);
            movePromotions &= movePromotions - 1;
        }
        // takes to the right
        long takesToTheRight = takePromotions & whitePromotionLine;
        takePromotions >>>= 8;
        while(takesToTheRight != 0){
            int move = ((Long.numberOfTrailingZeros(takesToTheRight) + 7) << 6) | Long.numberOfTrailingZeros(takesToTheRight);
            moves[moveCount++] = (short) (queenPromotion | move);
            moves[moveCount++] = (short) (rookPromotion | move);
            moves[moveCount++] = (short) (bishopPromotion | move);
            moves[moveCount++] = (short) (knightPromotion | move);
            takesToTheRight &= takesToTheRight - 1;
        }
        // takes to the left
        while (takePromotions != 0){
            int move = ((Long.numberOfTrailingZeros(takePromotions) + 9) << 6) | Long.numberOfTrailingZeros(takePromotions);
            moves[moveCount++] = (short) (queenPromotion | move);
            moves[moveCount++] = (short) (rookPromotion | move);
            moves[moveCount++] = (short) (bishopPromotion | move);
            moves[moveCount++] = (short) (knightPromotion | move);
            takePromotions &= takePromotions - 1;
        }
    }

    public long whitePawnTakes(long pawnsBoard, long opponentOccupied){
        long moves = ((pawnsBoard & noLeftColumn) << 9) & opponentOccupied;
        long promotions = (moves & whitePromotionLine) >>> 8;
        moves &= ~whitePromotionLine;
        while (moves != 0){
            int t = Long.numberOfTrailingZeros(moves);
            this.moves[moveCount++] = (short) ((-1 << 12) | (t - 9) << 6 | t);
            moves &= moves - 1;
        }
        moves = ((pawnsBoard & noRightColumn) << 7) & opponentOccupied;
        promotions |= moves & whitePromotionLine;
        moves &= ~whitePromotionLine;
        while (moves != 0){
            int t = Long.numberOfTrailingZeros(moves);
            this.moves[moveCount++] = (short) ((-1 << 12) | (t - 7) << 6 | t);
            moves &= moves - 1;
        }
        return promotions;
    }

    public long blackPawnTakes(long pawnsBoard, long opponentOccupied){
        long moves = ((pawnsBoard & noLeftColumn) >>> 7) & opponentOccupied;
        long promotions = (moves & blackPromotionLine) << 8;
        moves &= ~blackPromotionLine;
        while (moves != 0){
            int t = Long.numberOfTrailingZeros(moves);
            this.moves[moveCount++] = (short) ((-1 << 12) | (t + 7) << 6 | t);
            moves &= moves - 1;
        }
        moves = ((pawnsBoard & noRightColumn) >>> 9) & opponentOccupied;
        promotions |= moves & blackPromotionLine;
        moves &= ~blackPromotionLine;
        while (moves != 0){
            int t = Long.numberOfTrailingZeros(moves);
            this.moves[moveCount++] = (short) ((-1 << 12) | (t + 9) << 6 | t);
            moves &= moves - 1;
        }
        return promotions;
    }

    public void whitePawnsDoubleJump(long pawnsBoard, long occupied){
        long moves = ((pawnsBoard & whitePawnsStartingPositions) << 16) & ~(occupied | (occupied << 8));
        while (moves != 0){
            int t = Long.numberOfTrailingZeros(moves);
            this.moves[moveCount++] = (short) ((t - 16) << 6 | t);
            moves &= moves -1;
        }
    }

    public void blackPawnsDoubleJump(long pawnsBoard, long occupied){
        long moves = ((pawnsBoard & blackPawnsStartingPositions) >>> 16) & ~(occupied | (occupied >> 8));
        while (moves != 0){
            int t = Long.numberOfTrailingZeros(moves);
            this.moves[moveCount++] = (short) ((t + 16) << 6 | t);
            moves &= moves -1;
        }
    }

    public long whitePawnsNormalJump(long pawnsBoard, long occupied){
        long moves = (pawnsBoard << 8) & ~occupied;
        long promotions = moves & whitePromotionLine;
        moves &= ~whitePromotionLine;
        while (moves != 0){
            this.moves[moveCount++] = (short) ((-1 << 12) | (Long.numberOfTrailingZeros(moves) - 8) << 6 |
                    Long.numberOfTrailingZeros(moves));
            moves &= moves -1;
        }
        return promotions;
    }

    public long blackPawnsNormalJump(long pawnsBoard, long occupied){
        long moves = (pawnsBoard >>> 8) & ~occupied;
        long promotions = moves & blackPromotionLine;
        moves &= ~blackPromotionLine;
        while (moves != 0){
            this.moves[moveCount++] = (short) ((-1 << 12) | (Long.numberOfTrailingZeros(moves) + 8) << 6 |
                    Long.numberOfTrailingZeros(moves));
            moves &= moves -1;
        }
        return promotions;
    }
    //</editor-fold>
}
