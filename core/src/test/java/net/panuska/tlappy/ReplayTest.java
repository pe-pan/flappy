package net.panuska.tlappy;

import static org.junit.Assert.assertEquals;

import org.junit.Rule;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.zip.CRC32;

/**
 * Plays every scene with the same keys and the same chance, and compares the whole course of the game with the
 * recorded one. It fails on a change of the rules, wanted or not, if the keys reach the situation, and does not say
 * which rule it was.
 */
public class ReplayTest {
    private static final String RECORDING = "replay.txt";
    private static final int STEPS = 600;
    private static final int[] KEYS = {GameRule.KEY_LEFT, GameRule.KEY_UP, GameRule.KEY_RIGHT, GameRule.KEY_DOWN,
            GameRule.KEY_RIGHT, GameRule.KEY_LEFT, GameRule.KEY_FIRE, GameRule.NO_KEY};

    @Rule
    public final GameRule game = new GameRule();
    private int stepsLeft;

    @Test
    public void allScenesPlayAsRecorded() throws IOException {
        List<String> played = new ArrayList<>();
        for (int sceneNo = 1; sceneNo <= Constants.NUM_SCENES; sceneNo++) {
            played.add(play(sceneNo));
        }
        File file = new File("build", RECORDING).getAbsoluteFile();
        file.getParentFile().mkdirs();
        try (PrintWriter out = new PrintWriter(file, "UTF-8")) {
            played.forEach(line -> out.print(line + "\n"));
        }
        List<String> different = new ArrayList<>(played);
        different.removeAll(recorded());
        assertEquals("These scenes play differently. If that is wanted, copy " + file
                + " to src/test/resources", List.of(), different);
        assertEquals(recorded(), played);
    }

    /** Returns the scene number, the number of attempts Flappy needed for all the steps and a checksum of the game. */
    private String play(int sceneNo) {
        GameRule.seedChance(sceneNo);
        Random keys = new Random(sceneNo);
        CRC32 course = new CRC32();
        stepsLeft = STEPS;
        int attempts = 0;
        while (stepsLeft > 0) {
            attempts++;
            Main.score = 0;
            game.start(sceneNo);
            game.screen.onRefresh = new Runnable() {
                private boolean endOfStep;

                @Override
                public void run() {
                    GameRule.skipWaiting();
                    for (byte[] row : game.scene.getModel()) {
                        course.update(row);
                    }
                    course.update(game.scene.mushroomsPicked);
                    course.update(game.scene.getChicken().chickenEaten);
                    course.update(Main.score);
                    course.update(Main.score >> 8);
                    if (endOfStep) {
                        if (stepsLeft % 4 == 0) {
                            game.hold(KEYS[keys.nextInt(KEYS.length)]);
                        }
                        if (--stepsLeft == 0) {
                            Main.setState(GameRule.STOPPED_BY_TEST);
                        }
                    }
                    endOfStep = !endOfStep;
                }
            };
            Main.setState(Main.NORMAL_WAIT);
            game.hold(GameRule.NO_KEY);
            course.update(game.scene.gameLoop());
        }
        return String.format("%03d %d %08x", sceneNo, attempts, course.getValue());
    }

    private static List<String> recorded() throws IOException {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                ReplayTest.class.getResourceAsStream("/" + RECORDING), StandardCharsets.UTF_8))) {
            return in.lines().collect(Collectors.toList());
        }
    }
}
