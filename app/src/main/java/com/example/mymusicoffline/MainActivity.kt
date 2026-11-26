
package com.example.mymusicoffline

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private lateinit var status: TextView
    private val songs = mutableListOf<Pair<String, Uri>>()
    private var current = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        status = TextView(this).apply {
            text = "My Music\n\nScan your music"
            textSize = 22f
            setTextColor(android.graphics.Color.WHITE)
        }
        layout.addView(status)

        fun addButton(label: String, action: () -> Unit) {
            layout.addView(Button(this).apply {
                text = label
                setOnClickListener { action() }
            })
        }

        addButton("Scan my music") { requestAudioPermission() }
        addButton("Play / Pause") {
            player?.let {
                if (it.isPlaying) it.pause() else it.play()
            }
        }
        addButton("Next") {
            if (songs.isNotEmpty()) {
                current = (current + 1) % songs.size
                playCurrent()
            }
        }
        addButton("Previous") {
            if (songs.isNotEmpty()) {
                current = if (current == 0) songs.lastIndex else current - 1
                playCurrent()
            }
        }

        setContentView(layout)
        requestAudioPermission()
    }

    private fun requestAudioPermission() {
        val permission = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

        if (ContextCompat.checkSelfPermission(this, permission) ==
            PackageManager.PERMISSION_GRANTED) {
            scanSongs()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(permission), 10)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            scanSongs()
        } else {
            Toast.makeText(this, "Audio permission required", Toast.LENGTH_LONG).show()
        }
    }

    private fun scanSongs() {
        songs.clear()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        contentResolver.query(
            collection, projection, selection, null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                songs.add(
                    cursor.getString(titleCol) to
                    Uri.withAppendedPath(collection, id.toString())
                )
            }
        }

        status.text = if (songs.isEmpty())
            "No music found"
        else "Found ${songs.size} songs"

        if (songs.isNotEmpty()) {
            player?.setMediaItems(songs.map { MediaItem.fromUri(it.second) })
            player?.prepare()
            current = 0
        }
    }

    private fun playCurrent() {
        player?.seekTo(current, 0)
        player?.play()
        status.text = "Now playing: ${songs[current].first}"
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
