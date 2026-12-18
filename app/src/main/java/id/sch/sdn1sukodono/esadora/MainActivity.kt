package id.sch.sdn1sukodono.esadora

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import id.sch.sdn1sukodono.esadora.audio.BellBroadcastController
import id.sch.sdn1sukodono.esadora.audio.BroadcastListener
import id.sch.sdn1sukodono.esadora.audio.UnifiedMusicManager
import id.sch.sdn1sukodono.esadora.data.BellAnnouncement
import id.sch.sdn1sukodono.esadora.data.BellType
import id.sch.sdn1sukodono.esadora.data.EsadoraConfig
import id.sch.sdn1sukodono.esadora.data.ScheduleRepository
import id.sch.sdn1sukodono.esadora.databinding.ActivityMainBinding
import id.sch.sdn1sukodono.esadora.databinding.DialogSettingsBinding
import id.sch.sdn1sukodono.esadora.engine.ScheduleEngine
import id.sch.sdn1sukodono.esadora.receiver.BellAlarmReceiver
import id.sch.sdn1sukodono.esadora.receiver.BellAlarmScheduler
import id.sch.sdn1sukodono.esadora.ui.TrackAdapter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity(), BroadcastListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repo: ScheduleRepository
    private lateinit var config: EsadoraConfig
    private lateinit var musicManager: UnifiedMusicManager
    private lateinit var broadcastController: BellBroadcastController
    private lateinit var trackAdapter: TrackAdapter

    private var simOffsetMs: Long = 0L
    private var lastTheme: String = ""
    private var workdayEndedSilenced: Boolean = false
    private var lastDateKey: String = ""
    private var isMirrorMode: Boolean = false
    private var currentKineticWords: List<String> = emptyList()
    private var volumeHudJob: Job? = null
    private var sim5sJob: Job? = null
    private var lastBackPressMs: Long = 0L

    private lateinit var categoryButtons: Map<String, Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        enableImmersiveFullscreen()

        repo = ScheduleRepository(this)
        config = repo.loadConfig()
        BellAlarmScheduler.scheduleNextBells(this, config)

        setupMusicAndBroadcast()
        setupUiControls()
        startClockLoop()

        handleBellIntent(intent)
        binding.btnPlayPause.requestFocus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleBellIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveFullscreen()
    }

    override fun onDestroy() {
        super.onDestroy()
        broadcastController.stop()
        musicManager.release()
        binding.ytMiniWebView.destroy()
    }

    private fun enableImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, binding.root)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun setupMusicAndBroadcast() {
        musicManager = UnifiedMusicManager(
            context = this,
            webView = binding.ytMiniWebView,
            scope = lifecycleScope,
            lastOpeningId = repo.getLastOpeningTrackId(),
            onStateChanged = { track, isPlaying, status, isYouTube ->
                runOnUiThread {
                    binding.tvNowPlayingTitle.text = track?.title ?: "Pilih musik"
                    binding.tvNowPlayingSub.text = track?.subtitle ?: ""
                    binding.tvMusicStatus.text = status
                    binding.tvYtOverlayTag.text = if (isYouTube) "YOUTUBE" else "OFFLINE"
                    binding.btnPlayPause.text = if (isPlaying) "⏸" else "▶"
                    track?.let {
                        repo.saveLastOpeningTrackId(it.id)
                        trackAdapter.setActiveTrackId(it.id)
                    }
                }
            },
            onTrackEnded = {
                runOnUiThread {
                    if (!broadcastController.isBroadcasting && !workdayEndedSilenced) {
                        musicManager.next()
                    }
                }
            }
        )
        musicManager.setVolumePct(config.musicVolumePct)
        binding.tvVolumeLabel.text = "Vol Musik: ${config.musicVolumePct}%"

        broadcastController = BellBroadcastController(this, lifecycleScope, musicManager, this)

        trackAdapter = TrackAdapter { track ->
            workdayEndedSilenced = false
            musicManager.playTrack(track)
        }
        binding.rvTracks.layoutManager = LinearLayoutManager(this)
        binding.rvTracks.adapter = trackAdapter

        categoryButtons = mapOf(
            "all" to binding.tabAll,
            "pop" to binding.tabPop,
            "denny" to binding.tabDenny,
            "koplo" to binding.tabKoplo,
            "jazz" to binding.tabJazz,
            "nostalgia" to binding.tabNostalgia,
            "offline" to binding.tabOffline
        )
        selectCategory("pop")
    }

    private fun selectCategory(cat: String) {
        val list = musicManager.setCategory(cat)
        categoryButtons.forEach { (key, btn) ->
            btn.isSelected = (key == cat)
        }
        trackAdapter.submitList(list, musicManager.getCurrentTrack()?.id ?: "")
    }

    private fun setupUiControls() {
        binding.tvTicker.isSelected = true

        categoryButtons.forEach { (catKey, btn) ->
            btn.setOnClickListener { selectCategory(catKey) }
        }

        binding.btnTestMasuk.setOnClickListener { triggerBellManual(BellType.MASUK) }
        binding.btnTestPulang.setOnClickListener { triggerBellManual(BellType.PULANG) }
        binding.btnSim5s.setOnClickListener {
            sim5sJob?.cancel()
            Toast.makeText(this, "Simulasi Bel Pulang dalam 5 detik...", Toast.LENGTH_SHORT).show()
            sim5sJob = lifecycleScope.launch {
                delay(5000L)
                triggerBellManual(BellType.PULANG)
            }
        }
        binding.btnDarkMode.setOnClickListener { toggleScreensaver(true) }
        binding.screensaverOverlay.setOnClickListener { toggleScreensaver(false) }
        binding.btnSettings.setOnClickListener { showSettingsDialog() }

        binding.btnPlayPause.setOnClickListener {
            workdayEndedSilenced = false
            musicManager.togglePlayPause()
        }
        binding.btnNextTrack.setOnClickListener {
            workdayEndedSilenced = false
            musicManager.next()
        }
        binding.btnPrevTrack.setOnClickListener {
            workdayEndedSilenced = false
            musicManager.prev()
        }
        binding.btnShuffle.setOnClickListener {
            workdayEndedSilenced = false
            val newList = musicManager.reshuffleVisible()
            trackAdapter.submitList(newList, musicManager.getCurrentTrack()?.id ?: "")
            if (newList.isNotEmpty()) musicManager.playTrack(newList.first())
            Toast.makeText(this, "Playlist diacak ulang", Toast.LENGTH_SHORT).show()
        }
        binding.btnMirror.setOnClickListener { toggleMirrorMode(true) }
        binding.btnExitMirror.setOnClickListener { toggleMirrorMode(false) }

        binding.btnVolDown.setOnClickListener { adjustMusicVolume(-5) }
        binding.btnVolUp.setOnClickListener { adjustMusicVolume(+5) }
        binding.btnStopBroadcast.setOnClickListener { broadcastController.stop() }
    }

    /**
     * Zero-reload native Mirror TV Fullscreen: menyembunyikan panel kiri & daftar lagu
     * agar kotak mini YouTube mengisi layar penuh tanpa memuat ulang video.
     */
    private fun toggleMirrorMode(enable: Boolean) {
        if (isMirrorMode == enable) return
        isMirrorMode = enable

        val ytLp = binding.ytMiniWebView.layoutParams as ConstraintLayout.LayoutParams
        val boxLp = binding.ytBoxContainer.layoutParams as LinearLayout.LayoutParams
        val cardLp = binding.cardPlayer.layoutParams as LinearLayout.LayoutParams

        if (enable) {
            binding.topBar.visibility = View.GONE
            binding.leftStage.visibility = View.GONE
            binding.musicControlsSection.visibility = View.GONE
            binding.cardPlaylist.visibility = View.GONE
            binding.workspaceRow.setPadding(0, 0, 0, 0)
            binding.cardPlayer.setPadding(0, 0, 0, 0)
            binding.cardPlayer.setBackgroundColor(Color.BLACK)

            cardLp.height = ViewGroup.LayoutParams.MATCH_PARENT
            boxLp.height = ViewGroup.LayoutParams.MATCH_PARENT
            ytLp.dimensionRatio = null
            ytLp.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID

            binding.mirrorHud.visibility = View.VISIBLE
            binding.btnExitMirror.requestFocus()
        } else {
            binding.mirrorHud.visibility = View.GONE
            binding.topBar.visibility = View.VISIBLE
            binding.leftStage.visibility = View.VISIBLE
            binding.musicControlsSection.visibility = View.VISIBLE
            binding.cardPlaylist.visibility = View.VISIBLE

            val padH = (14 * resources.displayMetrics.density).toInt()
            val padV = (10 * resources.displayMetrics.density).toInt()
            val cardPad = (10 * resources.displayMetrics.density).toInt()
            binding.workspaceRow.setPadding(padH, padV, padH, padV)
            binding.cardPlayer.setPadding(cardPad, cardPad, cardPad, cardPad)
            binding.cardPlayer.setBackgroundResource(R.drawable.bg_right_card)

            cardLp.height = ViewGroup.LayoutParams.WRAP_CONTENT
            boxLp.height = ViewGroup.LayoutParams.WRAP_CONTENT
            ytLp.bottomToBottom = ConstraintLayout.LayoutParams.UNSET
            ytLp.dimensionRatio = "16:9"

            binding.btnMirror.requestFocus()
        }

        binding.cardPlayer.layoutParams = cardLp
        binding.ytBoxContainer.layoutParams = boxLp
        binding.ytMiniWebView.layoutParams = ytLp
    }

    private fun startClockLoop() {
        lifecycleScope.launch {
            while (isActive) {
                val snap = ScheduleEngine.evaluate(config, simOffsetMs)

                if (snap.dateKey != lastDateKey) {
                    lastDateKey = snap.dateKey
                    workdayEndedSilenced = false
                }

                binding.tvClockHHMM.text = snap.hhmm
                binding.tvClockSS.text = snap.ss
                binding.tvDate.text = snap.indoDate
                binding.tvScreensaverClock.text = snap.hhmm
                binding.tvMirrorClock.text = "${snap.hhmm} WIB"
                binding.tvScheduleSummary.text = snap.todaySummary

                binding.tvPhaseBadge.text = snap.phase.label.uppercase()
                applyThemeGlow(snap.phase.theme)

                if (snap.showAppreciation) {
                    binding.cardCountdown.visibility = View.GONE
                    binding.cardAppreciation.visibility = View.VISIBLE
                    binding.tvAppreciationSub.text = snap.appreciationSub
                } else {
                    binding.cardCountdown.visibility = View.VISIBLE
                    binding.cardAppreciation.visibility = View.GONE
                    binding.tvCdEyebrow.text = snap.eyebrow
                    binding.tvCdTitle.text = snap.title
                    binding.tvCdNote.text = snap.note
                    binding.tvCdTimer.text = snap.countdownText
                    binding.tvCdTarget.text = snap.targetLabel
                    binding.pbCountdown.progress = snap.progressThousand
                    binding.tvProgStart.text = snap.progStartLabel
                    binding.tvProgEnd.text = snap.progEndLabel
                    binding.tvProgPct.text = "${snap.progressThousand / 10}%"
                }

                // Trigger jendela seminit penuh + dedup persisten
                val dueBell = snap.bellToTriggerNow
                if (dueBell != null && !broadcastController.isBroadcasting) {
                    if (!repo.hasBellTriggered(snap.dateKey, dueBell)) {
                        repo.markBellTriggered(snap.dateKey, dueBell)
                        broadcastController.start(dueBell, snap.dayOfWeek1To7.coerceIn(1, 6))
                    }
                }

                delay(1000L)
            }
        }
    }

    private fun handleBellIntent(intent: Intent?) {
        val key = intent?.getStringExtra(BellAlarmReceiver.EXTRA_BELL_TYPE) ?: return
        val bellType = BellType.values().firstOrNull { it.key == key } ?: return
        val snap = ScheduleEngine.evaluate(config, simOffsetMs)
        if (!broadcastController.isBroadcasting && !repo.hasBellTriggered(snap.dateKey, bellType)) {
            repo.markBellTriggered(snap.dateKey, bellType)
            broadcastController.start(bellType, snap.dayOfWeek1To7.coerceIn(1, 6))
        }
    }

    private fun triggerBellManual(type: BellType) {
        val snap = ScheduleEngine.evaluate(config, simOffsetMs)
        val safeDow = if (snap.dayOfWeek1To7 == 7) 1 else snap.dayOfWeek1To7
        broadcastController.start(type, safeDow)
    }

    private fun applyThemeGlow(theme: String) {
        if (theme == lastTheme) return
        lastTheme = theme
        val glowRes = when (theme) {
            "emerald" -> R.drawable.bg_glow_emerald
            "cyan" -> R.drawable.bg_glow_cyan
            else -> R.drawable.bg_glow_amber
        }
        val badgeRes = when (theme) {
            "emerald" -> R.drawable.bg_pill_emerald
            else -> R.drawable.bg_pill_badge
        }
        binding.viewClockAura.setBackgroundResource(glowRes)
        binding.tvPhaseBadge.setBackgroundResource(badgeRes)
    }

    private fun adjustMusicVolume(delta: Int) {
        val nextVol = (musicManager.getVolumePct() + delta).coerceIn(0, 100)
        musicManager.setVolumePct(nextVol)
        repo.saveVolume(nextVol)
        config = config.copy(musicVolumePct = nextVol)
        binding.tvVolumeLabel.text = "Vol Musik: $nextVol%"

        binding.volumeHud.visibility = View.VISIBLE
        binding.pbVolumeHud.progress = nextVol
        binding.tvVolumeHudPct.text = "$nextVol%"
        volumeHudJob?.cancel()
        volumeHudJob = lifecycleScope.launch {
            delay(1800L)
            binding.volumeHud.visibility = View.GONE
        }
    }

    private fun toggleScreensaver(show: Boolean) {
        binding.screensaverOverlay.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) binding.btnPlayPause.requestFocus()
    }

    /* =====================================================================
       BROADCAST LISTENER: DIMMING + FLIP LOGO + KINETIC TYPOGRAPHY (NATIVE)
       ===================================================================== */
    override fun onBroadcastStart(type: BellType, announcement: BellAnnouncement) {
        runOnUiThread {
            if (isMirrorMode) toggleMirrorMode(false)
            toggleScreensaver(false)
            binding.tvBroadcastBadge.text = if (type == BellType.MASUK) {
                "ESADORA • BEL PRESENSI MASUK"
            } else {
                "ESADORA • BEL PRESENSI PULANG & APRESIASI"
            }

            binding.mainContent.animate()
                .alpha(0.05f)
                .scaleX(0.97f)
                .scaleY(0.97f)
                .setDuration(650L)
                .start()

            binding.broadcastOverlay.alpha = 0f
            binding.broadcastOverlay.visibility = View.VISIBLE
            binding.broadcastOverlay.animate().alpha(1f).setDuration(600L).start()
            binding.tvKineticText.alpha = 0f
            binding.tvKineticText.text = ""

            startMorphLogoToCenter()
            binding.llBroadcastOpening.animate().alpha(1f).setStartDelay(450L).setDuration(550L).start()
            binding.btnStopBroadcast.requestFocus()
        }
    }

    override fun onBroadcastPhaseText(phaseText: String) {
        runOnUiThread { binding.tvBroadcastPhase.text = phaseText }
    }

    override fun onEnterKineticPhase(words: List<String>) {
        runOnUiThread {
            currentKineticWords = words
            binding.llBroadcastOpening.animate().alpha(0f).setDuration(350L).start()
            morphLogoToTopWatermark()
            binding.tvKineticText.alpha = 0f
            renderKineticHighlight(-1)
            binding.tvKineticText.animate().alpha(1f).setDuration(450L).start()
        }
    }

    override fun onKineticWordIndex(wordIndex: Int) {
        runOnUiThread { renderKineticHighlight(wordIndex) }
    }

    override fun onEnterOutroPhase() {
        runOnUiThread {
            binding.tvKineticText.animate().alpha(0f).setDuration(500L).start()
            morphLogoBackToCenterForOutro()
            binding.llBroadcastOpening.animate().alpha(1f).setDuration(550L).start()
        }
    }

    override fun onBroadcastFinished(type: BellType, musicWasPlaying: Boolean) {
        runOnUiThread {
            binding.llBroadcastOpening.animate().alpha(0f).setDuration(350L).start()
            binding.tvKineticText.animate().alpha(0f).setDuration(350L).start()
            returnMorphLogoToHeader {
                binding.broadcastOverlay.animate().alpha(0f).setDuration(450L).withEndAction {
                    binding.broadcastOverlay.visibility = View.GONE
                }.start()
                binding.mainContent.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(550L)
                    .start()
                binding.btnPlayPause.requestFocus()
            }

            if (type == BellType.PULANG) {
                workdayEndedSilenced = true
                Toast.makeText(
                    this,
                    "Bel pulang selesai. Musik dihentikan otomatis (dapat diputar manual).",
                    Toast.LENGTH_LONG
                ).show()
            } else if (type == BellType.MASUK && musicWasPlaying && !workdayEndedSilenced) {
                musicManager.getCurrentTrack()?.let { musicManager.playTrack(it) }
            }
        }
    }

    private fun renderKineticHighlight(activeIndex: Int) {
        val sb = SpannableStringBuilder()
        val dimColor = Color.parseColor("#3894A3B8")
        val spokenColor = Color.parseColor("#CCF1F5F9")
        val activeColor = Color.parseColor("#FDE68A")

        currentKineticWords.forEachIndexed { idx, word ->
            val start = sb.length
            sb.append(word)
            val end = sb.length
            val color = when {
                idx < activeIndex -> spokenColor
                idx == activeIndex -> activeColor
                else -> dimColor
            }
            sb.setSpan(ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (idx < currentKineticWords.lastIndex) sb.append(" ")
        }
        binding.tvKineticText.text = sb
    }

    private fun startMorphLogoToCenter() {
        val loc = IntArray(2)
        binding.ivHeaderLogo.getLocationInWindow(loc)
        binding.ivHeaderLogo.visibility = View.INVISIBLE
        binding.ivMorphLogo.visibility = View.VISIBLE
        binding.ivMorphLogo.translationX = loc[0].toFloat()
        binding.ivMorphLogo.translationY = loc[1].toFloat()
        binding.ivMorphLogo.scaleX = 1f
        binding.ivMorphLogo.scaleY = 1f
        binding.ivMorphLogo.alpha = 1f

        val targetX = (binding.root.width - binding.ivMorphLogo.width) / 2f
        val targetY = (binding.root.height - binding.ivMorphLogo.height) / 2f - 40f

        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.TRANSLATION_X, targetX),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.TRANSLATION_Y, targetY),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.SCALE_X, 3.6f),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.SCALE_Y, 3.6f)
            )
            duration = 950L
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun morphLogoToTopWatermark() {
        val targetX = (binding.root.width - binding.ivMorphLogo.width) / 2f
        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.TRANSLATION_X, targetX),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.TRANSLATION_Y, 92f),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.SCALE_X, 1.7f),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.SCALE_Y, 1.7f),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.ALPHA, 0.8f)
            )
            duration = 750L
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun morphLogoBackToCenterForOutro() {
        val targetX = (binding.root.width - binding.ivMorphLogo.width) / 2f
        val targetY = (binding.root.height - binding.ivMorphLogo.height) / 2f - 40f
        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.TRANSLATION_X, targetX),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.TRANSLATION_Y, targetY),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.SCALE_X, 3.2f),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.SCALE_Y, 3.2f),
                ObjectAnimator.ofFloat(binding.ivMorphLogo, View.ALPHA, 1f)
            )
            duration = 750L
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun returnMorphLogoToHeader(onEnd: () -> Unit) {
        val loc = IntArray(2)
        binding.ivHeaderLogo.getLocationInWindow(loc)
        binding.ivMorphLogo.animate()
            .translationX(loc[0].toFloat())
            .translationY(loc[1].toFloat())
            .scaleX(1f)
            .scaleY(1f)
            .alpha(0f)
            .setDuration(850L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                binding.ivMorphLogo.visibility = View.INVISIBLE
                binding.ivHeaderLogo.visibility = View.VISIBLE
                onEnd()
            }
            .start()
    }

    private fun showSettingsDialog() {
        val dlgBinding = DialogSettingsBinding.inflate(LayoutInflater.from(this))
        dlgBinding.etBellMasuk.setText(config.bellMasuk)
        dlgBinding.etBellPulangMonThu.setText(config.bellPulangMonThu)
        dlgBinding.etBellPulangFri.setText(config.bellPulangFri)
        dlgBinding.etBellPulangSat.setText(config.bellPulangSat)

        val dialog = AlertDialog.Builder(this, R.style.EsadoraDialogTheme)
            .setView(dlgBinding.root)
            .create()

        dlgBinding.btnSimMasuk.setOnClickListener { applySimulatedTime(1, 6, 49, 55); dialog.dismiss() }
        dlgBinding.btnSimPulang.setOnClickListener { applySimulatedTime(1, 13, 59, 55); dialog.dismiss() }
        dlgBinding.btnSimSelesai.setOnClickListener { applySimulatedTime(1, 15, 5, 0); dialog.dismiss() }
        dlgBinding.btnSimSabtu.setOnClickListener { applySimulatedTime(6, 13, 35, 0); dialog.dismiss() }
        dlgBinding.btnResetSimTime.setOnClickListener {
            simOffsetMs = 0L
            binding.tvSimBadge.visibility = View.GONE
            Toast.makeText(this, "Kembali ke waktu WIB asli.", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        dlgBinding.btnCancelSettings.setOnClickListener { dialog.dismiss() }
        dlgBinding.btnSaveSettings.setOnClickListener {
            val newCfg = config.copy(
                bellMasuk = dlgBinding.etBellMasuk.text.toString().trim().ifEmpty { config.bellMasuk },
                bellPulangMonThu = dlgBinding.etBellPulangMonThu.text.toString().trim().ifEmpty { config.bellPulangMonThu },
                bellPulangFri = dlgBinding.etBellPulangFri.text.toString().trim().ifEmpty { config.bellPulangFri },
                bellPulangSat = dlgBinding.etBellPulangSat.text.toString().trim().ifEmpty { config.bellPulangSat }
            )
            config = newCfg
            repo.saveConfig(newCfg)
            BellAlarmScheduler.scheduleNextBells(this, newCfg)
            Toast.makeText(this, "Jadwal ESADORA disimpan & alarm diperbarui.", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun applySimulatedTime(targetDow1To6: Int, hour: Int, minute: Int, second: Int) {
        val realNow = ScheduleEngine.nowWib(0L)
        val dayDelta = targetDow1To6 - realNow.dayOfWeek.value
        val target = realNow.plusDays(dayDelta.toLong())
            .withHour(hour).withMinute(minute).withSecond(second).withNano(0)
        simOffsetMs = target.toInstant().toEpochMilli() - System.currentTimeMillis()
        repo.clearDedupForDate(ScheduleEngine.nowWib(simOffsetMs).toLocalDate().toString())
        binding.tvSimBadge.visibility = View.VISIBLE
        Toast.makeText(this, "Simulasi jam WIB aktif!", Toast.LENGTH_SHORT).show()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (binding.screensaverOverlay.visibility == View.VISIBLE) {
            toggleScreensaver(false)
            return true
        }
        return when (keyCode) {
            KeyEvent.KEYCODE_BACK -> {
                when {
                    broadcastController.isBroadcasting -> { broadcastController.stop(); true }
                    isMirrorMode -> { toggleMirrorMode(false); true }
                    else -> {
                        val now = System.currentTimeMillis()
                        if (now - lastBackPressMs < 2000L) {
                            super.onKeyDown(keyCode, event)
                        } else {
                            lastBackPressMs = now
                            Toast.makeText(this, "Tekan Back sekali lagi untuk keluar ESADORA", Toast.LENGTH_SHORT).show()
                            true
                        }
                    }
                }
            }
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                workdayEndedSilenced = false
                musicManager.togglePlayPause()
                true
            }
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_CHANNEL_UP -> {
                workdayEndedSilenced = false
                musicManager.next()
                true
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                workdayEndedSilenced = false
                musicManager.prev()
                true
            }
            // Volume +/- remote hardware dibiarkan ke sistem TV (mengatur YouTube & MP3 sekaligus)
            else -> super.onKeyDown(keyCode, event)
        }
    }
}
