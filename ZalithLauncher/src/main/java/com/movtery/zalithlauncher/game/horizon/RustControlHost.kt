/*
 * Zynz Launcher
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.game.horizon

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.movtery.layer_controller.ControlBoxLayout
import com.movtery.layer_controller.event.ClickEvent
import com.movtery.layer_controller.event.EventHandler
import com.movtery.layer_controller.layout.loadLayoutFromFile
import com.movtery.layer_controller.observable.ObservableControlLayout
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.enums.isLauncherInDarkTheme
import com.movtery.zalithlauncher.ui.components.MenuState
import com.movtery.zalithlauncher.ui.toAndroidString
import com.movtery.zalithlauncher.ui.screens.game.elements.DraggableGameBall
import com.movtery.zalithlauncher.ui.screens.game.elements.ForceCloseOperation
import com.movtery.zalithlauncher.ui.screens.game.elements.GameMenuSubscreen
import com.movtery.zalithlauncher.ui.screens.game.elements.ReplacementControlOperation
import com.movtery.zalithlauncher.ui.screens.game.elements.ReplacementControlState
import com.movtery.zalithlauncher.ui.screens.main.control_editor.ControlEditor
import com.movtery.zalithlauncher.viewmodel.EditorViewModel
import com.movtery.zalithlauncher.viewmodel.GamepadViewModel
import com.movtery.zalithlauncher.ui.theme.ZalithLauncherTheme
import com.movtery.zalithlauncher.ui.control.event.LAUNCHER_EVENT_SCROLL_DOWN_SINGLE
import com.movtery.zalithlauncher.ui.control.event.LAUNCHER_EVENT_SCROLL_UP_SINGLE
import com.movtery.zalithlauncher.ui.control.event.LAUNCHER_EVENT_SWITCH_MENU
import java.io.File

/**
 * Pemasang kontrol Zynz ASLI di atas game Rust (proses `:rust`).
 *
 * Yang ditampilkan adalah `ControlBoxLayout` milik Zynz sendiri dengan berkas layout kontrol yang dipilih
 * pemain di Zynz (tombol, joystick, gaya, transparansi, lapisan, semuanya dari `LayerController`), bukan gambar
 * tiruan. Kelas ini dipanggil lewat refleksi oleh `ZynzGameOverlay.java` (kode Java mesin tidak boleh
 * bergantung pada kelas Zynz agar mesin tetap bisa dibangun sendiri); bila [show] mengembalikan false,
 * overlay lama dipakai.
 *
 * Event layout bertipe tombol keyboard/mouse GLFW. Mesin Rust membaca controller, jadi tiap event
 * diterjemahkan ke `ZynzPad` (A lompat, B sneak, Y inventori, trigger serang/pakai, LB/RB hotbar,
 * Start jeda, stik kiri jalan, stik kanan lihat).
 */
class RustControlHost(
    private val activity: Activity,
    private val onMenu: Runnable,
) {
    private val ui = Handler(Looper.getMainLooper())
    private var owner: HostOwner? = null
    private var view: ComposeView? = null
    private var layoutFile: File? = null

    // ----- game menu state (sama dengan GameScreen Zynz Java) -----
    private var menuState by mutableStateOf(MenuState.NONE)
    private var controlTab by mutableIntStateOf(0)
    private var forceCloseState by mutableStateOf<ForceCloseOperation>(ForceCloseOperation.None)
    private var replacementState by mutableStateOf<ReplacementControlState>(ReplacementControlState.None)
    private var observable by mutableStateOf<ObservableControlLayout?>(null)
    private var editorVm by mutableStateOf<EditorViewModel?>(null)

    /** Dipasang oleh ZynzGameOverlay (refleksi): menampilkan log proses game. */
    var onLogs: Runnable? = null

    // ----- pad state -----
    private val keys = HashSet<String>()
    private var triggerRight = false
    private var triggerLeft = false
    private var pulse = 0
    private var lookX = 0f
    private var lookY = 0f
    private var slot = 1
    private val resetLook = Runnable { look(0f, 0f, schedule = false) }

    private val pad: java.lang.reflect.Method? = runCatching {
        Class.forName("io.github.juanluci.starling.ZynzPad").getMethod(
            "set", Int::class.javaPrimitiveType, Float::class.javaPrimitiveType, Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType, Float::class.javaPrimitiveType, Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
        )
    }.getOrNull()

    /** Berkas layout kontrol yang dipakai Zynz untuk versi terpilih (atau pilihan global), null bila tidak ada. */
    private fun findLayoutFile(): File? {
        val fromVersion = runCatching { VersionsManager.currentVersion.value?.getControlPath() }.getOrNull()
        if (fromVersion != null && fromVersion.isFile) return fromVersion
        val name = runCatching { ControlSettings.controlLayout.getValue() }.getOrDefault("")
        if (name.isEmpty()) return null
        return File(PathManager.DIR_CONTROL_LAYOUTS, name).takeIf { it.isFile }
    }

    /** True bila layout kontrol Zynz yang dipilih punya tombol menu navigasi (event "switch_menu"). */
    fun hasMenuButton(): Boolean =
        runCatching { layoutFile?.readText()?.contains(LAUNCHER_EVENT_SWITCH_MENU) == true }.getOrDefault(false)

    /**
     * Memasang lapisan Compose Zynz di atas game: kontrol (bila ada layout valid), bola menu, Game Menu, dan
     * editor kontrol, semuanya komponen yang sama dengan layar game Zynz Java. Mengembalikan true bila KONTROL
     * terpasang; false bila tidak ada layout valid (menu tetap terpasang, kontrol polos dipakai oleh pemanggil).
     */
    fun show(): Boolean {
        if (view != null) return observable != null
        val file = findLayoutFile()
        layoutFile = file
        observable = if (pad == null) null else file?.let { loadObservable(it) }
        val handler = EventHandler { event, pressed -> onEvent(event, pressed) }
        val occupied = HashSet<PointerId>()
        val density = activity.resources.displayMetrics.density

        val host = HostOwner().also { owner = it }
        val compose = ComposeView(activity)
        compose.setViewTreeLifecycleOwner(host)
        compose.setViewTreeSavedStateRegistryOwner(host)
        compose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        compose.setContent {
            // Sama seperti layar game Zynz: tanpa tema, LocalTextStyle tak punya ukuran font (NaN) dan crash.
            ZalithLauncherTheme {
                val opacity by GameUiSettings.controlsOpacity.flow.collectAsState()
                val gamepadViewModel = remember { GamepadViewModel() }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val editor = editorVm
                    val currentFile = layoutFile
                    if (editor != null && currentFile != null) {
                        // Mode edit tata letak: editor kontrol Zynz yang sama dengan di game Java.
                        ControlEditor(
                            viewModel = editor,
                            targetFile = currentFile,
                            exit = { stopEditing() },
                            menuExit = {
                                editor.showExitEditorDialog(context = activity, onExit = { stopEditing() })
                            }
                        )
                    } else {
                        val obs = observable
                        if (obs != null) {
                            ControlBoxLayout(
                                modifier = Modifier.fillMaxSize(),
                                observedLayout = obs,
                                eventHandler = handler,
                                isCursorGrabbing = true,
                                checkOccupiedPointers = { occupied.contains(it) },
                                opacity = { (opacity.toFloat() / 100f).coerceIn(0f, 1f) },
                                onOccupiedPointer = { occupied.add(it) },
                                onReleasePointer = { occupied.remove(it) },
                                isDark = isLauncherInDarkTheme(),
                            ) {
                                // Area lihat: geseran jari di luar tombol memutar kamera lewat stik kanan.
                                val sensitivity = remember { 10f * density }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(Unit) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = true)
                                                if (occupied.contains(down.id)) return@awaitEachGesture
                                                while (true) {
                                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) break
                                                    val d = change.position - change.previousPosition
                                                    if (d != Offset.Zero) {
                                                        look(d.x / sensitivity, -d.y / sensitivity, schedule = true)
                                                        change.consume()
                                                    }
                                                }
                                                look(0f, 0f, schedule = false)
                                            }
                                        }
                                )
                            }
                        }

                        GameMenuSubscreen(
                            state = menuState,
                            controlMenuTabIndex = controlTab,
                            onControlMenuTabChange = { controlTab = it },
                            gamepadViewModel = gamepadViewModel,
                            closeScreen = { menuState = MenuState.HIDE },
                            onForceClose = { forceCloseState = ForceCloseOperation.Show },
                            onSwitchLog = { onLogs?.let { ui.post(it) } },
                            onOpenNoteWeaver = { unsupported() },
                            onOpenZynzTify = {
                                menuState = MenuState.HIDE
                                openLauncher("zynztify")
                            },
                            // Terracotta (LAN) berjalan di proses Java; tombolnya disembunyikan untuk Rust Edition.
                            enableTerracotta = false,
                            onOpenTerracottaMenu = { unsupported() },
                            onRefreshWindowSize = { unsupported() },
                            onInputMethod = { unsupported() },
                            onSendKeycode = { unsupported() },
                            onReplacementControl = { replacementState = ReplacementControlState.Show },
                            onEditLayout = { startEditing() },
                            onShowToast = { text, duration ->
                                Toast.makeText(activity, text.toAndroidString(activity), duration).show()
                            }
                        )

                        if (GameUiSettings.showMenuBall.state) {
                            DraggableGameBall(
                                position = GameUiSettings.menuBallPos.state,
                                onPositionChanged = { GameUiSettings.menuBallPos.updateState(it) },
                                onSavePos = { GameUiSettings.menuBallPos.save() },
                                // Mesin Rust tidak memberi tahu FPS: hanya memori yang ditampilkan.
                                gameFps = { null },
                                fpsDisplayMode = GameUiSettings.fpsDisplayMode.state,
                                fpsHistory = { emptyList() },
                                fpsMax = { 0 },
                                fpsMin = { 0 },
                                showMemory = GameUiSettings.showMemory.state,
                                opened = menuState == MenuState.SHOW,
                                alpha = GameUiSettings.menuBallOpacity.state / 100f,
                                onClick = { toggleMenu() }
                            )
                        }
                    }

                    ForceCloseOperation(
                        operation = forceCloseState,
                        onChange = { forceCloseState = it },
                        onForceClose = {
                            // Hanya proses game (:rust) yang dihentikan; launcher berjalan di proses lain.
                            activity.finishAndRemoveTask()
                            android.os.Process.killProcess(android.os.Process.myPid())
                        },
                        text = stringResource(R.string.game_menu_option_force_close_text)
                    )

                    ReplacementControlOperation(
                        operation = replacementState,
                        onChange = { replacementState = it },
                        currentLayout = layoutFile,
                        replacementControl = { replaceLayout(it) }
                    )
                }
            }
        }
        view = compose
        activity.addContentView(
            compose,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        return observable != null
    }

    fun hide() {
        ui.removeCallbacksAndMessages(null)
        keys.clear()
        triggerLeft = false
        triggerRight = false
        pulse = 0
        lookX = 0f
        lookY = 0f
        push()
        menuState = MenuState.NONE
        editorVm = null
        view?.let { v ->
            runCatching { (v.parent as? ViewGroup)?.removeView(v) }
        }
        view = null
        owner?.destroy()
        owner = null
    }

    // ----- menu, edit layout, replace layout -----

    private fun toggleMenu() {
        releaseAll()
        menuState = menuState.next()
    }

    private fun loadObservable(file: File): ObservableControlLayout? =
        runCatching { ObservableControlLayout(loadLayoutFromFile(file)) }.getOrNull()

    /** Mengganti layout kontrol (sama dengan "Ganti kontrol" di game Java): berkas dimuat ulang, tombol diganti. */
    private fun replaceLayout(file: File) {
        releaseAll()
        layoutFile = file
        observable = loadObservable(file)
        replacementState = ReplacementControlState.None
        menuState = MenuState.HIDE
    }

    /** Membuka editor kontrol di dalam game (sama dengan "Edit tata letak" di game Java). */
    private fun startEditing() {
        val file = layoutFile
        val layout = file?.let { runCatching { loadLayoutFromFile(it) }.getOrNull() }
        if (layout == null) {
            Toast.makeText(activity, "Tidak ada layout kontrol yang bisa diedit", Toast.LENGTH_SHORT).show()
            return
        }
        releaseAll()
        menuState = MenuState.HIDE
        editorVm = EditorViewModel().also { it.initLayout(layout) }
    }

    private fun stopEditing() {
        editorVm = null
        layoutFile?.let { observable = loadObservable(it) }
    }

    private fun unsupported() {
        Toast.makeText(activity, "Tidak tersedia di Rust Edition", Toast.LENGTH_SHORT).show()
    }

    private fun openLauncher(screen: String) {
        val intent = activity.packageManager.getLaunchIntentForPackage(activity.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        intent.putExtra("zynz_open_screen", screen)
        runCatching { activity.startActivity(intent) }
    }

    /** Melepas semua tombol yang sedang tertahan (saat menu atau editor dibuka). */
    private fun releaseAll() {
        keys.clear()
        triggerLeft = false
        triggerRight = false
        pulse = 0
        lookX = 0f
        lookY = 0f
        push()
    }

    // ----- event translation -----

    private fun onEvent(event: ClickEvent, pressed: Boolean) {
        when (event.type) {
            ClickEvent.Type.Key -> key(event.key, pressed)
            ClickEvent.Type.LauncherEvent -> when {
                event.key.startsWith("GLFW_MOUSE_") -> key(event.key, pressed)
                !pressed -> {}
                event.key == LAUNCHER_EVENT_SWITCH_MENU -> ui.post { toggleMenu() }
                event.key == LAUNCHER_EVENT_SCROLL_UP_SINGLE -> hotbarStep(-1)
                event.key == LAUNCHER_EVENT_SCROLL_DOWN_SINGLE -> hotbarStep(1)
            }
            else -> {}
        }
    }

    private fun key(name: String, pressed: Boolean) {
        when (name) {
            "GLFW_MOUSE_BUTTON_LEFT" -> triggerRight = pressed
            "GLFW_MOUSE_BUTTON_RIGHT" -> triggerLeft = pressed
            else -> {
                if (pressed) keys.add(name) else keys.remove(name)
                if (pressed) hotbarKey(name)
            }
        }
        push()
    }

    /** Tombol angka 1-9 menjadi LB/RB sebanyak selisih slotnya (controller tidak punya pilihan slot langsung). */
    private fun hotbarKey(name: String) {
        val prefix = "GLFW_KEY_"
        if (!name.startsWith(prefix)) return
        val n = name.removePrefix(prefix).toIntOrNull() ?: return
        if (n !in 1..9) return
        val steps = n - slot
        slot = n
        repeat(kotlin.math.abs(steps)) { i -> pulseButton(if (steps > 0) RB else LB, i * 90L) }
    }

    private fun hotbarStep(dir: Int) {
        slot = (slot + dir).coerceIn(1, 9)
        pulseButton(if (dir > 0) RB else LB, 0L)
    }

    private fun pulseButton(mask: Int, delay: Long) {
        ui.postDelayed({ pulse = pulse or mask; push() }, delay)
        ui.postDelayed({ pulse = pulse and mask.inv(); push() }, delay + 45L)
    }

    private fun look(x: Float, y: Float, schedule: Boolean) {
        lookX = x.coerceIn(-1f, 1f)
        lookY = y.coerceIn(-1f, 1f)
        ui.removeCallbacks(resetLook)
        // Jari diam tidak mengirim event: stik dilepas bila tidak ada gerakan baru.
        if (schedule) ui.postDelayed(resetLook, 60L)
        push()
    }

    private fun down(name: String) = name in keys

    private fun push() {
        var buttons = pulse
        var lx = 0f
        var ly = 0f
        if (down("GLFW_KEY_W")) ly += 1f
        if (down("GLFW_KEY_S")) ly -= 1f
        if (down("GLFW_KEY_D")) lx += 1f
        if (down("GLFW_KEY_A")) lx -= 1f
        if (down("GLFW_KEY_LEFT_CONTROL")) buttons = buttons or LS
        if (down("GLFW_KEY_SPACE")) buttons = buttons or SOUTH
        if (down("GLFW_KEY_LEFT_SHIFT")) buttons = buttons or EAST
        if (down("GLFW_KEY_Q")) buttons = buttons or WEST
        if (down("GLFW_KEY_E")) buttons = buttons or NORTH
        if (down("GLFW_KEY_ESCAPE")) buttons = buttons or START
        if (down("GLFW_KEY_TAB")) buttons = buttons or SELECT
        if (down("GLFW_KEY_UP")) buttons = buttons or UP
        if (down("GLFW_KEY_DOWN")) buttons = buttons or DOWN
        if (down("GLFW_KEY_LEFT")) buttons = buttons or LEFT
        if (down("GLFW_KEY_RIGHT")) buttons = buttons or RIGHT
        runCatching {
            pad?.invoke(
                null, buttons, lx, ly, lookX, lookY,
                if (triggerLeft) 1f else 0f, if (triggerRight) 1f else 0f,
            )
        }
    }

    /** LifecycleOwner + SavedStateRegistryOwner yang dibutuhkan Compose di activity bawaan (NativeActivity). */
    private class HostOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

        init {
            controller.performAttach()
            controller.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    private companion object {
        // Urutan bit sama dengan ZynzPad (A, B, X, Y, LB, RB, LT, RT, Select, Start, LS, RS, D-pad).
        const val SOUTH = 1
        const val EAST = 1 shl 1
        const val WEST = 1 shl 2
        const val NORTH = 1 shl 3
        const val LB = 1 shl 4
        const val RB = 1 shl 5
        const val SELECT = 1 shl 8
        const val START = 1 shl 9
        const val LS = 1 shl 10
        const val UP = 1 shl 12
        const val DOWN = 1 shl 13
        const val LEFT = 1 shl 14
        const val RIGHT = 1 shl 15
    }
}
