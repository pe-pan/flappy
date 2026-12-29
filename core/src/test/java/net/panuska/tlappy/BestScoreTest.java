package net.panuska.tlappy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/** The order of the best scores of a scene. */
public class BestScoreTest {
    /** The server sorts the last two the other way round: fewer attempts first, then the older score. */
    @Test
    public void theScoreDecidesFirstThenLivesThenAttemptsThenTheDate() {
        assertBetter(score(1010, 1, 1, 1), score(1000, 5, 9, 9));
        assertBetter(score(1000, 3, 1, 1), score(1000, 2, 9, 9));
        assertBetter(score(1000, 3, 8, 1), score(1000, 3, 7, 9));
        assertBetter(score(1000, 3, 8, 2), score(1000, 3, 8, 1));
    }

    @Test
    public void equalScoresAreNotBetterThanEachOther() {
        assertFalse(score(1000, 3, 8, 2).isBetter(score(1000, 3, 8, 2)));
    }

    @Test
    public void aSavedScoreIsReadBackWithoutThePlayersName() throws IOException, ClassNotFoundException {
        BestScore saved = new BestScore(1230, 4, 17, 1_480_000_000_000L, "player-id");
        saved.setPlayerName("Somebody");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            saved.writeExternal(out);
        }

        BestScore read = new BestScore(new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        assertEquals(1230, read.getScore());
        assertEquals(4, read.getLives());
        assertEquals(17, read.getAttempts());
        assertEquals(1_480_000_000_000L, read.getDate());
        assertEquals("player-id", read.getPlayerId());
        assertEquals("Newbie", read.getPlayerName());
    }

    private static BestScore score(int score, int lives, int attempts, long date) {
        return new BestScore(score, lives, attempts, date, "player-id");
    }

    private static void assertBetter(BestScore better, BestScore worse) {
        assertTrue(better + " > " + worse, better.isBetter(worse));
        assertFalse(worse + " < " + better, worse.isBetter(better));
    }
}
