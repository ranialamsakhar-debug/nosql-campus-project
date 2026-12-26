package ma.emsi.campusacces.ui.auth;

import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.ui.home.HomeActivity;
import ma.emsi.campusacces.util.SessionManager;

public class SplashActivity extends AppCompatActivity {

    private VideoView videoSplash;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable routeRunnable = this::routeNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        setupBackgroundVideo();
        handler.postDelayed(routeRunnable, 2000);
    }

    private void setupBackgroundVideo() {
        videoSplash = findViewById(R.id.videoSplash);
        try {
            Uri videoUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.intro_campus);
            videoSplash.setVideoURI(videoUri);
            videoSplash.setOnPreparedListener(mp -> {
                mp.setVolume(0f, 0f);
                mp.setLooping(true);
                mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING);
                videoSplash.start();
            });
            videoSplash.setOnErrorListener((mp, what, extra) -> {
                videoSplash.setVisibility(View.GONE);
                return true;
            });
        } catch (Exception e) {
            if (videoSplash != null) {
                videoSplash.setVisibility(View.GONE);
            }
        }
    }

    private void routeNext() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SessionManager sessionManager = SessionManager.getInstance(this);
        Intent next;
        if (sessionManager.isTokenValidLocally()) {
            next = new Intent(this, HomeActivity.class);
        } else {
            sessionManager.clearSession();
            next = new Intent(this, LoginActivity.class);
        }
        startActivity(next);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(routeRunnable);
        if (videoSplash != null) {
            videoSplash.stopPlayback();
        }
        super.onDestroy();
    }
}
