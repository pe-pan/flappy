package net.panuska.tlappy;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;

/**
 * Flappy:
 * Original game created by dB-SOFT in 1984 for SHARP MZ-800 computer.
 * Java version by Petr Slechta, 2014.
 * Android version by Petr Panuska, 2017.
 *
 * The scenes are in scenes.bin, one after another. Each of them has:
 * <ul>
 *   <li>walls: 10 rows of 3 bytes; the highest bit is on the left and each of the first 19 is a block of 2x2 fields</li>
 *   <li>red balls, blue enemies, red enemies and mushrooms: for each kind their number, then x and y of each</li>
 *   <li>x and y of the blue ball, x and y of the blue area</li>
 * </ul>
 */
public class Scenes {
    private static final String FILE = "scenes.bin";
    private static final int WALLS = 10 * 3;
    private static final int KINDS_OF_OBJECTS = 4;
    private static final int BLUE_BALL_AND_AREA = 2 + 2;

    static final byte[][] data = load();

    private static byte[][] load() {
        byte[][] scenes = new byte[Constants.NUM_SCENES][];
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Scenes.class.getResourceAsStream(FILE)))) {
            for (int i = 0; i < scenes.length; i++) {
                scenes[i] = readScene(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + FILE, e);
        }
        return scenes;
    }

    private static byte[] readScene(DataInputStream in) throws IOException {
        ByteArrayOutputStream scene = new ByteArrayOutputStream();
        copy(in, scene, WALLS);
        for (int i = 0; i < KINDS_OF_OBJECTS; i++) {
            int number = in.readUnsignedByte();
            scene.write(number);
            copy(in, scene, 2 * number);
        }
        copy(in, scene, BLUE_BALL_AND_AREA);
        return scene.toByteArray();
    }

    private static void copy(DataInputStream in, ByteArrayOutputStream out, int length) throws IOException {
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        out.write(bytes, 0, length);
    }
}
