package net.panuska.tlappy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

/** The list of the best scores on the phone. */
public class BestScoreServiceTest {
    private static final int SCENE = 7;

    @Rule
    public final FakeScoreServer server = new FakeScoreServer();
    @Rule
    public final TemporaryFolder cache = new TemporaryFolder();
    private final TlappyActivity activity = mock(TlappyActivity.class);
    private BestScoreService service;
    private Set<Thread> threadsOfService = Set.of();

    @Before
    public void setUp() throws InterruptedException {
        when(activity.getCacheDir()).thenReturn(cache.getRoot());
        when(activity.retrievePlayerId()).thenReturn("me");
        when(activity.retrievePlayerName()).thenReturn("Somebody");
        startAgain();
    }

    /** What happens when the player leaves the game and comes back. */
    private void startAgain() throws InterruptedException {
        stopService();
        Set<Thread> before = Thread.getAllStackTraces().keySet();
        service = new BestScoreService(activity);
        threadsOfService = new HashSet<>(Thread.getAllStackTraces().keySet());
        threadsOfService.removeAll(before);
    }

    /** The service sends all that waits and ends. In the game it runs as long as the process. */
    @After
    public void stopService() throws InterruptedException {
        for (Thread thread : threadsOfService) {
            thread.interrupt();
            thread.join(10_000);
        }
    }

    @Test
    public void aSceneNobodyHasPlayedHasNoScores() {
        assertScores();
    }

    @Test
    public void aScoreIsListedKeptAndSent() throws InterruptedException {
        service.addBestScore(SCENE, score(100, "me"));

        assertScores("me 100");
        String request = server.nextRequest();
        assertTrue(request, request.startsWith("POST " + FakeScoreServer.API + "addRecord "));
        verify(activity).storeHasRecord(true);
        verify(activity, never()).storeHasChangedName(anyBoolean());

        startAgain();
        assertScores("me 100");
    }

    @Test
    public void aNewNameIsSentWithTheScore() throws InterruptedException {
        when(activity.hasChangedName()).thenReturn(true);
        service.addBestScore(SCENE, score(100, "me"));

        List<String> requests = Arrays.asList(server.nextRequest(), server.nextRequest());
        requests.sort(null);
        assertTrue(requests.get(0), requests.get(0).startsWith("POST " + FakeScoreServer.API + "addRecord "));
        assertTrue(requests.get(1), requests.get(1).startsWith("POST " + FakeScoreServer.API + "putPlayer "));
        assertTrue(requests.get(1), requests.get(1).contains("Somebody"));
        verify(activity).storeHasChangedName(false);
    }

    /** The beaten score is missing from the list until the server sends the whole list again. */
    @Test
    public void aScoreTakesThePlaceOfTheFirstOneItBeats() throws InterruptedException {
        loadFromServer("a 300", "b 200", "c 100");

        service.addBestScore(SCENE, score(250, "me"));
        assertScores("a 300", "me 250", "c 100");

        service.addBestScore(SCENE, score(50, "me"));
        assertScores("a 300", "me 250", "c 100", "me 50");
    }

    @Test
    public void aScoreWorseThanTheBestTenIsNotSent() throws InterruptedException {
        String[] ten = {"a 1000", "b 900", "c 800", "d 700", "e 600", "f 500", "g 400", "h 300", "i 200", "j 100"};
        loadFromServer(ten);

        service.addBestScore(SCENE, score(50, "me"));
        assertScores(ten);
        service.putPlayer("me", "Somebody");
        String request = server.nextRequest();
        assertTrue(request, request.startsWith("POST " + FakeScoreServer.API + "putPlayer "));
    }

    @Test
    public void namesComeFromTheServerAndOnlyNewOnesAreAskedForNextTime() throws InterruptedException {
        service.addBestScore(SCENE, score(100, "a"));
        server.nextRequest();
        assertEquals("Newbie", service.getBestScoresFromCache(SCENE)[0].getPlayerName());

        server.answer("playercollection/0", "{'items': [{'id': 'a', 'name': 'Ježek', 'time': 5},"
                + " {'id': 'b', 'name': 'Other', 'time': 9}, {'id': 'c', 'name': 'Third', 'time': 7}]}");
        service.updatePlayers();
        assertEquals("GET " + FakeScoreServer.API + "playercollection/0", server.nextRequest());
        waitFor(() -> "Ježek".equals(service.getBestScoresFromCache(SCENE)[0].getPlayerName()));

        startAgain();
        assertEquals("Ježek", service.getBestScoresFromCache(SCENE)[0].getPlayerName());
        service.updatePlayers();
        assertEquals("GET " + FakeScoreServer.API + "playercollection/9", server.nextRequest());
    }

    private void loadFromServer(String... scores) throws InterruptedException {
        server.answer("top/" + SCENE + "/10", Arrays.stream(scores).map(score -> score.split(" "))
                .map(score -> "{'playerId': '" + score[0] + "', 'score': " + score[1]
                        + ", 'lives': 3, 'attempts': 1, 'date': '2016-11-24T15:06:40.000Z'}")
                .collect(Collectors.joining(",", "{'items': [", "]}")));
        service.updateBestScores(SCENE);
        assertEquals("GET " + FakeScoreServer.API + "top/" + SCENE + "/10", server.nextRequest());
        waitFor(() -> service.getBestScoresFromCache(SCENE).length == scores.length);
        assertScores(scores);
    }

    private static BestScore score(int score, String playerId) {
        return new BestScore(score, 3, 1, 1_480_000_000_000L, playerId);
    }

    private void assertScores(String... expected) {
        assertEquals(List.of(expected), Arrays.stream(service.getBestScoresFromCache(SCENE))
                .map(score -> score.getPlayerId() + " " + score.getScore()).collect(Collectors.toList()));
    }

    /** Answers of the server are handled in a thread of the service. */
    private static void waitFor(BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 1000 && !condition.getAsBoolean(); i++) {
            Thread.sleep(10);
        }
        assertTrue("Still waiting after ten seconds", condition.getAsBoolean());
    }
}
