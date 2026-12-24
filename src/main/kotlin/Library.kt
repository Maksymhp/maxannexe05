import androidx.compose.runtime.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Track(val id: String, val title: String, val file: String, val video: Boolean = false, val asSong: Boolean = false, val thumb: String = "", val added: Long = 0, val own: String = "") {
    val playable get() = !video || asSong
    /** Для відео грає окрема звукова доріжка: так підходить будь-яка якість і кодек. */
    val audio get() = if (video) File(Library.home, ".audio/${id.replace(Regex("[^\\w-]"), "_")}.mp3").path else file
}

object Library {
    val home = File(System.getProperty("user.home"), "Music/maxannmussic").apply { mkdirs() }
    private val db = File(home, "library.json")
    var dir by mutableStateOf(home)
    var videoDir by mutableStateOf(File(System.getProperty("user.home"), "Videos"))
    var neon by mutableStateOf(false)
    var button by mutableStateOf(-1)
    var askVideo by mutableStateOf(true)
    /** Добірки з плейлистів YouTube: назва -> їхня папка. */
    var youtube by mutableStateOf(mapOf<String, String>())
        private set
    var volume by mutableStateOf(1f)
    var tracks by mutableStateOf(listOf<Track>())
        private set
    var lists by mutableStateOf(mapOf<String, List<String>>())
        private set
    var theme by mutableStateOf(0)
    var bright by mutableStateOf(4)

    /** Читає library.json (спільний з попередньою версією) і додає нові mp3 з папки. */
    fun scan() {
        val o = if (db.isFile) JSONObject(db.readText()) else JSONObject()
        theme = o.optInt("theme", theme)
        bright = o.optInt("bright", bright)
        neon = o.optBoolean("neon")
        askVideo = o.optBoolean("askVideo", true)
        button = o.optInt("button", -1)
        volume = o.optDouble("volume", 1.0).toFloat()
        dir = o.optString("dir").takeIf { it.isNotEmpty() }?.let(::File)?.takeIf { it.isDirectory } ?: home
        o.optString("videoDir").takeIf { it.isNotEmpty() }?.let { videoDir = File(it) }
        val y = o.optJSONObject("youtube") ?: JSONObject()
        youtube = y.keySet().associateWith { y.getString(it) }
        val t = o.optJSONObject("tracks") ?: JSONObject()
        val known = t.keySet().map { Track(it, t.getJSONObject(it).getString("title"), home.resolve(t.getJSONObject(it).getString("file")).path,
            t.getJSONObject(it).optBoolean("video"), t.getJSONObject(it).optBoolean("asSong"), t.getJSONObject(it).optString("thumb"),
            t.getJSONObject(it).optLong("added"), t.getJSONObject(it).optString("own")) }
            .filter { File(it.file).isFile }
        val names = known.map { it.file }.toSet()
        val fresh = (dir.listFiles().orEmpty().toList() + File(dir, "Music").listFiles().orEmpty()).filter { it.extension.equals("mp3", true) && it.path !in names }
            .map { Track(it.name, it.nameWithoutExtension, it.path) }
        tracks = sorted(known + fresh)
        val l = o.optJSONObject("lists") ?: JSONObject()
        lists = l.keySet().associateWith { k -> l.getJSONArray(k).let { a -> List(a.length()) { a.getString(it) } } }
        save()
    }

    fun save() {
        val t = JSONObject()
        tracks.forEach { t.put(it.id, JSONObject().put("title", it.title).put("file", it.file).put("video", it.video).put("asSong", it.asSong).put("thumb", it.thumb).put("added", it.added).put("own", it.own)) }
        val l = JSONObject()
        lists.forEach { (k, v) -> l.put(k, JSONArray(v)) }
        db.writeText(JSONObject().put("tracks", t).put("lists", l).put("theme", theme).put("bright", bright).put("neon", neon).put("askVideo", askVideo).put("youtube", JSONObject(youtube)).put("button", button).put("volume", volume.toDouble()).put("dir", dir.path).put("videoDir", videoDir.path).toString(1))
    }

    fun add(t: Track) { tracks = sorted(tracks.filter { it.id != t.id && it.file != t.file } + t.copy(added = System.currentTimeMillis())); save() }
    fun scanVideos() {
        val names = tracks.map { it.file }.toSet()
        val fresh = videoDir.listFiles().orEmpty().filter { it.extension.lowercase() in listOf("mp4", "mkv", "webm") && it.path !in names }
            .map { Track(it.path, it.nameWithoutExtension, it.path, video = true) }
        tracks = sorted(tracks + fresh)
        save()
    }

    /** Галочка «Пісня»: за першого ввімкнення ffmpeg дістає звук із відео. */
    fun toggleSong(t: Track) {
        fun set(value: Boolean) { tracks = tracks.map { if (it.id == t.id) it.copy(asSong = value) else it }; save() }
        if (t.asSong) { set(false); return }
        if (File(t.audio).isFile) { set(true); return }
        kotlin.concurrent.thread(isDaemon = true) {
            val out = File(t.audio).apply { parentFile.mkdirs() }
            val part = File(out.path + ".part.mp3")
            val ok = runCatching {
                val ffmpeg = File(System.getProperty("compose.application.resources.dir"), "python/ffmpeg.exe").path
                ProcessBuilder(ffmpeg, "-y", "-i", t.file, "-vn", "-b:a", "192k", part.path)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start().waitFor() == 0 && part.renameTo(out)
            }.getOrDefault(false)
            if (ok) javax.swing.SwingUtilities.invokeLater { set(true) }
        }
    }

    /** Нові зверху; для старих записів без часу беремо дату файлу. */
    private fun sorted(all: List<Track>) =
        all.map { if (it.added > 0) it else it.copy(added = File(it.file).lastModified()) }.sortedByDescending { it.added }

    /** Пісня чи відео може бути лише в одній добірці (улюблене окремо). */
    fun addTo(name: String, ids: List<String>) {
        if (name == FAVORITES) { favorite(ids, true); return }
        val cleared = lists.mapValues { (k, v) -> if (k == FAVORITES) v else v - ids.toSet() }
        lists = cleared + (name to cleared[name].orEmpty() + ids)
        save()
    }

    fun favorite(ids: List<String>, on: Boolean) {
        val rest = lists[FAVORITES].orEmpty() - ids.toSet()
        setList(FAVORITES, if (on) rest + ids else rest)
    }

    /** Нова добірка з плейлиста YouTube з власною папкою; повертає її назву. */
    fun newYoutube(title: String): String {
        val base = title.replace(Regex("[<>:\"/\\\\|?*\\x00-\\x1f]"), "").take(80).trim(' ', '.').ifEmpty { "Плейлист" }
        val reserved = listOf("Music", "Вся музика", "Відео", "Улюблене", "Чарти", "Налаштування", "Пошук", "Зараз грає", "Мої пісні", "Maxann")
        var name = base
        var n = 2
        while (name in lists || name in reserved || File(dir, name).exists()) name = "$base (${n++})"
        val folder = File(dir, name).apply { mkdirs() }
        youtube = youtube + (name to folder.path)
        setList(name, emptyList())
        return name
    }

    /** withSongs стирає файли; добірка з YouTube видаляється лише так, разом із папкою. */
    fun removeList(name: String, withSongs: Boolean) {
        val folder = youtube[name]?.let(::File)
        if (withSongs || folder != null) {
            val ids = lists[name].orEmpty().toSet()
            if (Player.current?.id in ids) Player.stop()
            tracks.filter { it.id in ids }.forEach(::delete)
        }
        if (folder != null && folder.name == name) folder.deleteRecursively()
        youtube = youtube - name
        dropList(name)
    }

    fun setList(name: String, ids: List<String>) { lists = lists + (name to ids.distinct()); save() }
    fun dropList(name: String) { lists = lists - name; save() }
    fun rename(id: String, title: String) { tracks = tracks.map { if (it.id == id) it.copy(title = title) else it }; save() }
    fun delete(t: Track) {
        if (!File(t.file).delete()) return
        tracks = tracks - t
        lists = lists.mapValues { it.value - t.id }
        save()
    }
}
