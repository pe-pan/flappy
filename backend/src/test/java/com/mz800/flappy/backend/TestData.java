package com.mz800.flappy.backend;

/** Players and scores filled in the way the game sends them. */
final class TestData {

    private TestData() {
    }

    static Player player(String id, String name) {
        Player player = new Player();
        player.id = id;
        player.name = name;
        return player;
    }

    static SceneRecord record(int sceneNo, String playerId, int score, int lives, int attempts) {
        SceneRecord record = new SceneRecord();
        record.id = sceneNo + playerId;
        record.sceneNo = sceneNo;
        record.playerId = playerId;
        record.score = score;
        record.lives = lives;
        record.attempts = attempts;
        return record;
    }
}
