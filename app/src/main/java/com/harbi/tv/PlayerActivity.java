package com.harbi.tv;

import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import com.harbi.tv.network.LibraryManager;

public class PlayerActivity extends AppCompatActivity {

    private ExoPlayer player;
    private PlayerView playerView;
    private LibraryManager libraryManager;
    private String streamUrl;
    private String playbackKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);

        playerView = findViewById(R.id.player_view);
        libraryManager = new LibraryManager(this);

        streamUrl = getIntent().getStringExtra("stream_url");
        playbackKey = getIntent().getStringExtra("playback_key");
        if (playbackKey == null) playbackKey = "default";

        if (streamUrl == null || streamUrl.isEmpty()) {
            finish();
        }
    }

    private void initializePlayer() {
        if (player != null) return;
        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);

        MediaItem mediaItem = MediaItem.fromUri(Uri.parse(streamUrl));
        player.setMediaItem(mediaItem);

        long savedPos = libraryManager.getPlaybackPosition(playbackKey);
        if (savedPos > 0) {
            player.seekTo(savedPos);
        }

        player.prepare();
        player.play();
    }

    private void releasePlayer() {
        if (player != null) {
            long pos = player.getCurrentPosition();
            long dur = player.getDuration();
            if (dur > 0 && pos >= dur - 30000) {
                libraryManager.savePlaybackPosition(playbackKey, 0L);
            } else {
                libraryManager.savePlaybackPosition(playbackKey, pos);
            }
            player.release();
            player = null;
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        initializePlayer();
    }

    @Override
    protected void onStop() {
        super.onStop();
        releasePlayer();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (player != null && event.getAction() == KeyEvent.ACTION_DOWN && !playerView.isControllerFullyVisible()) {
            int keyCode = event.getKeyCode();
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                player.seekTo(player.getCurrentPosition() + 15000);
                return true;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                player.seekTo(Math.max(0, player.getCurrentPosition() - 15000));
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
}
