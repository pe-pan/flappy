package net.panuska.tlappy;

import static net.panuska.tlappy.GameRule.KEY_DOWN;
import static net.panuska.tlappy.GameRule.KEY_RIGHT;
import static net.panuska.tlappy.GameRule.NO_KEY;
import static net.panuska.tlappy.GameRule.STOPPED_BY_TEST;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;

/** Falling balls and what they hit. */
public class BallTest {
    @Rule
    public final GameRule game = new GameRule();

    @Test
    public void fallsTwoFieldsInAStepOntoTheFloor() {
        Scene scene = game.start(new Level().redBall(11, 1));

        game.play(0, NO_KEY);
        assertEquals(3, scene.findRedBall(0).y);
        game.play(1, NO_KEY);
        assertEquals(7, scene.findRedBall(0).y);
        game.play(20, NO_KEY);
        assertEquals(19, scene.findRedBall(0).y);
        assertEquals(11, scene.findRedBall(0).x);
    }

    @Test
    public void staysOnHalfAFloorAndOnAnotherBall() {
        Scene scene = game.start(new Level().wall(11, 11).redBall(12, 1).redBall(12, 5).redBall(21, 1));

        game.play(20, NO_KEY);
        assertEquals(9, scene.findRedBall(1).y);
        assertEquals(7, scene.findRedBall(0).y);
        assertEquals(19, scene.findRedBall(2).y);
    }

    @Test
    public void killsBlueEnemiesForMoreAndMorePoints() {
        Scene scene = game.start(cage(new Level().redBall(11, 1).blueEnemy(11, 15).blueEnemy(11, 19)));

        game.play(20, NO_KEY);
        assertNull(scene.findBlueEnemy(0));
        assertNull(scene.findBlueEnemy(1));
        assertEquals(30 + 60, Main.score);
        assertEquals(30 + 60, game.screen.score());
        assertEquals(19, scene.findRedBall(0).y);
    }

    @Test
    public void killsRedEnemiesForMorePoints() {
        Scene scene = game.start(cage(new Level().blueBall(11, 1).redEnemy(11, 19)));

        game.play(20, NO_KEY);
        assertNull(scene.findRedEnemy(0));
        assertEquals(50, Main.score);
        assertEquals(19, scene.findBlueBall().y);
    }

    @Test
    public void pointsStartAgainAfterTheBallHasLanded() {
        Scene scene = game.start(new Level().floor(5, 1, 7)
                .redBall(5, 1).blueEnemy(5, 3)                                  // the ball falls on this one at once
                .blueEnemy(9, 19).wall(7, 19).wall(11, 19));                    // and is pushed down on this one
        game.play(10, KEY_DOWN);
        assertEquals(30, Main.score);

        game.playUntil(KEY_RIGHT, () -> scene.findBlueEnemy(1) == null);
        assertEquals(30 + 30, Main.score);
    }

    @Test
    public void killsFlappyWhoTakesAwayWhatItStandsOn() {
        Scene scene = game.start(new Level().floor(5, 1, 37).redBall(5, 3).redBall(5, 1));
        game.play(2, KEY_DOWN);

        assertEquals(STOPPED_BY_TEST, game.play(3, KEY_RIGHT));
        assertEquals(0, scene.getChicken().chickenEaten);
        assertEquals(Main.NORMAL_WAIT, game.playToTheEnd(KEY_RIGHT));
        assertNotEquals(0, scene.getChicken().chickenEaten);
    }

    /** A shaft of 2 fields where enemies cannot walk away. */
    private static Level cage(Level level) {
        for (int y = 11; y <= 19; y += 2) {
            level.wall(9, y).wall(13, y);
        }
        return level;
    }
}
