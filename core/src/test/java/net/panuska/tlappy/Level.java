package net.panuska.tlappy;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds the data of a level in the format of the original game. Positions are those of Scene.getModel(): x 0-39,
 * y 0-21 with the outer wall included. Flappy starts at 1, 1; balls and enemies are 2x2, mushrooms 1x1.
 */
class Level {
    private final boolean[][] walls = new boolean[10][19];
    private final List<int[]> redBalls = new ArrayList<>();
    private final List<int[]> blueEnemies = new ArrayList<>();
    private final List<int[]> redEnemies = new ArrayList<>();
    private final List<int[]> mushrooms = new ArrayList<>();
    private int[] blueBall = {37, 19};
    private int[] blueArea = {1, 21};

    /** Walls are made of 2x2 blocks, so x and y must be odd. */
    Level wall(int x, int y) {
        if (x % 2 == 0 || y % 2 == 0) {
            throw new IllegalArgumentException("No wall block starts at " + x + ", " + y);
        }
        walls[y / 2][x / 2] = true;
        return this;
    }

    Level floor(int y, int fromX, int toX) {
        for (int x = fromX; x <= toX; x += 2) {
            wall(x, y);
        }
        return this;
    }

    Level redBall(int x, int y) {
        redBalls.add(new int[]{x, y});
        return this;
    }

    Level blueEnemy(int x, int y) {
        blueEnemies.add(new int[]{x, y});
        return this;
    }

    Level redEnemy(int x, int y) {
        redEnemies.add(new int[]{x, y});
        return this;
    }

    Level mushroom(int x, int y) {
        mushrooms.add(new int[]{x, y});
        return this;
    }

    Level blueBall(int x, int y) {
        blueBall = new int[]{x, y};
        return this;
    }

    Level blueArea(int x, int y) {
        blueArea = new int[]{x, y};
        return this;
    }

    byte[] toBytes() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (boolean[] row : walls) {
            int bits = 0;
            for (int i = 0; i < row.length; i++) {
                if (row[i]) {
                    bits |= 0x800000 >> i;
                }
            }
            out.write(bits >> 16);
            out.write(bits >> 8);
            out.write(bits);
        }
        for (List<int[]> objects : List.of(redBalls, blueEnemies, redEnemies, mushrooms)) {
            out.write(objects.size());
            for (int[] position : objects) {
                out.write(position[0]);
                out.write(position[1]);
            }
        }
        for (int[] position : List.of(blueBall, blueArea)) {
            out.write(position[0]);
            out.write(position[1]);
        }
        return out.toByteArray();
    }
}
