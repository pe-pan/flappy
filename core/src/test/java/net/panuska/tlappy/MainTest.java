package net.panuska.tlappy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The way from scene to scene and what the application is told about it. */
public class MainTest {
    private static final Level WON_AT_ONCE = new Level().blueBall(21, 1).blueArea(21, 21);
    private static final Level LOST_AT_ONCE = new Level().blueEnemy(3, 1);

    @Rule
    public final GameRule game = new GameRule();
    private final List<String> events = new ArrayList<>();
    private int stateAfterGameOver = Main.EXIT_GAME;
    private Main main;

    @Before
    public void setUp() {
        main = Main.getInstance(null);
        game.screen.onRefresh = GameRule::skipWaiting;
    }

    @Test
    public void aFinishedSceneIsReportedAndTheNextOneStarts() {
        for (int scene = 1; scene <= 3; scene++) {
            game.use(scene, WON_AT_ONCE);
        }
        play(1, 700, 4, 4);

        int score = 1140;
        assertEquals(List.of("game 1", "life 1", "finished 1: " + score + " with 4", "life 2",
                "finished 2: " + score + " with 4", "life 3", "finished 3: " + score + " with 4", "life 4"), events);
        assertEquals(700 + 3 * score, Main.previousScore);
    }

    @Test
    public void aLostSceneCostsALifeAndTheLastOneEndsTheGame() {
        game.use(7, LOST_AT_ONCE);
        play(7, 0, 3, 8);

        assertEquals(List.of("game 7", "life 7", "life 7", "life 7", "over"), events);
        assertEquals(0, Main.lives);
    }

    @Test
    public void theLostSceneCanBePlayedAgainAfterGameOver() {
        game.use(1, WON_AT_ONCE);
        game.use(2, LOST_AT_ONCE);
        stateAfterGameOver = Main.LOOSE_LIFE;
        play(1, 0, 1, 3);

        assertEquals(List.of("game 1", "life 1", "finished 1: 1140 with 1", "life 2", "over",
                "game 2", "life 2", "over"), events);
    }

    @Test
    public void escapeInAGameCostsALife() {
        game.use(1, new Level());
        game.screen.onRefresh = () -> {
            GameRule.skipWaiting();
            Device.keyboard.keyDown(GameRule.KEY_ESC);
        };
        play(1, 0, 2, 2);

        assertEquals(List.of("game 1", "life 1", "life 1", "over"), events);
    }

    @Test
    public void theSceneKeyIsShownAfterEachFifthScene() {
        confirmSceneKeys();
        game.use(9, WON_AT_ONCE);
        play(9, 0, 5, 10);
        assertNull(shownSceneKey());

        game.screen.onRefresh = GameRule::skipWaiting;
        game.use(10, WON_AT_ONCE);
        play(10, 0, 5, 11);
        assertEquals("MegmI", shownSceneKey());
    }

    @Test(timeout = 10_000)
    public void theGameCanBeLeftWhenTheSceneKeyIsShown() {
        game.use(5, WON_AT_ONCE);
        game.screen.onRefresh = () -> {
            GameRule.skipWaiting();
            if (shownSceneKey() != null) {
                Main.setState(Main.EXIT_GAME);
            }
        };
        play(5, 0, 5, 6);

        assertEquals(List.of("game 5", "life 5", "finished 5: 1140 with 5"), events);
    }

    @Test(timeout = 10_000)
    public void theGameEndsAfterTheLastScene() {
        confirmSceneKeys();
        game.use(200, WON_AT_ONCE);
        play(200, 0, 5, 201);

        assertEquals(List.of("game 200", "life 200", "finished 200: 1140 with 5", "all finished"), events);
    }

    private void confirmSceneKeys() {
        Device.keyboard = new Keyboard() {
            @Override
            void clear() { // the last thing before the game waits for the space bar
                super.clear();
                keyDown(GameRule.KEY_FIRE);
            }
        };
    }

    private String shownSceneKey() {
        return game.screen.text(22, 11);
    }

    /** Plays until the game is over or the scene to leave in starts. */
    private void play(int scene, int previousScore, int lives, int leaveIn) {
        main.listener = new Main.Listener() {
            @Override
            public int[] gameStarting(int scNo) {
                events.add("game " + scNo);
                return new int[]{previousScore, lives};
            }

            @Override
            public void newLife(int scNo) {
                events.add("life " + scNo);
                if (scNo == leaveIn) {
                    Main.setState(Main.EXIT_GAME);
                }
            }

            @Override
            public void gameFinished(int scNo, int score, int lives, int time) {
                events.add("finished " + scNo + ": " + score + " with " + lives);
            }

            @Override
            public void gameOver() {
                events.add("over");
                Main.setState(stateAfterGameOver);
                stateAfterGameOver = Main.EXIT_GAME;
            }

            @Override
            public void allScenesFinished() {
                events.add("all finished");
            }
        };
        main.game(scene);
    }
}
