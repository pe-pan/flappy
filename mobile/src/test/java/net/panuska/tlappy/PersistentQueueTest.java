package net.panuska.tlappy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Scores wait in files until the server takes them. */
public class PersistentQueueTest {
    private static final String PLAYER = "0f8fad5b-d9cb-469f-a165-70867728950e";

    @Rule
    public final FakeScoreServer server = new FakeScoreServer();
    @Rule
    public final TemporaryFolder cache = new TemporaryFolder();
    private File messages;
    private PersistentQueue queue;
    private Thread thread;

    @Before
    public void setUp() {
        messages = new File(cache.getRoot(), "message.queue");
        createQueue();
        PersistentQueue.TopScoreMessage.registerCallback(null);
        PersistentQueue.GetPlayersMessage.registerCallback(null);
    }

    private void createQueue() {
        Context context = mock(Context.class);
        when(context.getCacheDir()).thenReturn(cache.getRoot());
        queue = new PersistentQueue(context);
        thread = new Thread(queue);
    }

    @After
    public void tearDown() throws InterruptedException {
        thread.interrupt();
        thread.join(10_000);
    }

    @Test
    public void onlyTheLastScoreOfEachSceneWaits() throws Exception {
        queue.addRecord(7, score(100));
        queue.addRecord(8, score(300));
        queue.addRecord(7, score(200));
        assertFiles("add_record_scene_7", "add_record_scene_8");

        thread.start();
        List<String> requests = Arrays.asList(server.nextRequest(), server.nextRequest());
        requests.sort(null);
        assertScoreSent(7, 200, requests.get(0));
        assertScoreSent(8, 300, requests.get(1));
        waitUntilAllIsSent();
    }

    @Test
    public void aScoreTheServerDidNotTakeIsSentAgain() throws Exception {
        server.answerWithStatus(503);
        thread.start();
        queue.addRecord(7, score(100));
        assertScoreSent(7, 100, server.nextRequest());

        server.answerWithStatus(200);
        queue.addRecord(8, score(200)); // wakes up the queue, which otherwise tries again after five minutes
        List<String> requests = Arrays.asList(server.nextRequest(), server.nextRequest());
        requests.sort(null);
        assertScoreSent(7, 100, requests.get(0));
        assertScoreSent(8, 200, requests.get(1));
        waitUntilAllIsSent();
    }

    @Test
    public void aScoreWaitsForTheNextStartOfTheGame() throws Exception {
        queue.addRecord(7, score(100));

        startAgain();
        assertScoreSent(7, 100, server.nextRequest());
        waitUntilAllIsSent();
    }

    @Test
    public void aHalfWrittenFileDoesNotStopTheOthers() throws Exception {
        queue.addRecord(1, score(100));
        Path file = new File(messages, "add_record_scene_1").toPath();
        Files.write(file, Arrays.copyOf(Files.readAllBytes(file), 100));
        queue.addRecord(7, score(100));

        thread.start();
        assertScoreSent(7, 100, server.nextRequest());
        waitUntilAllIsSent();
        assertEquals(List.of(), server.allRequests());
    }

    /** Renaming, moving or obfuscating the message classes would throw such files away. */
    @Test
    public void messagesSavedByVersion110AreStillSent() throws Exception {
        String request = sendSaved("add_record_scene_7");
        assertScoreSent(7, 1230, request);
        JSONObject record = new JSONObject(request.substring(request.indexOf('{')));
        assertEquals(PLAYER, record.getString("playerId"));
        assertEquals(4, record.getInt("lives"));
        assertEquals(17, record.getInt("attempts"));

        request = sendSaved("put_player");
        assertTrue(request, request.startsWith("POST " + FakeScoreServer.API + "putPlayer "));
        assertEquals("Ježek", new JSONObject(request.substring(request.indexOf('{'))).getString("name"));

        assertEquals("GET " + FakeScoreServer.API + "top/7/10", sendSaved("top_score_7"));
        assertEquals("GET " + FakeScoreServer.API + "playercollection/1480000000000", sendSaved("get_players"));
    }

    private String sendSaved(String name) throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/saved-by-1.1.0/" + name)) {
            Files.copy(in, new File(messages, name).toPath());
        }
        startAgain();
        String request = server.nextRequest();
        waitUntilAllIsSent();
        return request;
    }

    /** What happens when the player leaves the game and comes back. */
    private void startAgain() throws InterruptedException {
        thread.interrupt();
        thread.join(10_000);
        createQueue();
        thread.start();
    }

    private static BestScore score(int score) {
        return new BestScore(score, 3, 2, 1_480_000_000_000L, PLAYER);
    }

    private static void assertScoreSent(int sceneNo, int score, String request) throws JSONException {
        String start = "POST " + FakeScoreServer.API + "addRecord ";
        assertTrue(request, request.startsWith(start));
        JSONObject record = new JSONObject(request.substring(start.length()));
        assertEquals(sceneNo, record.getInt("sceneNo"));
        assertEquals(score, record.getInt("score"));
    }

    private void assertFiles(String... names) {
        String[] files = messages.list();
        Arrays.sort(files);
        assertEquals(List.of(names), List.of(files));
    }

    private void waitUntilAllIsSent() throws InterruptedException {
        for (int i = 0; i < 1000 && messages.list().length > 0; i++) {
            Thread.sleep(10);
        }
        assertFiles();
    }
}
