package net.panuska.tlappy;

import static net.panuska.tlappy.Constants.DOWN;
import static net.panuska.tlappy.Constants.FIRE;
import static net.panuska.tlappy.Constants.LEFT;
import static net.panuska.tlappy.Constants.RIGHT;
import static net.panuska.tlappy.Constants.UP;
import static net.panuska.tlappy.GameRule.KEY_DOWN;
import static net.panuska.tlappy.GameRule.KEY_FIRE;
import static net.panuska.tlappy.GameRule.KEY_LEFT;
import static net.panuska.tlappy.GameRule.KEY_RIGHT;
import static net.panuska.tlappy.GameRule.KEY_UP;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** What the game reads once in each step. */
public class KeyboardTest {
    private static final int NOTHING = 0;
    private final Keyboard keyboard = new Keyboard();

    @Test
    public void aHeldKeyWorksInEachStep() {
        keyboard.keyDown(KEY_LEFT);
        assertAction(LEFT);
        assertAction(LEFT);

        keyboard.keyUp(KEY_LEFT);
        assertAction(NOTHING);
    }

    @Test
    public void aTapBetweenTwoStepsIsNotLost() {
        int[][] keysAndActions = {{KEY_UP, UP}, {KEY_DOWN, DOWN}, {KEY_LEFT, LEFT}, {KEY_RIGHT, RIGHT},
                {KEY_FIRE, FIRE}};
        for (int[] keyAndAction : keysAndActions) {
            keyboard.keyDown(keyAndAction[0]);
            keyboard.keyUp(keyAndAction[0]);

            assertAction(keyAndAction[1]);
            assertAction(NOTHING);
        }
    }

    @Test
    public void firingGoesFirstAndKeepsTheDirection() {
        keyboard.keyDown(KEY_LEFT);
        assertAction(LEFT);

        keyboard.keyDown(KEY_FIRE);
        keyboard.keyUp(KEY_FIRE);
        assertAction(FIRE);
        assertEquals(LEFT, keyboard.lastUserAction);
        assertAction(LEFT);
    }

    @Test
    public void upAndDownGoBeforeLeftAndRight() {
        keyboard.keyDown(KEY_RIGHT);
        keyboard.keyDown(KEY_DOWN);
        assertAction(DOWN);

        keyboard.keyUp(KEY_DOWN);
        assertAction(RIGHT);
    }

    @Test
    public void clearForgetsHeldKeysAndTaps() {
        keyboard.keyDown(KEY_RIGHT);
        keyboard.keyDown(KEY_FIRE);
        assertTrue(keyboard.spaceKey());

        keyboard.clear();
        assertFalse(keyboard.spaceKey());
        assertAction(NOTHING);
    }

    private void assertAction(int expected) {
        keyboard.userAction();
        assertEquals(expected, keyboard.userAction);
    }
}
