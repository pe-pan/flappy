package net.panuska.tlappy;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.util.LruCache;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import net.panuska.tlappy.mobile.R;

import java.util.Random;

/**
 * Flappy:
 * Original game created by dB-SOFT in 1984 for SHARP MZ-800 computer.
 * Java version by Petr Slechta, 2014.
 * Android version by Petr Panuska, 2015.
 */
public class SelectSceneActivity extends TlappyActivity {
    private static final String TAG = SelectSceneActivity.class.getSimpleName();
    private int currentShift;
    private int aimedShift;     // where the scrolling ends; a scene is in the middle of the screen there
    private int minShift;
    private int maxShift;
    private int sceneWidth;
    private int sceneHeight;
    private int sceneWidthSpace;
    private FingerUpGestureDetector detector;
    private int openScenes;
    private ViewGroup buttons;
    private int focusedIndex;
    private final ValueAnimator scrolling = new ValueAnimator();
    private final LruCache<Integer, Bitmap> sceneBitmaps = new LruCache<Integer, Bitmap>(2 * NUM_VISIBLE_SCENES + 1) {
        @Override
        protected Bitmap create(Integer num) {
            return drawSceneBitmap(num);
        }
    };

    static final int SCROLL_MILLIS = 300;           // to the next scene
    static final int MAX_SCROLL_MILLIS = 1500;
    static final int NUM_VISIBLE_SCENES = 2;  // how many scenes visible in the screen

    static int getSceneWidth(int sceneSpace) {
        return (Device.displayWidth - (NUM_VISIBLE_SCENES - 1) * sceneSpace) / NUM_VISIBLE_SCENES;
    }

    static int getSceneHeight(int sceneWidth) {
        return Constants.SCREEN_HEIGHT * sceneWidth / Constants.SCREEN_WIDTH;
    }

    static int getMinShift(int sceneWidth) {
        return (sceneWidth - Device.displayWidth) / 2;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_selectscene);
        view = (SurfaceView) findViewById(R.id.sceneList);
        buttons = (ViewGroup) findViewById(R.id.selectSceneButtons);
        focusedIndex = 1;  // play button
        buttons.post(this::focusButton); // the window picks the first button when it opens
        scrolling.setInterpolator(new DecelerateInterpolator());
        scrolling.addUpdateListener(animation -> {
            currentShift = (int) animation.getAnimatedValue();
            drawScenes();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        int sceneSpace = getResources().getInteger(R.integer.sceneSpace);
        sceneWidth = getSceneWidth(sceneSpace);
        sceneWidthSpace = sceneWidth + sceneSpace;
        sceneHeight = getSceneHeight(sceneWidth);
        Log.d(TAG, "SceneSpace: "+sceneSpace+"; SceneWidth: "+sceneWidth+"; SceneHeight: "+sceneHeight);
        openScenes = retrieveOpenScenes();
        Log.d(TAG, "OpenScenes: "+openScenes);
        minShift = getMinShift(sceneWidth);
        maxShift = (openScenes + 1) * sceneWidthSpace - (Device.displayWidth + sceneWidth) / 2 - sceneSpace;
        currentShift = aimedShift = centredShift(retrieveCurrentShift(minShift));
        Log.d(TAG, "minShift: "+minShift+"; maxShift: "+maxShift+"; currentShift: "+currentShift);

        detector = new FingerUpGestureDetector(this, new FingerUpGestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                Log.d(TAG, "fling " + velocityX);
                int shift = centredShift(currentShift - velocityX); // as far as the finger would get in a second
                float velocity = Math.max(Math.abs(velocityX), sceneWidthSpace);
                scrollTo(shift, Math.round(2000 * Math.abs(shift - currentShift) / velocity)); // starts as fast as the finger
                return true;
            }

            @Override
            public void onShowPress(MotionEvent e) {
                Log.d(TAG, "Finger down");
                scrolling.cancel();
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
                Log.d(TAG, "scroll " + distanceX);
                scrolling.cancel();
                currentShift += distanceX;
                drawScenes();
                return true;
            }

            @Override
            public boolean onFingerUp(MotionEvent e) {
                Log.d(TAG, "Finger up");
                scrollTo(centredShift(currentShift), SCROLL_MILLIS);
                return true;
            }
        });

        sceneBitmaps.evictAll(); // the scores in them can be old
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (detector.onTouchEvent(event)) return true;
        return super.onTouchEvent(event);
    }

    private void scrollByKey(int distance) {
        focusButton(); // the first key after a touch gives the focus to the first button
        int shift = centredShift(aimedShift + distance);
        if (shift != aimedShift) {
            int scenes = Math.abs(shift - currentShift) / sceneWidthSpace;
            scrollTo(shift, SCROLL_MILLIS + 100 * scenes);
        }
    }

    private void scrollTo(int shift, int millis) {
        scrolling.cancel();
        aimedShift = shift;
        scrolling.setIntValues(currentShift, shift);
        scrolling.setDuration(Math.max(SCROLL_MILLIS, Math.min(MAX_SCROLL_MILLIS, millis)));
        scrolling.start();
    }

    /** The nearest shift with a scene in the middle of the screen. */
    private int centredShift(float shift) {
        int scene = Math.round((shift - minShift) / sceneWidthSpace);
        return Math.max(minShift, Math.min(maxShift, minShift + scene * sceneWidthSpace));
    }

    private boolean isScrolling() {
        return currentShift != aimedShift;
    }

    private void focusButton() {
        buttons.getChildAt(focusedIndex).requestFocus();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (event.getAction() != KeyEvent.ACTION_UP) {
            return super.dispatchKeyEvent(event);
        }
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                scrollByKey(+sceneWidthSpace);
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                scrollByKey(-sceneWidthSpace);
                break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                focusedIndex--;
                if (focusedIndex < 0) focusedIndex = buttons.getChildCount()-1;
                focusButton();
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                focusedIndex++;
                if (focusedIndex >= buttons.getChildCount()) focusedIndex = 0;
                focusButton();
                break;
            case KeyEvent.KEYCODE_DPAD_CENTER: // button can have no focus (then handle its click)
                if (buttons.getFocusedChild() != null) {
                    return super.dispatchKeyEvent(event);
                }
                buttons.getChildAt(focusedIndex).callOnClick();
                break;
            default: return super.dispatchKeyEvent(event);
        }
        return true;
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            oldShift = currentShift-1; // make sure to draw the first time
            drawScenes();
        }
    }

    private int oldShift;
    private void drawScenes() {
        if (currentShift == oldShift) return;    // no change, nothing to draw
        int firstVisibleScene = currentShift / sceneWidthSpace;
        int remnant = currentShift % sceneWidthSpace;
        Canvas c = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? view.getHolder().lockHardwareCanvas() // several times faster
                : view.getHolder().lockCanvas();
        if (c != null) {
            c.drawColor(android.R.color.black, PorterDuff.Mode.CLEAR);

            int y = (Device.displayHeight - sceneHeight) / 2;
            for (int i = 0; i < NUM_VISIBLE_SCENES + 1; i++) {
                drawBitmap(c, firstVisibleScene+i, sceneWidthSpace * i - remnant, y);
            }

            view.getHolder().unlockCanvasAndPost(c);
        }
        oldShift = currentShift;
        if (!isScrolling()) {
            buttons.post(this::predrawNextScenes);
        }
    }

    private void predrawNextScenes() {
        getSceneBitmap(getSceneNo() - NUM_VISIBLE_SCENES);
        getSceneBitmap(getSceneNo() + NUM_VISIBLE_SCENES);
    }

    private void drawBitmap(Canvas c, int num, int x, int y) {
        Bitmap b = getSceneBitmap(num);
        if (b == null) return;
        c.drawBitmap(b, x, y, null);
    }

    private Bitmap getSceneBitmap(int num) {
        if (num < 0 || num >= openScenes+NUM_VISIBLE_SCENES+2) {
            return null;
        }
        return sceneBitmaps.get(num);
    }

    private Bitmap drawSceneBitmap(int num) {
        Log.d(TAG, "Drawing scaled scene " + num);
        if (num >= Constants.NUM_SCENES || num < 0) {
            return null;
        }
        Scene scene = new Scene(num+1, new VRAM());
        ScreenScore score = ScreenScore.screenScores[num];
        int lives = getLives(num);
        if (num <= openScenes) {
            scene.predrawScene(true, lives, score.myBestScore);
        } else {
            scene.predrawSceneNumberScreen(lives, score.myBestScore);
        }
        Bitmap b = scene.getVRAM().getImage().getBitmap();
        return Bitmap.createScaledBitmap(b, sceneWidth, sceneHeight, true);
    }

    // copied from http://android-er.blogspot.com/2013/09/adjust-saturation-of-bitmap-with.html
    private Bitmap updateSaturation(Bitmap src, float settingSat) {

        int w = src.getWidth();
        int h = src.getHeight();

        Bitmap bitmapResult =
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvasResult = new Canvas(bitmapResult);
        Paint paint = new Paint();
        ColorMatrix colorMatrix = new ColorMatrix();
        colorMatrix.setSaturation(settingSat);
        ColorMatrixColorFilter filter = new ColorMatrixColorFilter(colorMatrix);
        paint.setColorFilter(filter);
        canvasResult.drawBitmap(src, 0, 0, paint);

        return bitmapResult;
    }

    private int getSceneNo() {
        return (currentShift + Device.displayWidth / 2) / sceneWidthSpace;
    }

    public void startGame(View v) {
        if (isScrolling()) return;
        int scNo = getSceneNo();
        startActivity(new Intent(SelectSceneActivity.this, FullscreenActivity.class).putExtra(SCENE_NUMBER, scNo + 1));
        storeSceneNumber(scNo);
        finish();
        return;
    }

    public void showHighScores(View v) {
        if (isScrolling()) return;
        int scNo = getSceneNo();
        startActivity(new Intent(SelectSceneActivity.this, BestScoreActivity.class).putExtra(SCENE_NUMBER, scNo));
    }

    public void showHint(View v) {
        if (isScrolling()) return;
        int scNo = getSceneNo();
        String videoIds = SceneVideoId.YOU_TUBE_IDS[scNo];
        String[] idS = videoIds.split(";");                 // multiple videos about a single scene are split by ";"
        int videoIndex = new Random().nextInt(idS.length);  // select random video
        String id = idS[videoIndex];
        if (openVideo("vnd.youtube:" + id)) return;
        // Google Play does not allow an application for TV to open a web browser
        if (!isAndroidTV() && openVideo("http://www.youtube.com/watch?v=" + id)) return;
        showMessage(getString(R.string.cant_show_hints, id));
    }

    private boolean openVideo(String address) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(address)));
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Can't open " + address, e);
            return false;
        }
    }

    @Override
    public void onBackPressed() {
        startActivity(new Intent(this, IntroActivity.class));
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        scrolling.cancel();
        storeScrollShift(aimedShift);
    }
}
