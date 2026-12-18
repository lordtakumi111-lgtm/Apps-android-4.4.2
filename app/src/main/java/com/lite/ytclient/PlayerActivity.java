package com.lite.ytclient;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.google.android.exoplayer2.DefaultLoadControl;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.PlaybackException;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.source.MergingMediaSource;
import com.google.android.exoplayer2.source.ProgressiveMediaSource;
import com.google.android.exoplayer2.source.hls.HlsMediaSource;
import com.google.android.exoplayer2.ui.PlayerView;
import com.google.android.exoplayer2.upstream.DataSource;
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource;

import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlayerActivity extends Activity {
    /** Altura máxima: 480 es razonable para una tablet de gama baja; baja a 360 si se traba. */
    private static final int MAX_HEIGHT = 480;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ExoPlayer player;
    private PlayerView view;
    private TextView msg;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        view = new PlayerView(this);
        root.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        msg = new TextView(this);
        msg.setGravity(Gravity.CENTER);
        msg.setTextColor(0xFFFFFFFF);
        msg.setTextSize(16);
        msg.setPadding(40, 40, 40, 40);
        msg.setText("Cargando…");
        root.addView(msg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        final String url = getIntent().getStringExtra("url");
        io.execute(new Runnable() {
            @Override public void run() {
                try {
                    StreamInfo info = StreamInfo.getInfo(url);
                    final MediaSource src = buildSource(info);
                    ui.post(new Runnable() {
                        @Override public void run() { start(src); }
                    });
                } catch (final Throwable t) {
                    Log.e("YTLite", "No se pudo preparar el video", t);
                    ui.post(new Runnable() {
                        @Override public void run() {
                            msg.setText("No se pudo cargar:\n" + t);
                        }
                    });
                }
            }
        });
    }

    private void start(MediaSource src) {
        if (isFinishing()) return;
        player = new ExoPlayer.Builder(this)
                .setLoadControl(new DefaultLoadControl.Builder()
                        .setBufferDurationsMs(15000, 30000, 1500, 3000)
                        .setTargetBufferBytes(8 * 1024 * 1024)
                        .build())
                .build();
        view.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_READY) msg.setVisibility(View.GONE);
            }
            @Override public void onPlayerError(PlaybackException e) {
                msg.setVisibility(View.VISIBLE);
                msg.setText("Error de reproducción:\n" + e.getErrorCodeName() + "\n" + e.getCause());
            }
        });
        player.setMediaSource(src);
        player.prepare();
        player.setPlayWhenReady(true);
    }

    // ---- selección de streams -------------------------------------------------

    private MediaSource buildSource(StreamInfo info) {
        DataSource.Factory f = new DefaultHttpDataSource.Factory()
                .setUserAgent(HttpDownloader.UA)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(20000)
                .setReadTimeoutMs(30000);

        // 1) MP4 con audio+video ya mezclados (lo más barato para el CPU)
        VideoStream muxed = bestVideo(info.getVideoStreams());
        if (muxed != null) return progressive(f, muxed.getContent());

        // 2) Video y audio separados, se unen en el reproductor
        VideoStream vo = bestVideo(info.getVideoOnlyStreams());
        AudioStream au = bestAudio(info.getAudioStreams());
        if (vo != null && au != null) {
            return new MergingMediaSource(progressive(f, vo.getContent()),
                    progressive(f, au.getContent()));
        }

        // 3) HLS (directos u otros casos)
        String hls = info.getHlsUrl();
        if (hls != null && !hls.isEmpty()) {
            return new HlsMediaSource.Factory(f).createMediaSource(MediaItem.fromUri(hls));
        }
        throw new IllegalStateException("No hay streams compatibles con este dispositivo");
    }

    private static MediaSource progressive(DataSource.Factory f, String url) {
        return new ProgressiveMediaSource.Factory(f).createMediaSource(MediaItem.fromUri(url));
    }

    private static VideoStream bestVideo(List<VideoStream> l) {
        if (l == null) return null;
        VideoStream best = null;
        int bh = -1;
        for (VideoStream s : l) {
            if (!s.isUrl() || s.getDeliveryMethod() != DeliveryMethod.PROGRESSIVE_HTTP) continue;
            if (s.getFormat() != MediaFormat.MPEG_4) continue;
            String codec = s.getCodec();
            if (codec != null && !codec.startsWith("avc")) continue; // solo H.264
            int h = height(s.getResolution());
            if (h <= 0 || h > MAX_HEIGHT) continue;
            if (h > bh) { best = s; bh = h; }
        }
        return best;
    }

    private static AudioStream bestAudio(List<AudioStream> l) {
        if (l == null) return null;
        AudioStream best = null;
        for (AudioStream s : l) {
            if (!s.isUrl() || s.getDeliveryMethod() != DeliveryMethod.PROGRESSIVE_HTTP) continue;
            if (s.getFormat() != MediaFormat.M4A) continue;
            int br = s.getAverageBitrate();
            if (br > 130) continue;
            if (best == null || br > best.getAverageBitrate()) best = s;
        }
        return best;
    }

    private static int height(String res) {
        if (res == null) return -1;
        int i = 0;
        while (i < res.length() && Character.isDigit(res.charAt(i))) i++;
        if (i == 0) return -1;
        try { return Integer.parseInt(res.substring(0, i)); } catch (NumberFormatException e) { return -1; }
    }

    // ---- ciclo de vida --------------------------------------------------------

    @Override protected void onPause() {
        super.onPause();
        if (player != null) player.setPlayWhenReady(false);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        io.shutdownNow();
        if (player != null) { player.release(); player = null; }
    }
}
