package net.panuska.tlappy;

import static net.panuska.tlappy.Constants.BLUE_WALL;
import static net.panuska.tlappy.Constants.MUSHROOM;
import static net.panuska.tlappy.Constants.NUM_SCENES;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** The 200 levels and the scene keys that open them. */
public class ScenesTest {
    @Rule
    public final GameRule game = new GameRule();

    @Test
    public void allLevelsAreSetUpAsTheirDataSay() {
        assertEquals(NUM_SCENES, Scenes.data.length + Scenes2.data.length);
        for (int number = 1; number <= NUM_SCENES; number++) {
            byte[] data = number <= 100 ? Scenes.data[number - 1] : Scenes2.data[number - 101];
            Scene scene = new Scene(number);
            scene.showScene(false);

            int next = 30;                                          // the walls come first
            int redBalls = data[next++];
            for (int i = 0; i < redBalls; i++, next += 2) {
                assertAt(number, data, next, scene.findRedBall(i));
            }
            int enemies = data[next++];
            for (int i = 0; i < enemies; i++, next += 2) {
                assertAt(number, data, next, scene.findBlueEnemy(i));
            }
            enemies = data[next++];
            for (int i = 0; i < enemies; i++, next += 2) {
                assertAt(number, data, next, scene.findRedEnemy(i));
            }
            int mushrooms = data[next++];
            for (int i = 0; i < mushrooms; i++, next += 2) {
                assertEquals("Scene " + number, MUSHROOM, scene.getModel()[data[next + 1]][data[next]]);
            }
            assertAt(number, data, next, scene.findBlueBall());
            next += 2;
            assertEquals("Scene " + number, BLUE_WALL, scene.getModel()[data[next + 1]][data[next]]);
            assertEquals("Scene " + number, BLUE_WALL, scene.getModel()[data[next + 1]][data[next] + 1]);
            assertEquals("Scene " + number, next + 2, data.length);
        }
    }

    private static void assertAt(int number, byte[] data, int position, Moveable object) {
        assertEquals("Scene " + number, data[position] + ", " + data[position + 1], object.x + ", " + object.y);
    }

    @Test
    public void eachSceneKeyOpensItsFiveScenes() {
        Device.keyboard = new Keyboard() {
            @Override
            void clear() { // the last thing before the game waits for the space bar
                super.clear();
                keyDown(GameRule.KEY_FIRE);
            }
        };
        Set<String> keys = new HashSet<>();
        for (int group = 1; group <= NUM_SCENES / 5; group++) {
            String key = new Scene(1).printPassword(group);
            assertEquals(group - 1, Scene.checkPass(key));
            assertEquals(key, game.screen.text(22, 11));
            assertTrue(key, keys.add(key));
        }
    }

    @Test
    public void otherSceneKeysOpenNothing() {
        assertEquals(0, Scene.checkPass("shiba"));
        assertEquals(39, Scene.checkPass("OKU-H"));
        assertEquals(-1, Scene.checkPass("SHIBA"));
        assertEquals(-1, Scene.checkPass("shiba "));
        assertEquals(-1, Scene.checkPass(""));
    }
}
