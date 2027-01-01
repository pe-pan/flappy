package net.panuska.tlappy;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.SurfaceView;
import android.view.View;
import android.widget.LinearLayout;

import net.panuska.tlappy.mobile.R;

/**
 * Flappy:
 * Original game created by dB-SOFT in 1984 for SHARP MZ-800 computer.
 * Java version by Petr Slechta, 2014.
 * Android version by Petr Panuska, 2015.
 */
public class IntroActivity extends TlappyActivity {
    private static final String TAG = IntroActivity.class.getSimpleName();
    static final String PLAY_INTRO = "play.intro";

    private LinearLayout mainMenu;
    private AsyncTask intro;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Log.d(TAG, "onCreate");
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intro);
        view = (SurfaceView) findViewById(R.id.intro_content);
        mainMenu = (LinearLayout) findViewById(R.id.mainMenu);
        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleMenu();
            }
        });
        if (isAndroidTV() && !getIntent().getBooleanExtra(PLAY_INTRO, false)) {
            showMenu(); // a remote control needs something to start from
        }
    }

    private void showMenu() {
        mainMenu.setVisibility(View.VISIBLE);
        mainMenu.requestFocus();
    }

    private void toggleMenu() {
        if (mainMenu.getVisibility() == View.VISIBLE) {
            mainMenu.setVisibility(View.GONE);
        } else {
            showMenu();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) { // support for Android TV controls; make menu visible
        if (mainMenu.getVisibility() == View.VISIBLE) {
            return super.dispatchKeyEvent(event);
        }
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    showMenu();
                }
                return true;
            default:
                return super.dispatchKeyEvent(event);
        }
    }

    @Override
    protected void onResume() {
        Log.d(TAG, "onResume");
        super.onResume();
        if (intro != null && intro.getStatus() != AsyncTask.Status.FINISHED) {
            Device.music.start(); // the intro itself goes on all the time
            return;
        }
        intro = new AsyncTask<Void, Void, Void>() {
            @Override
            protected Void doInBackground(Void... params) {
                Main.getInstance(view);  //todo this should not be necessary -> move vram into Intro class
                new Intro().intro();
                return null;
            }
        }.execute();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {                         // when getting back from pause
            Device.vram.refresh();
        }
    }

    public void showOptions(View view) {
        startActivity(new Intent(this, OptionsActivity.class));
        hideMenuAndFinishIntro();
    }

    public void playGame(View view) {
        startActivity(new Intent(this, FullscreenActivity.class).putExtra(SCENE_NUMBER, retrieveSceneNumber() + 1));
        hideMenuAndFinishIntro();
    }

    public void selectScreen(View view) {
        startActivity(new Intent(this, SelectSceneActivity.class));
        hideMenuAndFinishIntro();
    }

    private void hideMenuAndFinishIntro() {
        mainMenu.setVisibility(View.GONE);
        Main.setState(Main.EXIT_GAME);
        intro.cancel(true);
        Device.music.stop();
        finish();
    }

    @Override
    public void onBackPressed() {
        if (isAndroidTV()) {
            exitGame(view); // Google Play requires that Back leads to the home screen of the TV
        } else {
            toggleMenu();
        }
    }

    public void exitGame(View view) {
        hideMenuAndFinishIntro();
        Device.destroy();
        super.onBackPressed();
    }
}
