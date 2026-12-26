package org.mirrox;

/**
 * Class that generates constants of bitmasks
 */
public class Bitmasks {
    // Vars
    // public static final int[][] rookHorizontals = {{1, 0}, {-1, 0}};
    // public static final int[][] rookVerticals = {{0, 1}, {0, -1}};

    // {1, 1}, {-1, -1} is a list of offsets. If x offset and y offset match, the piece goes upwards, else downwards
    public static final int[][] bishopUp = {{1, 1}, {-1, -1}};
    public static final int[][] bishopDown = {{1, -1}, {-1, 1}};

    public static final long[] BISHOP_UP_BITMASKS = generateOffsetBitmasks(bishopUp);
    public static final long[] BISHOP_DOWN_BITMASKS = generateOffsetBitmasks(bishopDown);

    public static final long[] KNIGHT_BITMASKS = generateKnightBitmasks();

    /** This function uses the given matrix of directional offsets and returns a long, which is a bitmask, where each {@code 1}
     * is a theoretical cell where the piece can go.
     * <p> Is essential for bishop and queen, since bitmasks for them are kinda hard to get, and also lets us skip an extra
     * step for rook (step, where we unmark the cell of the needed rook itself)
     * </p>
     *
     * @param dir {@code int[][]} is the matrix, where each line represents an x and y offset for 1 step to go.
     * @return {@code long[]} the final result (64 bitmasks to go through each cell)
     */
    public static long[] generateOffsetBitmasks(int[][] dir){
        long[] bitmasks = new long[64];
        // going through each cell
        for(int xy = 0; xy < 64; xy++){
            int x = xy % 8; int y = xy / 8;
            long res = 0;

            for (int[] offsets : dir){
                // notice how we skip the central cell (where the piece is positioned). We can use that to skip 1 step.
                for (int xOffset = offsets[0], yOffset = offsets[1];
                     0 <= x + xOffset && x + xOffset <= 7 && 0 <= y + yOffset && y + yOffset <= 7;
                     xOffset += offsets[0], yOffset += offsets[1]){ // stop going if it hits the border

                    long pos = 1L << (x + xOffset + 8 * (y + yOffset)); // put 1 where the piece can go
                    res |= pos; // merge it
                }
            }

            bitmasks[xy] = res; // add final mask
        }
        return bitmasks;
    }

    /** This function generates bitmasks for knights
     *
     * @return {@code long[]} the list of bitmasks, of cells knight can jump on
     */
    public static long[] generateKnightBitmasks(){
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
}
