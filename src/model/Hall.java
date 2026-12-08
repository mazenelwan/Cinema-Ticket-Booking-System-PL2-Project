package model;

/**
 * A screening room. seatGrid[row][col] is true where a physical seat exists
 * (false = aisle or removed seat). Reservations are per show, not per hall.
 */
public final class Hall {
    private final String id;
    private String name;
    private boolean[][] seatGrid;

    public Hall(String id, String name, boolean[][] seatGrid) {
        this.id = id;
        this.name = name;
        setSeatGrid(seatGrid);
    }

    /** Builds a rectangular grid with every seat present. */
    public static boolean[][] fullGrid(int rows, int cols) {
        boolean[][] grid = new boolean[rows][cols];
        for (boolean[] row : grid) {
            java.util.Arrays.fill(row, true);
        }
        return grid;
    }

    /** Seat label such as "C7": row letter followed by 1-based column. */
    public static String seatLabel(int row, int col) {
        return String.valueOf((char) ('A' + row)) + (col + 1);
    }

    public boolean hasSeat(String label) {
        for (int r = 0; r < getRows(); r++) {
            for (int c = 0; c < getColumns(); c++) {
                if (seatGrid[r][c] && seatLabel(r, c).equals(label)) {
                    return true;
                }
            }
        }
        return false;
    }

    public int getTotalSeats() {
        int count = 0;
        for (boolean[] row : seatGrid) {
            for (boolean seat : row) {
                if (seat) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Defensive copy keeps the array encapsulated. */
    public boolean[][] getSeatGrid() {
        boolean[][] copy = new boolean[seatGrid.length][];
        for (int i = 0; i < seatGrid.length; i++) {
            copy[i] = seatGrid[i].clone();
        }
        return copy;
    }

    public void setSeatGrid(boolean[][] grid) {
        boolean[][] copy = new boolean[grid.length][];
        for (int i = 0; i < grid.length; i++) {
            copy[i] = grid[i].clone();
        }
        this.seatGrid = copy;
    }

    public int getRows() { return seatGrid.length; }
    public int getColumns() { return seatGrid[0].length; }
    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    @Override
    public String toString() { return name + " (" + getTotalSeats() + " seats)"; }
}
