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
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.superbili.R
import kotlinx.coroutines.*

class VideoPlayerActivity : AppCompatActivity() {
    private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null
    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnFullscreen: ImageButton
    private lateinit var seekBar: SeekBar
    private lateinit var controlPanel: View
    private lateinit var topControlPanel: View
    private var isFullscreen = false
    private val uiScope = CoroutineScope(Dispatchers.Main + Job())
    private val handler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable {
        controlPanel.visibility = View.GONE
        topControlPanel.visibility = View.GONE
    }
    private lateinit var btnBack:ImageButton
    private lateinit var root: ConstraintLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video_player)
        root = findViewById(R.id.root_constraint)
        playerView = findViewById(R.id.player_view)
        btnPlayPause = findViewById(R.id.btn_play_pause)
        btnFullscreen = findViewById(R.id.btn_fullscreen)
        seekBar = findViewById(R.id.seek_bar)
        controlPanel = findViewById(R.id.control_panel)
        topControlPanel=findViewById<View>(R.id.topControlPanel)
        btnBack=findViewById(R.id.btn_play_back)
        //设置滑块图片
        val bitmap = BitmapFactory.decodeResource(resources, R.drawable.thumbicon)
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 60, 60, true)
        val drawable = BitmapDrawable(resources, scaledBitmap)
        seekBar.thumb = drawable



        btnBack.setOnClickListener(){
            finish()
        }
        // 初始隐藏控制栏，点击视频显示/隐藏
        controlPanel.visibility = View.GONE
        topControlPanel.visibility=View.GONE
        playerView.setOnClickListener {
            if (controlPanel.visibility == View.VISIBLE) {
                hideControls()
            } else {
                showControls()
            }
        }




        btnPlayPause.setOnClickListener { togglePlayPause() }
        // VideoPlayerActivity.kt 中的全屏按钮逻辑
        btnFullscreen.setOnClickListener {
            // 传递当前播放进度（毫秒）和视频 URI
            val intent = Intent(this, FullscreenPlayerActivity::class.java).apply {
                putExtra("video_uri", "android.resource://$packageName/${R.raw.nlvideo}")
                player?.let {
                    putExtra("start_position", it.currentPosition)
                }
            }
            startActivity(intent)
        }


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

    private fun initializePlayer() {
        player = ExoPlayer.Builder(this).build().also { exo ->
            playerView.player = exo
            val mediaUri = Uri.parse("android.resource://$packageName/${R.raw.nlvideo}")
            exo.setMediaItem(MediaItem.fromUri(mediaUri))
            exo.prepare()
            exo.playWhenReady = true
        }
        startSeekBarUpdate()
        btnPlayPause.setImageResource(R.drawable.pause)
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
        set.clear(R.id.player_view, ConstraintSet.BOTTOM)
        if (isFullscreen) {
            // 全屏：贴到父布局底部
            set.connect(
                R.id.player_view,
                ConstraintSet.BOTTOM,
                ConstraintSet.PARENT_ID,
                ConstraintSet.BOTTOM
            )
        } else {
            // 退出全屏：贴回 Guideline
            set.connect(
                R.id.player_view,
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
        initializePlayer()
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