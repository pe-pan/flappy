package net.panuska.tlappy;

import static net.panuska.tlappy.Constants.MUSHROOM;
import static net.panuska.tlappy.GameRule.KEY_DOWN;
import static net.panuska.tlappy.GameRule.KEY_FIRE;
import static net.panuska.tlappy.GameRule.KEY_RIGHT;
import static net.panuska.tlappy.GameRule.NO_KEY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;

public class MushroomTest {
    @Rule
    public final GameRule game = new GameRule();

    @Test
    public void fallsOneFieldInAStepOntoTheFloor() {
        game.start(new Level().mushroom(20, 1));

        game.play(4, NO_KEY);
        assertMushroomAt(20, 6);
        game.play(30, NO_KEY);
        assertMushroomAt(20, 20);
    }

    @Test
    public void isPickedUpByWalkingOverIt() {
        Scene scene = game.start(new Level().floor(3, 1, 37).mushroom(6, 2).mushroom(9, 2));

        game.play(3, KEY_RIGHT);
        assertEquals(0, scene.mushroomsPicked);
        game.play(1, KEY_RIGHT);
        assertEquals(1, scene.mushroomsPicked);
        game.play(5, KEY_RIGHT);
        assertEquals(2, scene.mushroomsPicked);
    }

    @Test
    public void isCrushedByABall() {
        Scene scene = game.start(new Level().floor(3, 1, 37).redBall(5, 1).mushroom(9, 2));

        game.play(20, KEY_RIGHT);
        assertTrue(scene.getChicken().x > 9);
        assertEquals(0, scene.mushroomsPicked);
    }

    @Test
    public void fliesInTheDirectionOfTheLastMoveAndFallsDown() {
        Scene scene = game.start(new Level().floor(7, 1, 37).mushroom(4, 6));
        game.play(5, KEY_DOWN);
        assertEquals(5, scene.getChicken().y);
        game.play(3, KEY_RIGHT);
        assertEquals("4, 5", scene.getChicken().x + ", " + scene.getChicken().y);
        assertEquals(1, scene.mushroomsPicked);

        game.play(1, KEY_FIRE);
        assertEquals(0, scene.mushroomsPicked);
        game.play(30, NO_KEY);
        assertMushroomAt(20, 6);
    }

    @Test
    public void stopsAtAWall() {
        Scene scene = game.start(new Level().floor(3, 1, 37).mushroom(4, 2).wall(11, 1));
        game.play(2, KEY_RIGHT);
        assertEquals(1, scene.mushroomsPicked);

        game.play(1, KEY_FIRE);
        game.play(30, NO_KEY);
        assertMushroomAt(10, 2);
    }

    @Test
    public void thrownDownFallsUnderFlappy() {
        Scene scene = game.start(new Level().floor(3, 3, 37).mushroom(3, 2));
        game.play(1, KEY_RIGHT);
        assertEquals(1, scene.mushroomsPicked);
        game.play(1, KEY_DOWN);

        game.play(1, KEY_FIRE);
        game.play(30, NO_KEY);
        assertMushroomAt(2, 20);
    }

    @Test
    public void oneIsThrownForEachPress() {
        Scene scene = game.start(new Level().floor(3, 1, 37).mushroom(4, 2).mushroom(5, 2).mushroom(6, 2));
        game.play(4, KEY_RIGHT);
        assertEquals(3, scene.mushroomsPicked);

        game.play(2, KEY_FIRE);
        assertEquals(1, scene.mushroomsPicked);
    }

    @Test
    public void putsABlueEnemyToSleepForAWhile() {
        Scene scene = game.start(new Level().floor(3, 1, 37).mushroom(4, 2).wall(17, 1).blueEnemy(13, 1));
        BlueEnemy enemy = scene.findBlueEnemy(0);
        game.play(2, KEY_RIGHT);
        game.playUntil(KEY_FIRE, () -> enemy.direction >= 2);
        int x = enemy.x;

        game.play(90, NO_KEY);
        assertEquals(x, enemy.x);
        game.playUntil(NO_KEY, () -> enemy.x != x);
    }

    @Test
    public void putsARedEnemyToSleepForAWhile() {
        Scene scene = game.start(new Level().floor(3, 1, 37).mushroom(4, 2).wall(17, 1).redEnemy(13, 1));
        RedEnemy enemy = scene.findRedEnemy(0);
        game.play(2, KEY_RIGHT);
        game.playUntil(KEY_FIRE, () -> enemy.sleepStatus != 0);
        int x = enemy.x;

        game.play(70, NO_KEY);
        assertEquals(x, enemy.x);
        game.playUntil(NO_KEY, () -> enemy.sleepStatus == 0);
    }

    @Test
    public void disappearsInASquashedBlueEnemy() {
        game.start(new Level().floor(5, 1, 37).mushroom(4, 4).blueEnemy(7, 2));
        BlueEnemy enemy = game.scene.findBlueEnemy(0);
        enemy.direction = 2; // asleep

        throwAMushroomAfter(enemy::crashBlueEnemy);

        assertMushrooms("");
    }

    @Test
    public void disappearsInASquashedRedEnemy() {
        game.start(new Level().floor(5, 1, 37).mushroom(4, 4).redEnemy(7, 2));
        RedEnemy enemy = game.scene.findRedEnemy(0);
        enemy.sleepStatus = 2;

        throwAMushroomAfter(() -> enemy.crashRedEnemy(7));

        assertMushrooms("");
    }

    private void throwAMushroomAfter(Runnable crash) {
        game.play(2, KEY_DOWN);
        game.play(2, KEY_RIGHT);
        assertEquals(1, game.scene.mushroomsPicked);

        crash.run();
        game.play(1, KEY_FIRE);
        game.play(8, NO_KEY);
        assertEquals(0, game.scene.mushroomsPicked);
    }

    private void assertMushroomAt(int x, int y) {
        assertMushrooms(x + ", " + y);
    }

    private void assertMushrooms(String positions) {
        StringBuilder found = new StringBuilder();
        byte[][] model = game.scene.getModel();
        for (int row = 0; row < model.length; row++) {
            for (int column = 0; column < model[row].length; column++) {
                if ((model[row][column] & 0xF0) == MUSHROOM) {
                    found.append(column).append(", ").append(row).append(' ');
                }
            }
        }
        assertEquals(positions, found.toString().trim());
    }
}
