package net.panuska.tlappy;

import static net.panuska.tlappy.GameRule.KEY_RIGHT;
import static net.panuska.tlappy.GameRule.NO_KEY;
import static net.panuska.tlappy.GameRule.STOPPED_BY_TEST;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;

public class EnemyTest {
    @Rule
    public final GameRule game = new GameRule();

    @Test
    public void aBlueEnemyFiveFieldsAwayGoesStraightForFlappy() {
        Scene scene = game.start(new Level().blueEnemy(6, 1));

        game.play(1, NO_KEY);
        assertEquals(4, scene.findBlueEnemy(0).x);
        assertEquals(STOPPED_BY_TEST, game.play(0, NO_KEY));
        assertEquals(3, scene.findBlueEnemy(0).x);
        assertEquals(Main.NORMAL_WAIT, game.playToTheEnd(NO_KEY));
        assertTrue(scene.getChicken().chickenEaten != 0);
    }

    @Test
    public void aBlueEnemyStaysInItsRowBetweenTheWalls() {
        Scene scene = game.start(new Level().wall(9, 11).wall(21, 11).blueEnemy(15, 11));
        BlueEnemy enemy = scene.findBlueEnemy(0);

        int[] range = {enemy.x, enemy.x};
        game.playUntil(NO_KEY, () -> {
            assertEquals(11, enemy.y);
            range[0] = Math.min(range[0], enemy.x);
            range[1] = Math.max(range[1], enemy.x);
            return game.screen.time() == 500;
        });
        assertEquals("11-19", range[0] + "-" + range[1]);
    }

    @Test
    public void walkingIntoAnEnemyKillsFlappy() {
        Scene scene = game.start(new Level().floor(3, 1, 37).wall(9, 1).blueEnemy(7, 1));
        scene.findBlueEnemy(0).direction = 2; // asleep

        assertEquals(Main.NORMAL_WAIT, game.playToTheEnd(KEY_RIGHT));
        assertEquals(5, scene.getChicken().x);
    }

    @Test
    public void aRedEnemyFindsFlappyInTheOpen() {
        Scene scene = game.start(new Level().redEnemy(30, 15));

        assertEquals(Main.NORMAL_WAIT, game.playToTheEnd(NO_KEY));
        assertTrue(scene.getChicken().chickenEaten != 0);
        assertTrue("caught by time, not by the enemy", game.screen.time() > 1000);
    }

    @Test
    public void aRedEnemyCannotLeaveACage() {
        Level level = new Level().floor(9, 9, 17).floor(17, 9, 17).redEnemy(13, 13);
        for (int y = 11; y <= 15; y += 2) {
            level.wall(9, y).wall(17, y);
        }
        Scene scene = game.start(level);
        RedEnemy enemy = scene.findRedEnemy(0);

        game.playUntil(NO_KEY, () -> {
            assertTrue(enemy.x + ", " + enemy.y, enemy.x >= 11 && enemy.x <= 15 && enemy.y >= 11 && enemy.y <= 15);
            return game.screen.time() == 500;
        });
    }
}
