package net.panuska.tlappy;

import static net.panuska.tlappy.Constants.BLUE_BALL;
import static net.panuska.tlappy.Constants.CHICKEN;
import static net.panuska.tlappy.Constants.RED_BALL;
import static net.panuska.tlappy.Constants.SPACE;
import static net.panuska.tlappy.GameRule.KEY_DOWN;
import static net.panuska.tlappy.GameRule.KEY_LEFT;
import static net.panuska.tlappy.GameRule.KEY_RIGHT;
import static net.panuska.tlappy.GameRule.KEY_UP;
import static net.panuska.tlappy.GameRule.NO_KEY;
import static net.panuska.tlappy.GameRule.STOPPED_BY_TEST;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;

/** How Flappy (Chicken in the code) walks and pushes balls. */
public class ChickenTest {
    @Rule
    public final GameRule game = new GameRule();

    @Test
    public void walksOneFieldInAStepAndDoesNotFall() {
        Scene scene = game.start(new Level());

        game.play(3, KEY_RIGHT);
        assertChickenAt(4, 1);
        game.play(5, KEY_DOWN);
        assertChickenAt(4, 6);
        game.play(2, KEY_LEFT);
        assertChickenAt(2, 6);
        game.play(1, KEY_UP);
        assertChickenAt(2, 5);
        game.play(10, NO_KEY);
        assertChickenAt(2, 5);

        assertEquals(SPACE, scene.getModel()[1][1]);
        for (int[] field : new int[][]{{2, 5}, {3, 5}, {2, 6}, {3, 6}}) {
            assertEquals(CHICKEN, scene.getModel()[field[1]][field[0]]);
        }
    }

    @Test
    public void downWithTheLeftHalfOnTheBlueBallDoesNothing() {
        Scene scene = game.start(new Level().blueBall(3, 3).floor(5, 3, 5).redBall(21, 19));

        game.play(3, KEY_RIGHT);
        game.play(20, KEY_DOWN);

        assertChickenAt(4, 1);
        assertNotNull(scene.findRedBall(0));
    }

    @Test
    public void stopsAtWalls() {
        game.start(new Level().wall(7, 1).wall(1, 7));

        game.play(20, KEY_RIGHT);
        assertChickenAt(5, 1);
        game.play(20, KEY_UP);
        assertChickenAt(5, 1);
        game.play(20, KEY_LEFT);
        assertChickenAt(1, 1);
        game.play(20, KEY_DOWN);
        assertChickenAt(1, 5);
    }

    @Test
    public void halfAWallIsEnoughToStopHim() {
        game.start(new Level().wall(7, 3));

        game.play(1, KEY_DOWN);
        game.play(20, KEY_RIGHT);
        assertChickenAt(5, 2);
    }

    @Test
    public void pushesABallToBothSides() {
        Scene scene = game.start(new Level().floor(3, 1, 37).redBall(9, 1));

        game.play(10, KEY_RIGHT);
        assertChickenAt(11, 1);
        assertBallAt(scene.findRedBall(0), 13, 1);
        assertEquals(RED_BALL, scene.getModel()[1][13]);
        assertEquals(SPACE, scene.getModel()[1][15]);
    }

    @Test
    public void pushesABallToTheLeft() {
        Scene scene = game.start(new Level().floor(5, 1, 37).redBall(5, 3));

        game.play(8, KEY_RIGHT);
        game.play(2, KEY_DOWN);
        assertChickenAt(9, 3);
        game.play(3, KEY_LEFT);
        assertChickenAt(6, 3);
        assertBallAt(scene.findRedBall(0), 4, 3);
    }

    @Test
    public void aRedBallPushedIntoAWallBreaks() {
        Scene scene = game.start(new Level().floor(3, 1, 37).redBall(5, 1).wall(9, 1));

        game.play(4, KEY_RIGHT);
        assertChickenAt(5, 1);
        assertNotNull(scene.findRedBall(0));
        game.play(5, KEY_RIGHT);
        assertNull(scene.findRedBall(0));
        assertChickenAt(7, 1);
    }

    @Test
    public void theBlueBallPushedIntoAWallStays() {
        Scene scene = game.start(new Level().floor(3, 1, 37).blueBall(5, 1).wall(9, 1));

        game.play(30, KEY_RIGHT);
        assertChickenAt(5, 1);
        assertBallAt(scene.findBlueBall(), 7, 1);
        assertEquals(BLUE_BALL, scene.getModel()[1][7]);
    }

    @Test
    public void twoBallsInARowCannotBePushed() {
        Scene scene = game.start(new Level().floor(3, 1, 37).blueBall(5, 1).redBall(7, 1));

        game.play(30, KEY_RIGHT);
        assertChickenAt(3, 1);
        assertBallAt(scene.findBlueBall(), 5, 1);
        assertBallAt(scene.findRedBall(0), 7, 1);
    }

    @Test
    public void aBallCannotBePushedUpOrDown() {
        Scene scene = game.start(new Level().floor(7, 1, 37).blueBall(1, 5));

        game.play(20, KEY_DOWN);
        assertChickenAt(1, 3);
        assertBallAt(scene.findBlueBall(), 1, 5);
    }

    @Test
    public void redBallsOnALedgeBreakWhenPushedFromBelow() {
        Level gap = new Level().wall(3, 5).wall(7, 5);
        assertBreakFromBelow(gap.redBall(4, 3), 1);
        assertBreakFromBelow(gap.redBall(6, 3), 2);
    }

    /** The gap between the ledges is as wide as Flappy; each ball lies over one half of him. */
    private void assertBreakFromBelow(Level level, int balls) {
        Scene scene = game.start(level);
        game.play(10, KEY_RIGHT);
        game.play(6, KEY_DOWN);
        game.play(6, KEY_LEFT);
        assertChickenAt(5, 7);
        game.play(2, KEY_UP);
        assertChickenAt(5, 5);
        for (int i = 0; i < balls; i++) {
            assertEquals(3, scene.findRedBall(i).y);
        }

        game.play(10, KEY_UP);
        for (int i = 0; i < balls; i++) {
            assertNull(scene.findRedBall(i));
        }
    }

    @Test
    public void escapeEndsTheScene() {
        game.start(new Level());

        assertEquals(STOPPED_BY_TEST, game.play(1, NO_KEY));
        assertEquals(0, game.play(1, GameRule.KEY_ESC));
    }

    private void assertChickenAt(int x, int y) {
        Chicken chicken = game.scene.getChicken();
        assertEquals(x + ", " + y, chicken.x + ", " + chicken.y);
    }

    private static void assertBallAt(Ball ball, int x, int y) {
        assertEquals(x + ", " + y, ball.x + ", " + ball.y);
    }
}
