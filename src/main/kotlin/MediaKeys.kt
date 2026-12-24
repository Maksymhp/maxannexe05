import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.win32.StdCallLibrary
import javax.swing.SwingUtilities
import kotlin.concurrent.thread

internal interface Keys : StdCallLibrary {
    fun RegisterHotKey(window: Pointer?, id: Int, modifiers: Int, key: Int): Int
    fun UnregisterHotKey(window: Pointer?, id: Int): Int
    fun PeekMessageW(message: Pointer, window: Pointer?, min: Int, max: Int, remove: Int): Int
}

/** Клавіші плей/пауза та перемикання пісень. Зайняті лише поки в плеєрі є пісня. */
fun mediaKeys() {
    thread(isDaemon = true) {
        val user = runCatching { Native.load("user32", Keys::class.java) }.getOrNull() ?: return@thread
        val codes = listOf(0xB3, 0xB0, 0xB1) // плей/пауза, наступна, попередня
        val message = Memory(64)
        var taken = false
        while (true) {
            val need = Player.current != null
            if (need != taken) {
                codes.forEach { if (need) user.RegisterHotKey(null, it, 0, it) else user.UnregisterHotKey(null, it) }
                taken = need
            }
            while (user.PeekMessageW(message, null, 0x312, 0x312, 1) != 0) {
                val id = message.getInt(Native.POINTER_SIZE * 2L)
                SwingUtilities.invokeLater {
                    when (id) { 0xB3 -> Player.toggle(); 0xB0 -> Player.step(1); 0xB1 -> Player.step(-1) }
                }
            }
            Thread.sleep(40)
        }
    }
}
