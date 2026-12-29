package net.panuska.tlappy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;
import java.text.ParseException;
import java.util.List;

/** What the game sends to the score server and how it reads the answers. */
public class ScoreServerTest {
    @Rule
    public final FakeScoreServer server = new FakeScoreServer();
    private final ScoreServer client = new ScoreServer();

    @Test
    public void aScoreIsSentWithTheSceneAndThePlayer() throws Exception {
        client.addRecord(7, new BestScore(1230, 4, 17, 0, "player-id"));

        String request = server.nextRequest();
        String start = "POST " + FakeScoreServer.API + "addRecord ";
        assertTrue(request, request.startsWith(start));
        JSONObject record = new JSONObject(request.substring(start.length()));
        assertEquals(6, record.length());
        assertEquals("7player-id", record.getString("id"));
        assertEquals(7, record.getInt("sceneNo"));
        assertEquals("player-id", record.getString("playerId"));
        assertEquals(1230, record.getInt("score"));
        assertEquals(4, record.getInt("lives"));
        assertEquals(17, record.getInt("attempts"));
    }

    @Test
    public void theNameOfAPlayerIsSentInUtf8() throws Exception {
        client.putPlayer("player-id", "Ježek \"X\"");

        String request = server.nextRequest();
        String start = "POST " + FakeScoreServer.API + "putPlayer ";
        assertTrue(request, request.startsWith(start));
        JSONObject player = new JSONObject(request.substring(start.length()));
        assertEquals("player-id", player.getString("id"));
        assertEquals("Ježek \"X\"", player.getString("name"));
    }

    @Test
    public void theBestScoresAreReadInTheOrderOfTheServer() throws Exception {
        server.answer("top/7/10", "{'items': ["
                + "{'id': '7a', 'sceneNo': 7, 'playerId': 'a', 'score': 200, 'lives': 3, 'attempts': 5,"
                + " 'date': '2016-11-24T15:06:40.000Z'},"
                + "{'id': '7b', 'sceneNo': 7, 'playerId': 'b', 'score': 100, 'lives': 2, 'attempts': 1,"
                + " 'date': '2016-11-24T16:06:40.500+01:00'}]}");

        List<BestScore> top = client.top(7, 10);
        assertEquals(2, top.size());
        assertEquals("a", top.get(0).getPlayerId());
        assertEquals(200, top.get(0).getScore());
        assertEquals(3, top.get(0).getLives());
        assertEquals(5, top.get(0).getAttempts());
        assertEquals(1_480_000_000_000L, top.get(0).getDate());
        assertEquals("b", top.get(1).getPlayerId());
        assertEquals(1_480_000_000_500L, top.get(1).getDate());
    }

    @Test
    public void playersAreReadEvenWithoutAName() throws Exception {
        server.answer("playercollection/5",
                "{'items': [{'id': 'a', 'name': 'Ježek', 'time': '1480000000000'}, {'id': 'b', 'time': 6}]}");

        List<ScoreServer.Player> players = client.getPlayersSince(5);
        assertEquals(2, players.size());
        assertEquals("a", players.get(0).id);
        assertEquals("Ježek", players.get(0).name);
        assertEquals(1_480_000_000_000L, players.get(0).time);
        assertEquals("", players.get(1).name);
    }

    @Test
    public void anAnswerWithoutTheListMeansAnEmptyList() throws IOException {
        assertEquals(0, client.top(7, 10).size());
        assertEquals(0, client.getPlayersSince(0).size());
    }

    @Test
    public void anErrorOfTheServerIsAnIOException() {
        server.answerWithStatus(503);

        assertThrows(IOException.class, () -> client.putPlayer("player-id", "Somebody"));
        assertThrows(IOException.class, () -> client.addRecord(1, new BestScore(10, 1, 1, 0, "player-id")));
        assertThrows(IOException.class, () -> client.top(1, 10));
        assertThrows(IOException.class, () -> client.getPlayersSince(0));
    }

    @Test
    public void anAnswerThatIsNotJsonIsAnIOException() {
        server.answer("top/1/10", "<html>Error</html>");
        server.answer("top/2/10", "{'items': [{'score': 1}]}");

        assertThrows(IOException.class, () -> client.top(1, 10));
        assertThrows(IOException.class, () -> client.top(2, 10));
    }

    @Test
    public void datesAreReadInAllFormsOfTheServer() throws ParseException {
        for (String date : List.of("2016-11-24T15:06:40.000Z", "2016-11-24T15:06:40Z", "2016-11-24T15:06:40z",
                "2016-11-24T16:06:40.000+01:00", "2016-11-24T10:06:40-05:00")) {
            assertEquals(date, 1_480_000_000_000L, ScoreServer.parseDate(date));
        }
        assertThrows(ParseException.class, () -> ScoreServer.parseDate("yesterday"));
    }
}
