import androidx.compose.runtime.*
import javafx.application.Platform
import javafx.scene.media.Media
import javafx.scene.media.MediaPlayer
import javafx.util.Duration
import java.io.File

object Player {
    var current by mutableStateOf<Track?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    var position by mutableStateOf(0f)
        private set
    var shuffle by mutableStateOf(false)
    var queue by mutableStateOf(listOf<Track>())
        private set
    private var mp: MediaPlayer? = null
    /** Наступна пісня вибирається заздалегідь, щоб її встигнути завантажити. */
    private var planned: String? = null

    init {
        Platform.startup {}
        Platform.setImplicitExit(false)
    }

    fun volume(v: Float) {
        Library.volume = v
        fx { mp?.volume = v.toDouble() }
    }

    private fun fx(block: () -> Unit) = Platform.runLater(block)

    fun play(t: Track, from: List<Track>) {
        Engine.cancelPreview()
        queue = from.filter { it.playable }
        plan(t.id)
        if (current?.id == t.id && mp != null) { toggle(); return }
        current = t
        position = 0f
        fx {
            mp?.dispose()
            mp = null
            playing = false
            runCatching {
                val p = MediaPlayer(Media(File(t.audio).toURI().toString()))
                p.volume = Library.volume.toDouble()
                p.setOnPlaying { playing = true }
                p.setOnPaused { playing = false }
                p.setOnStopped { playing = false }
                p.setOnEndOfMedia { if (queue.size > 1) javax.swing.SwingUtilities.invokeLater { step(1) } else p.stop() }
                p.currentTimeProperty().addListener { _, _, now ->
                    val total = p.totalDuration?.toMillis() ?: 0.0
                    if (total > 0) position = (now.toMillis() / total).toFloat().coerceIn(0f, 1f)
                }
                p.play()
                mp = p
            }
        }
    }

    fun toggle() {
        Engine.preparing?.let { return }
        if (current == null) Library.tracks.firstOrNull { it.playable }?.let { play(it, Library.tracks) }
        else fx { if (playing) mp?.pause() else mp?.play() }
    }

    fun seek(f: Float) {
        position = f
        fx { mp?.let { it.seek(Duration.millis(it.totalDuration.toMillis() * f)) } }
    }

    private fun plan(id: String) {
        val i = queue.indexOfFirst { it.id == id }
        planned = if (queue.size < 2) null
            else if (shuffle) queue.indices.filter { it != i }.random().let { queue[it].id }
            else queue[(i + 1).mod(queue.size)].id
        planned?.let { Engine.prefetch(it) }
    }

    fun step(d: Int) {
        if (queue.isEmpty()) return
        // поки наступна ще вантажиться, рахуємо вже від неї
        val base = Engine.preparing ?: current?.id
        val i = queue.indexOfFirst { it.id == base }
        val ready = queue.indexOfFirst { it.id == planned }.takeIf { d > 0 && base == current?.id && it >= 0 }
        val next = if (shuffle && queue.size > 1) ready ?: queue.indices.filter { it != i }.random()
        else (i + d).mod(queue.size)
        Engine.open(queue[next], queue)
    }

    fun skipFrom(id: String, list: List<Track>) {
        val i = list.indexOfFirst { it.id == id }
        val next = list[(i + 1).mod(list.size)]
        if (next.id != current?.id && next.id != id) Engine.open(next, list)
    }

    fun stop() {
        current = null
        playing = false
        val released = java.util.concurrent.CountDownLatch(1)
        fx { mp?.dispose(); mp = null; released.countDown() }
        released.await(1, java.util.concurrent.TimeUnit.SECONDS) // інакше Windows не дасть видалити файл
    }
}
