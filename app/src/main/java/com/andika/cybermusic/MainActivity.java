
package com.andika.cybermusic;

import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.MediaStore;
import android.media.audiofx.Equalizer;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Virtualizer;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    private final int GREEN = Color.rgb(0,255,153);
    private final int DARK = Color.rgb(3,12,10);
    private final int WHITE = Color.WHITE;

    private ExoPlayer player;
    private Equalizer equalizer;
    private BassBoost bassBoost;
    private Virtualizer virtualizer;

    private LinearLayout root, songList, eqContainer;
    private TextView songTitle, status, playButton;
    private EditText searchBox;

    private final ArrayList<Song> songs = new ArrayList<>();
    private final ArrayList<Song> filteredSongs = new ArrayList<>();

    private int currentIndex = -1;

    static class Song {
        String title;
        String artist;
        Uri uri;

        Song(String t, String a, Uri u) {
            title = t;
            artist = a;
            uri = u;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        player = new ExoPlayer.Builder(this).build();

        createInterface();

        if (hasPermission()) {
            scanMusic();
        } else {
            requestPermission();
        }
    }

    private boolean hasPermission() {
        String permission = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        return ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermission() {
        String permission = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        ActivityCompat.requestPermissions(
                this, new String[]{permission}, 100);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] results) {

        super.onRequestPermissionsResult(
                requestCode, permissions, results);

        if (requestCode == 100 && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED) {
            scanMusic();
        } else {
            status.setText("IZINKAN AKSES MUSIK");
        }
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(1, GREEN);
        return d;
    }

    private TextView label(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(12, 12, 12, 12);
        return t;
    }

    private void createInterface() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(DARK);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 20, 18, 30);

        scroll.addView(root);
        setContentView(scroll);

        TextView logo = label("ANDIKA CYBER", 28, GREEN);
        logo.setGravity(Gravity.CENTER);
        root.addView(logo);

        TextView subtitle = label(
                "MUSIC PLAYER  •  OFFLINE NEON",
                12, WHITE);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        TextView artwork = label("♫", 75, GREEN);
        artwork.setGravity(Gravity.CENTER);
        artwork.setBackground(bg(Color.rgb(5,35,25), 24));

        LinearLayout.LayoutParams artParams =
                new LinearLayout.LayoutParams(-1, 190);
        artParams.setMargins(0, 24, 0, 15);
        root.addView(artwork, artParams);

        songTitle = label("NO SONG PLAYING", 20, WHITE);
        songTitle.setGravity(Gravity.CENTER);
        root.addView(songTitle);

        status = label("WELCOME TO ANDIKA CYBER", 12, GREEN);
        status.setGravity(Gravity.CENTER);
        root.addView(status);

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);

        addControl(controls, "⏮", this::previousSong);

        playButton = label("▶", 30, GREEN);
        playButton.setGravity(Gravity.CENTER);
        playButton.setOnClickListener(v -> togglePlay());
        controls.addView(playButton);

        addControl(controls, "⏭", this::nextSong);

        root.addView(controls);

        heading("SEARCH MUSIC");

        searchBox = new EditText(this);
        searchBox.setSingleLine(true);
        searchBox.setHint("Cari judul lagu...");
        searchBox.setHintTextColor(Color.GRAY);
        searchBox.setTextColor(WHITE);
        searchBox.setBackground(bg(Color.rgb(8,25,19), 15));
        root.addView(searchBox);

        searchBox.addTextChangedListener(
            new android.text.TextWatcher() {
                public void beforeTextChanged(
                        CharSequence s, int start, int count, int after) {}

                public void onTextChanged(
                        CharSequence s, int start, int before, int count) {
                    showSongs(s.toString());
                }

                public void afterTextChanged(
                        android.text.Editable e) {}
            }
        );

        heading("MY OFFLINE MUSIC");

        songList = new LinearLayout(this);
        songList.setOrientation(LinearLayout.VERTICAL);
        root.addView(songList);

        heading("CYBER EQUALIZER");

        eqContainer = new LinearLayout(this);
        eqContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(eqContainer);

        heading("BASS BOOST");

        SeekBar bass = new SeekBar(this);
        bass.setMax(1000);
        root.addView(bass);

        bass.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(
                        SeekBar s, int value, boolean user) {
                    if (bassBoost != null) {
                        try {
                            bassBoost.setStrength((short)value);
                        } catch (Exception ignored) {}
                    }
                }

                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) {}
            }
        );

        heading("VIRTUALIZER");

        Switch surround = new Switch(this);
        surround.setText("SURROUND SOUND");
        surround.setTextColor(GREEN);
        root.addView(surround);

        surround.setOnCheckedChangeListener((button, checked) -> {
            if (virtualizer != null) {
                try {
                    virtualizer.setEnabled(checked);
                } catch (Exception ignored) {}
            }
        });

        player.addListener(new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean playing) {
                playButton.setText(playing ? "⏸" : "▶");
                status.setText(playing ? "NOW PLAYING" : "PAUSED");
            }

            @Override
            public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_ENDED) {
                    nextSong();
                }
            }
        });
    }

    private void heading(String title) {
        TextView t = label(title, 16, GREEN);
        root.addView(t);
    }

    private void addControl(
            LinearLayout parent, String symbol, Runnable action) {
        TextView t = label(symbol, 25, GREEN);
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(v -> action.run());
        parent.addView(t);
    }

    private void togglePlay() {
        if (player.isPlaying()) {
            player.pause();
        } else if (player.getMediaItemCount() > 0) {
            player.play();
        } else if (!songs.isEmpty()) {
            playSong(0);
        } else {
            status.setText("MUSIK BELUM DITEMUKAN");
        }
    }

    private void scanMusic() {
        songs.clear();
        songList.removeAllViews();

        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST
        };

        String selection =
                MediaStore.Audio.Media.IS_MUSIC + " != 0";

        try (Cursor cursor = getContentResolver().query(
                collection,
                projection,
                selection,
                null,
                MediaStore.Audio.Media.TITLE + " ASC")) {

            if (cursor != null) {
                int idColumn = cursor.getColumnIndexOrThrow(
                        MediaStore.Audio.Media._ID);
                int titleColumn = cursor.getColumnIndexOrThrow(
                        MediaStore.Audio.Media.TITLE);
                int artistColumn = cursor.getColumnIndexOrThrow(
                        MediaStore.Audio.Media.ARTIST);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idColumn);
                    String title = cursor.getString(titleColumn);
                    String artist = cursor.getString(artistColumn);

                    Uri uri = Uri.withAppendedPath(
                            collection, String.valueOf(id));

                    songs.add(new Song(title, artist, uri));
                }
            }
        } catch (Exception e) {
            status.setText("GAGAL MEMBACA MUSIK");
        }

        filteredSongs.clear();
        filteredSongs.addAll(songs);
        showSongs("");

        status.setText(songs.size() + " SONGS FOUND");
    }

    private void showSongs(String query) {
        if (songList == null) return;

        songList.removeAllViews();
        filteredSongs.clear();

        String q = query.toLowerCase(Locale.ROOT);

        for (Song s : songs) {
            if (s.title.toLowerCase(Locale.ROOT).contains(q)
                    || s.artist.toLowerCase(Locale.ROOT).contains(q)) {
                filteredSongs.add(s);
            }
        }

        for (Song s : filteredSongs) {
            TextView item = label(
                    "♫  " + s.title + "\n     " + s.artist,
                    14, WHITE);

            item.setBackground(bg(Color.rgb(8,25,19), 15));

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(-1, -2);
            params.setMargins(0, 5, 0, 5);

            songList.addView(item, params);

            item.setOnClickListener(v -> playSong(songs.indexOf(s)));
        }
    }

    private void playSong(int index) {
        if (index < 0 || index >= songs.size()) return;

        currentIndex = index;
        Song s = songs.get(index);

        MediaMetadata metadata =
                new MediaMetadata.Builder()
                        .setTitle(s.title)
                        .setArtist(s.artist)
                        .build();

        MediaItem item = new MediaItem.Builder()
                .setUri(s.uri)
                .setMediaMetadata(metadata)
                .build();

        player.setMediaItem(item);
        player.prepare();
        player.play();

        songTitle.setText(s.title);
        setupEffects();
    }

    private void previousSong() {
        if (currentIndex > 0) {
            playSong(currentIndex - 1);
        } else if (!songs.isEmpty()) {
            playSong(songs.size() - 1);
        }
    }

    private void nextSong() {
        if (songs.isEmpty()) return;

        int next = (currentIndex + 1) % songs.size();
        playSong(next);
    }

    private void setupEffects() {
        int session = player.getAudioSessionId();
        if (session == 0) return;

        try {
            releaseEffects();

            equalizer = new Equalizer(0, session);
            equalizer.setEnabled(true);

            bassBoost = new BassBoost(0, session);
            bassBoost.setEnabled(true);

            virtualizer = new Virtualizer(0, session);
            virtualizer.setEnabled(false);

            createEqualizerControls();

        } catch (Exception e) {
            status.setText("AUDIO EFFECT NOT SUPPORTED");
        }
    }

    private void createEqualizerControls() {
        eqContainer.removeAllViews();
        if (equalizer == null) return;

        short bands = equalizer.getNumberOfBands();
        short[] range = equalizer.getBandLevelRange();

        for (short i = 0; i < bands; i++) {
            final short band = i;

            int frequency =
                    equalizer.getCenterFreq(band) / 1000;

            TextView name = label(
                    frequency + " Hz", 12, GREEN);
            eqContainer.addView(name);

            SeekBar seek = new SeekBar(this);
            seek.setMax(range[1] - range[0]);
            seek.setProgress(
                    equalizer.getBandLevel(band) - range[0]);

            eqContainer.addView(seek);

            seek.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    public void onProgressChanged(
                            SeekBar s, int value, boolean user) {
                        try {
                            equalizer.setBandLevel(
                                    band, (short)(value + range[0]));
                        } catch (Exception ignored) {}
                    }

                    public void onStartTrackingTouch(SeekBar s) {}
                    public void onStopTrackingTouch(SeekBar s) {}
                }
            );
        }
    }

    private void releaseEffects() {
        if (equalizer != null) {
            equalizer.release();
            equalizer = null;
        }

        if (bassBoost != null) {
            bassBoost.release();
            bassBoost = null;
        }

        if (virtualizer != null) {
            virtualizer.release();
            virtualizer = null;
        }
    }

    @Override
    protected void onDestroy() {
        releaseEffects();

        if (player != null) {
            player.release();
            player = null;
        }

        super.onDestroy();
    }
}
