import androidx.compose.runtime.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.swing.SwingUtilities
import kotlin.concurrent.thread

/** Знайдений плейлист: оригінальна назва та пісні. */
data class Mix(val id: String, val title: String, val songs: List<Found>)

/** «Чарти»: пошук добірок трьома мовами, по дві за раз. */
object Charts {
    var query by mutableStateOf("")
    var items by mutableStateOf(listOf<Mix>())
        private set
    var status by mutableStateOf("")
        private set
    var note by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var end by mutableStateOf(false)
        private set
    /** Скільки пісень показано в розгорнутому острівці; згорнутий показує 5. */
    var shown by mutableStateOf(mapOf<String, Int>())
        private set
    private val hiddenFile = File(Library.home, "hidden.txt")
    /** Добірки, які користувач прибрав назавжди. */
    @Volatile private var hidden = if (hiddenFile.isFile) hiddenFile.readLines().filter { it.isNotBlank() }.toSet() else emptySet()
    /** id плейлиста -> назва збереженої добірки. */
    var saved by mutableStateOf(mapOf<String, String>())
        private set
    private var session: Session? = null

    fun toggle(mix: Mix) { shown = if (mix.id in shown) shown - mix.id else shown + (mix.id to minOf(100, mix.songs.size)) }
    fun showNext(mix: Mix) { shown = shown + (mix.id to minOf((shown[mix.id] ?: 0) + 100, mix.songs.size)) }
    fun hide(id: String) {
        hidden = hidden + id
        runCatching { hiddenFile.writeText(hidden.joinToString("\n")) }
        items = items.filter { it.id != id }
        if (items.isEmpty()) more()
    }
    fun save(mix: Mix) { saved = saved + (mix.id to Engine.saveList(mix.title, mix.songs)) }

    fun search() {
        session = Session(query.trim())
        items = emptyList(); shown = emptyMap(); note = ""; end = false; busy = false
        more()
    }

    fun more() {
        val s = session ?: return
        if (busy || end) return
        busy = true
        status = if (items.isEmpty()) "Шукаю добірки…" else ""
        thread(isDaemon = true) {
            val answer = runCatching { s.next() }
            SwingUtilities.invokeLater {
                if (s !== session) return@invokeLater
                busy = false
                note = s.note
                answer.onSuccess { found ->
                    items = items + found.filter { it.id !in hidden }
                    end = found.size < 2
                    status = if (items.isEmpty()) "Добірок не знайдено" else ""
                }.onFailure { end = true; status = "Помилка: ${it.message}" }
            }
        }
    }

    private fun norm(t: String) = t.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    /** Стан одного запиту; next() викликається лише з одного фонового потоку за раз. */
    private class Session(val query: String) {
        var note = ""
        private var variants = listOf<String>()
        private var count = 0
        private val queue = ArrayDeque<Pair<String, String>>()
        private val ids = HashSet<String>()
        private val titles = HashSet<String>()
        private val contents = mutableListOf<Set<String>>()

        private fun translations(): List<String> {
            if (query.isEmpty()) {
                val year = java.time.Year.now().value
                return listOf("популярна музика $year", "популярная музыка $year", "popular music $year")
            }
            return runCatching { (listOf(query) + Gemini.translate(query)).distinctBy { it.lowercase() } }
                .getOrElse { note = "Без перекладу: ${it.message}"; listOf(query) }
        }

        private fun refill() {
            count += 15
            val cmd = JSONObject().put("cmd", "lists").put("qs", JSONArray(variants)).put("n", count)
            val a = Engine.run(cmd) as JSONArray
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val id = o.getString("id")
                if (id !in hidden && ids.add(id)) queue.add(id to o.getString("title"))
            }
        }

        private fun songs(id: String): List<Found> = runCatching {
            val data = Engine.run(JSONObject().put("cmd", "playlist").put("list", id).put("n", 500)) as JSONObject
            data.getJSONArray("entries").found().filter { it.duration > 0 }.distinctBy { it.id }
        }.getOrDefault(emptyList())

        fun next(): List<Mix> {
            if (variants.isEmpty()) variants = translations()
            val result = mutableListOf<Mix>()
            while (result.size < 2) {
                if (queue.isEmpty() && count < 90) refill()
                if (queue.isEmpty()) { if (count < 90) continue else break }
                val batch = mutableListOf<Pair<String, String>>()
                while (batch.size < 2 - result.size && queue.isNotEmpty()) {
                    val c = queue.removeFirst()
                    if (norm(c.second) !in titles) batch.add(c)
                }
                val loaded = Array(batch.size) { emptyList<Found>() }
                batch.mapIndexed { i, c -> thread(isDaemon = true) { loaded[i] = songs(c.first) } }.forEach { it.join() }
                batch.forEachIndexed { i, (id, title) ->
                    val set = loaded[i].map { it.id }.toSet()
                    // повтор: та сама назва або більшість пісень уже були в іншій добірці
                    val repeat = contents.any { old -> set.count { it in old } > 0.6 * minOf(set.size, old.size) }
                    if (set.size >= 3 && !repeat && titles.add(norm(title))) {
                        contents.add(set)
                        result.add(Mix(id, title, loaded[i]))
                    }
                }
            }
            return result
        }
    }
}
