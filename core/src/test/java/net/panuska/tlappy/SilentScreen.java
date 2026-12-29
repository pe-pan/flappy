package net.panuska.tlappy;

import android.view.SurfaceView;

import net.panuska.tlappy.awt.BufferedImage;
import net.panuska.tlappy.awt.Color;

import java.util.HashMap;
import java.util.Map;

/**
 * A screen that draws nothing and remembers the texts. The game refreshes it twice in each step, which is when a test
 * gets its turn.
 */
class SilentScreen extends VRAM {
    private final Map<Integer, String> texts = new HashMap<>();
    Runnable onRefresh = () -> { };

    /** The text printed last at the position, in characters from the top left corner. */
    String text(int x, int y) {
        return texts.get(100 * y + x);
    }

    int score() {
        return Integer.parseInt(text(19, 1));
    }

    int time() {
        return Integer.parseInt(text(33, 1));
    }

    @Override
    void refresh() {
        onRefresh.run();
    }

    @Override
    void createWindow(SurfaceView window) {
    }

    @Override
    void clear() {
    }

    @Override
    void image(int x, int y, BufferedImage img) {
    }

    @Override
    void imageNoOfs(int x, int y, BufferedImage img) {
    }

    @Override
    void imageNoOfs(int x, int y, BufferedImage img, int yOfs) {
    }

    @Override
    void emptyRect(int x, int y, int w, int h) {
    }

    @Override
    void emptyRectNoOfs(int x, int y, int w, int h) {
    }

    @Override
    void printText(int x, int y, String text, Color color, int yOfs, Color background) {
        texts.put(100 * y + x, text);
    }
}
