package net.panuska.tlappy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

import org.junit.rules.ExternalResource;

import java.lang.reflect.Field;
import java.util.Random;
import java.util.function.BooleanSupplier;

/** Runs the real game loop without a phone, without the waiting between the steps and with repeatable chance. */
class GameRule extends ExternalResource {
    static final int NO_KEY = 0;
    static final int KEY_LEFT = 37;
    static final int KEY_UP = 38;
    static final int KEY_RIGHT = 39;
    static final int KEY_DOWN = 40;
    static final int KEY_FIRE = 32;
    static final int KEY_ESC = 27;

    /** The state gameLoop() returns when a test has ended it; the game itself knows no such state. */
    static final int STOPPED_BY_TEST = 99;

    private final byte[][] originalLevels = Scenes.data.clone();
    final SilentScreen screen = new SilentScreen();
    Scene scene;
    private int heldKey;

    @Override
    protected void before() {
        Device.vram = screen;
        Device.keyboard = Keyboard.getInstance();
        Device.keyboard.clear();
        Device.music = mock(Music.class);
        Main.score = 0;
        Main.previousScore = 0;
        Main.lives = 5;
        Main.setState(Main.NORMAL_WAIT);
        seedChance(1);
    }

    @Override
    protected void after() {
        System.arraycopy(originalLevels, 0, Scenes.data, 0, originalLevels.length);
        Main.setState(Main.NORMAL_WAIT);
        screen.onRefresh = () -> { };
    }

    void use(int sceneNo, Level level) {
        Scenes.data[sceneNo - 1] = level.toBytes();
    }

    /** Starts the level with Flappy out of his home at 1, 1. */
    Scene start(Level level) {
        use(1, level);
        return start(1);
    }

    Scene start(int sceneNo) {
        scene = new Scene(sceneNo);
        scene.showScene(false);
        screen.onRefresh = GameRule::skipWaiting;
        scene.chickenOutOfHome(1);
        return scene;
    }

    /**
     * Plays one step without a key, as gameLoop() forgets the keys pressed before it, and then the given number of
     * steps with the key held. Returns what gameLoop() did: STOPPED_BY_TEST when the scene goes on.
     */
    int play(int steps, int key) {
        int[] refreshes = {0};
        return loop(key, () -> ++refreshes[0] == 2 * (steps + 1));
    }

    /** Plays with the key held until the condition is true after a step. */
    void playUntil(int key, BooleanSupplier end) {
        int[] refreshes = {0};
        int result = loop(key, () -> {
            assertTrue("Still waiting after 5000 steps", ++refreshes[0] <= 10_000);
            return refreshes[0] % 2 == 0 && end.getAsBoolean();
        });
        assertEquals("The scene has ended too soon", STOPPED_BY_TEST, result);
    }

    /** Plays with the key held until the scene ends by itself and returns what gameLoop() did. */
    int playToTheEnd(int key) {
        return loop(key, () -> false);
    }

    private int loop(int key, BooleanSupplier end) {
        heldKey = NO_KEY;
        screen.onRefresh = () -> {
            skipWaiting();
            hold(key);
            if (end.getAsBoolean()) {
                Main.setState(STOPPED_BY_TEST);
            }
        };
        Main.setState(Main.NORMAL_WAIT);
        return scene.gameLoop();
    }

    void hold(int key) {
        if (key == heldKey) {
            return;
        }
        if (heldKey != NO_KEY) {
            Device.keyboard.keyUp(heldKey);
        }
        if (key != NO_KEY) {
            Device.keyboard.keyDown(key);
        }
        heldKey = key;
    }

    /** Main.wait() leaves out the time that has passed since it was called last. */
    static void skipWaiting() {
        try {
            Field lastTimePoint = Main.class.getDeclaredField("lastTimePoint");
            lastTimePoint.setAccessible(true);
            lastTimePoint.setLong(null, System.nanoTime() - 3_600_000_000_000L);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** The enemies decide by Math.random(). */
    static void seedChance(long seed) {
        try {
            Math.random();
            Field random = Class.forName("java.lang.Math$RandomNumberGeneratorHolder")
                    .getDeclaredField("randomNumberGenerator");
            random.setAccessible(true);
            ((Random) random.get(null)).setSeed(seed);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
