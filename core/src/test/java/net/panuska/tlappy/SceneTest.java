package net.panuska.tlappy;

import static net.panuska.tlappy.GameRule.KEY_DOWN;
import static net.panuska.tlappy.GameRule.KEY_RIGHT;
import static net.panuska.tlappy.GameRule.NO_KEY;
import static net.panuska.tlappy.GameRule.STOPPED_BY_TEST;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;

/** When a scene ends and what score it gives. */
public class SceneTest {
    private static final int FINISHED = 1;

    @Rule
    public final GameRule game = new GameRule();

    @Test
    public void theBlueBallOnTheBlueAreaFinishesTheScene() {
        game.start(new Level().blueBall(21, 1).blueArea(21, 21));

        assertEquals(FINISHED, game.playToTheEnd(NO_KEY));
        assertEquals(19, game.scene.findBlueBall().y);
    }

    @Test
    public void theBlueBallBesideTheBlueAreaDoesNot() {
        game.start(new Level().blueBall(21, 1).blueArea(22, 21).redBall(30, 1));

        assertEquals(STOPPED_BY_TEST, game.play(100, NO_KEY));
        assertEquals(19, game.scene.findBlueBall().y);
    }

    @Test
    public void aRedBallOnTheBlueAreaDoesNot() {
        game.start(new Level().redBall(21, 1).blueArea(21, 21));

        assertEquals(STOPPED_BY_TEST, game.play(100, NO_KEY));
        assertEquals(19, game.scene.findRedBall(0).y);
    }

    @Test
    public void theRemainingTimeGivesTenPointsForEachThirteen() {
        game.start(new Level().blueBall(21, 1).blueArea(21, 21));

        game.play(7, NO_KEY);
        int timeBeforeTheLastStep = game.screen.time();
        assertEquals(1492, timeBeforeTheLastStep);
        assertEquals(FINISHED, game.playToTheEnd(NO_KEY));
        assertEquals((timeBeforeTheLastStep - 1) / 13 * 10, Main.score);
        assertEquals(0, game.screen.time());
    }

    @Test
    public void eachMushroomLeftGivesTenPoints() {
        Level level = new Level().floor(3, 1, 37).blueBall(9, 1).blueArea(13, 3);
        game.start(level);
        assertEquals(FINISHED, game.playToTheEnd(KEY_RIGHT));
        int without = Main.score;

        Main.score = 0;
        game.start(level.mushroom(4, 2).mushroom(5, 2));
        assertEquals(FINISHED, game.playToTheEnd(KEY_RIGHT));
        assertEquals(without + 20, Main.score);
        assertEquals(0, game.scene.mushroomsPicked);
    }

    @Test
    public void theScreenShowsTheScoreOfAllScenes() {
        Main.previousScore = 5000;
        game.start(new Level().blueBall(21, 1).blueArea(21, 21));
        assertEquals(5000, game.screen.score());

        game.playToTheEnd(NO_KEY);
        assertEquals(5000 + Main.score, game.screen.score());
    }

    @Test
    public void theSceneIsLostWhenTimeRunsOut() {
        game.start(new Level());

        assertEquals(STOPPED_BY_TEST, game.play(1498, NO_KEY));
        assertEquals(1, game.screen.time());
        assertEquals(0, game.scene.getChicken().chickenEaten);
        assertEquals(Main.NORMAL_WAIT, game.playToTheEnd(NO_KEY));
        assertEquals(0, Main.score);
    }

    @Test
    public void aDeadFlappyDoesNotFinishTheScene() {
        Scene scene = game.start(new Level().blueBall(21, 1).blueArea(21, 21).blueEnemy(3, 1));

        assertEquals(Main.NORMAL_WAIT, game.playToTheEnd(NO_KEY));
        assertTrue(scene.getChicken().chickenEaten != 0);
        assertEquals(0, Main.score);
    }

    @Test
    public void theGameSpeedDoesNotChangeTheTimeOfAStep() {
        int speed = Scene.gameSpeed;
        try {
            Scene.gameSpeed = 0;
            game.start(new Level());
            game.play(9, KEY_DOWN);
            assertEquals(1500 - 10, game.screen.time());
        } finally {
            Scene.gameSpeed = speed;
        }
    }
}
