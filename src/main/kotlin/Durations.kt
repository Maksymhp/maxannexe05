import androidx.compose.runtime.*
import javafx.application.Platform
import javafx.scene.media.Media
import javafx.scene.media.MediaPlayer
import java.io.File

/** Тривалість mp3 у секундах; читається один раз у фоні. */
object Durations {
    private val known = mutableStateMapOf<String, Int>()
    private val asked = HashSet<String>()
    private val open = HashSet<MediaPlayer>()

    fun of(path: String): Int {
        if (asked.add(path)) {
            Player.queue // гарантує, що JavaFX уже запущено
            Platform.runLater {
                runCatching {
                    val p = MediaPlayer(Media(File(path).toURI().toString()))
                    open.add(p)
                    p.setOnReady { known[path] = p.media.duration.toSeconds().toInt(); open.remove(p); p.dispose() }
                    p.setOnError { open.remove(p); p.dispose() }
                }
            }
        }
        return known[path] ?: 0
    }
}
