package net.panuska.tlappy;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import android.content.SharedPreferences;
import android.util.SparseIntArray;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The player's progress: lives, scores, open scenes and settings. Scores are stored under the number of the scene
 * less one, all other methods take the number itself. The names of the files and of the values are those on the
 * phones of the players, so the tests spell them out.
 */
public class ProgressTest {
    private final Map<String, MemoryPreferences> files = new HashMap<>();
    private final BestScoreService service = mock(BestScoreService.class);
    private TlappyActivity activity;

    @Before
    public void setUp() throws ReflectiveOperationException {
        TlappyActivity.bestScoreService = service;
        startAgain();
    }

    @After
    public void tearDown() throws ReflectiveOperationException {
        TlappyActivity.bestScoreService = null;
        startAgain();
    }

    /** A new process of the game: only the files are left. */
    private void startAgain() throws ReflectiveOperationException {
        ScreenScore.initialized = false;
        Arrays.fill(ScreenScore.screenScores, null);
        Field playerId = TlappyActivity.class.getDeclaredField("playerId");
        playerId.setAccessible(true);
        playerId.set(null, null);
        activity = new TlappyActivity() {
            @Override
            public SharedPreferences getSharedPreferences(String name, int mode) {
                return file(name);
            }
        };
        activity.loadScoreDetails();
    }

    private MemoryPreferences file(String name) {
        return files.computeIfAbsent(name, key -> new MemoryPreferences());
    }

    @Test
    public void theFirstSceneStartsWithFiveLivesAndNoScore() {
        assertArrayEquals(new int[]{0, 5}, activity.loadScore(1));
    }

    @Test
    public void aSceneStartsWithTheScoresOfAllScenesBeforeAndTheLivesOfTheLastOne() {
        activity.storeScore(0, 1000, 4);
        activity.storeScore(1, 500, 3);
        activity.storeScore(2, 200, 2);

        assertArrayEquals(new int[]{1000, 4}, activity.loadScore(2));
        assertArrayEquals(new int[]{1500, 3}, activity.loadScore(3));
        assertArrayEquals(new int[]{1700, 2}, activity.loadScore(4));
    }

    @Test
    public void afterEachFifthSceneThereAreFiveLives() {
        for (int scene = 1; scene <= 12; scene++) {
            activity.storeScore(scene - 1, 100, 2);
        }

        for (int scene = 1; scene <= 12; scene++) {
            int lives = scene == 1 || scene == 6 || scene == 11 ? 5 : 2;
            assertArrayEquals("Scene " + scene, new int[]{100 * (scene - 1), lives}, activity.loadScore(scene));
        }
    }

    @Test
    public void aSceneOpenedByItsKeyStartsWithOneLife() {
        assertArrayEquals(new int[]{0, 1}, activity.loadScore(3));
        assertArrayEquals(new int[]{0, 5}, activity.loadScore(6));
    }

    @Test
    public void onlyABetterScoreIsStoredAndSent() {
        assertTrue(activity.storeScore(4, 1000, 3));
        clearInvocations(service);

        assertFalse(activity.storeScore(4, 990, 5));
        assertFalse(activity.storeScore(4, 1000, 3));
        assertFalse(activity.storeScore(4, 1000, 2));
        verify(service, never()).addBestScore(anyInt(), any());
        assertArrayEquals(new int[]{1000, 5}, activity.loadScore(6));

        assertTrue(activity.storeScore(4, 1000, 4));
        assertTrue(activity.storeScore(4, 1010, 1));
        assertArrayEquals(new int[]{1010, 5}, activity.loadScore(6));
    }

    @Test
    public void aScoreIsSentWithAllAttemptsAtTheScene() {
        activity.increaseAttempts(4);
        activity.increaseAttempts(4);
        activity.increaseAttempts(3);
        activity.storeScore(4, 1000, 3);

        ArgumentCaptor<BestScore> sent = ArgumentCaptor.forClass(BestScore.class);
        verify(service).addBestScore(eq(4), sent.capture());
        assertEquals(1000, sent.getValue().getScore());
        assertEquals(3, sent.getValue().getLives());
        assertEquals(2, sent.getValue().getAttempts());
        assertEquals(activity.retrievePlayerId(), sent.getValue().getPlayerId());
    }

    @Test
    public void progressOutlivesTheGame() throws ReflectiveOperationException {
        activity.storeScore(0, 1000, 4);
        activity.increaseAttempts(199);
        activity.storeOpenScene(2);
        String playerId = activity.retrievePlayerId();

        startAgain();
        assertArrayEquals(new int[]{1000, 4}, activity.loadScore(2));
        assertEquals(1, ScreenScore.screenScores[199].overallAttempts);
        assertEquals(2, activity.retrieveOpenScenes());
        assertEquals(playerId, activity.retrievePlayerId());
    }

    @Test
    public void openScenesAreNeverClosed() {
        assertEquals(0, activity.retrieveOpenScenes());
        activity.storeOpenScene(10);
        activity.storeOpenScene(4);
        assertEquals(10, activity.retrieveOpenScenes());
    }

    @Test
    public void thereIsNoSceneAfterTheLastOne() {
        activity.storeOpenScene(200);
        assertEquals(199, activity.retrieveOpenScenes());
        activity.storeSceneNumber(200);
        assertEquals(199, activity.retrieveSceneNumber());
    }

    @Test
    public void aNewNameIsSentOnlyByAPlayerWithAScore() {
        activity.storePlayerName("First");
        verify(service, never()).putPlayer(any(), any());
        assertTrue(activity.hasChangedName());

        activity.storeHasRecord(true);
        activity.storePlayerName("Second");
        verify(service).putPlayer(activity.retrievePlayerId(), "Second");
        assertEquals("Second", activity.retrievePlayerName());
    }

    @Test
    public void aNewPlayerGetsANameAndKeepsIt() {
        String name = activity.retrievePlayerName();
        assertTrue(name, name.matches("Player \\d{5}"));
        assertEquals(name, activity.retrievePlayerName());
    }

    @Test
    public void newControlsReplaceTheOldOnes() {
        SparseIntArray controls = new SparseIntArray();
        controls.put(21, FullscreenActivity.LEFT);
        controls.put(22, FullscreenActivity.RIGHT);
        activity.storeCustomControls(controls);
        controls = new SparseIntArray();
        controls.put(29, FullscreenActivity.LEFT);
        activity.storeCustomControls(controls);

        SparseIntArray loaded = new SparseIntArray();
        activity.loadOrInitCustomControls(loaded);
        assertEquals(1, loaded.size());
        assertEquals(FullscreenActivity.LEFT, loaded.get(29, -1));
    }

    /** In the sample, scene n has 1000 + 10 * (n - 1) points and n attempts; seven scenes were played. */
    @Test
    public void progressSavedByVersion110IsRead() throws IOException, ReflectiveOperationException {
        try (InputStream in = getClass().getResourceAsStream("/saved-by-1.1.0/metadata.txt")) {
            String metadata = new String(in.readAllBytes(), StandardCharsets.US_ASCII);
            file("tlappy.prefs").putString("metadata", metadata);
        }
        file("tlappy.prefs").putInt("open.scenes", 7).putInt("scene.number", 5).putString("player.id", "me")
                .putString("player.name", "Ježek").putBoolean("has.record", true).putBoolean("has.changed.name", false);
        file("custom.controls.prefs").putInt("21", 37);
        startAgain();

        assertArrayEquals(new int[]{1000, 5}, activity.loadScore(2));
        assertArrayEquals(new int[]{7 * 1000 + 10 * (1 + 2 + 3 + 4 + 5 + 6), 4}, activity.loadScore(8));
        assertEquals(7, ScreenScore.screenScores[6].overallAttempts);
        assertEquals(0, ScreenScore.screenScores[7].overallAttempts);
        assertEquals(7, activity.retrieveOpenScenes());
        assertEquals(5, activity.retrieveSceneNumber());
        assertEquals("me", activity.retrievePlayerId());
        assertEquals("Ježek", activity.retrievePlayerName());
        assertTrue(activity.hasRecord());
        assertFalse(activity.hasChangedName());
        SparseIntArray controls = new SparseIntArray();
        activity.loadOrInitCustomControls(controls);
        assertEquals(37, controls.get(21, -1));
    }

    @Test
    public void eachPlayerHasAnotherId() throws ReflectiveOperationException {
        String first = activity.retrievePlayerId();
        files.clear();
        startAgain();
        assertNotEquals(first, activity.retrievePlayerId());
    }
}
