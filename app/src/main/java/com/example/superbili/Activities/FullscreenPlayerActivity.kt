package com.example.superbili.Activities


import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import com.example.superbili.R
import kotlinx.coroutines.*
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class FullscreenPlayerActivity : AppCompatActivity() {
    private var videoUriString: String? = null
    private var videoStartPosition: Long = 0L
    private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null
    private lateinit var btnClose: View
    private val uiScope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnMinimizescreen: ImageButton
    private lateinit var seekBar: SeekBar
    private lateinit var controlPanel: View
    private lateinit var topControlPanel: View
    private var isFullscreen = false
    private val handler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable {
        controlPanel.visibility = View.GONE
        topControlPanel.visibility = View.GONE
    }

    private lateinit var root: ConstraintLayout
    private lateinit var btnBack:ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. 强制横屏并隐藏系统 UI
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        supportActionBar?.hide()
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )

        setContentView(R.layout.activity_fullscreen_player)
        videoUriString = intent.getStringExtra("video_uri")
        videoStartPosition = intent.getLongExtra("start_position", 0L)
        playerView = findViewById(R.id.fullscreen_player_view)

        root = findViewById(R.id.root_constraint)
        playerView = findViewById(R.id.fullscreen_player_view)
        btnPlayPause = findViewById(R.id.btn_play_pause)
        btnMinimizescreen = findViewById(R.id.btn_minimizescreen)
        seekBar = findViewById(R.id.seek_bar)
        controlPanel = findViewById(R.id.control_panel)
        topControlPanel=findViewById<View>(R.id.topControlPanel)
        btnBack=findViewById(R.id.btn_play_back)
        btnBack.setOnClickListener(){
            finish()
        }


        //设置滑块图片
        val bitmap = BitmapFactory.decodeResource(resources, R.drawable.thumbicon)
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 60, 60, true)
        val drawable = BitmapDrawable(resources, scaledBitmap)
        seekBar.thumb = drawable
        controlPanel.visibility = View.GONE
        topControlPanel.visibility=View.GONE
        playerView.setOnClickListener {
            if (controlPanel.visibility == View.VISIBLE) {
                hideControls()
            } else {
                showControls()
            }
        }







        btnMinimizescreen.setOnClickListener(){
            finish()
        }

        btnPlayPause.setOnClickListener { togglePlayPause() }
        // VideoPlayerActivity.kt 中的全屏按钮逻辑



        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser && player != null) {
                    val pos = progress * (player!!.duration / 100)
                    player!!.seekTo(pos)
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })
    }

    private fun initializePlayer(uriString: String?, startPosition: Long) {
        player = ExoPlayer.Builder(this).build().also { exo ->
            playerView.player = exo
            val mediaUri = if (uriString != null) Uri.parse(uriString)
            else Uri.parse("android.resource://$packageName/${R.raw.nlvideo}")
            exo.setMediaItem(MediaItem.fromUri(mediaUri))
            exo.prepare()
            exo.playWhenReady = true
            exo.seekTo(startPosition)
            btnPlayPause.setImageResource(R.drawable.pause)
        }
    }

    private fun togglePlayPause() {
        player?.let {
            if (it.isPlaying) {
                it.pause()
                btnPlayPause.setImageResource(R.drawable.play)
            } else {
                it.play()
                btnPlayPause.setImageResource(R.drawable.pause)
            }
            // 操作后继续显示控件
            showControls()
        }
    }

    private fun toggleFullscreenLayout() {
        // 1. 切横竖屏 & 系统栏
        if (isFullscreen) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            supportActionBar?.show()
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            supportActionBar?.hide()
        }
        isFullscreen = !isFullscreen

        // 2. 动态修改约束
        val set = ConstraintSet().apply { clone(root) }
        set.clear(R.id.fullscreen_player_view, ConstraintSet.BOTTOM)
        if (isFullscreen) {
            // 全屏：贴到父布局底部
            set.connect(
                R.id.fullscreen_player_view,
                ConstraintSet.BOTTOM,
                ConstraintSet.PARENT_ID,
                ConstraintSet.BOTTOM
            )
        } else {
            // 退出全屏：贴回 Guideline
            set.connect(
                R.id.fullscreen_player_view,
                ConstraintSet.BOTTOM,
                R.id.guideline_top,
                ConstraintSet.TOP
            )
        }
        set.applyTo(root)
    }

    private fun showControls() {
        controlPanel.visibility = View.VISIBLE
        topControlPanel.visibility=View.VISIBLE
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, 3000)
    }

    private fun hideControls() {
        controlPanel.visibility = View.GONE
        topControlPanel.visibility=View.GONE
        handler.removeCallbacks(hideRunnable)
    }

    private fun startSeekBarUpdate() {
        uiScope.launch {
            while (player != null) {
                val dur = player!!.duration
                if (dur > 0) {
                    val pos = player!!.currentPosition
                    seekBar.progress = ((pos * 100) / dur).toInt()
                }
                delay(500)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        initializePlayer(videoUriString, videoStartPosition)
    }

    override fun onStop() {
        super.onStop()
        releasePlayer()
    }

    private fun releasePlayer() {
        uiScope.cancel()
        handler.removeCallbacks(hideRunnable)
        player?.release()
        player = null
    }
}

