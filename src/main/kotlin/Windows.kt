import com.sun.jna.Function
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import org.lwjgl.util.tinyfd.TinyFileDialogs
import java.io.File

internal interface Kernel : StdCallLibrary {
    fun LoadLibraryW(name: WString): Pointer?
    fun GetProcAddress(module: Pointer, ordinal: Pointer): Pointer?
}
internal interface Dwm : StdCallLibrary {
    fun DwmSetWindowAttribute(window: Pointer, attribute: Int, value: IntByReference, size: Int): Int
}

/** Темна тема системних вікон (uxtheme №135 — SetPreferredAppMode, 2 = завжди темна). */
fun darkDialogs() {
    runCatching {
        val kernel = Native.load("kernel32", Kernel::class.java)
        val theme = kernel.LoadLibraryW(WString("uxtheme.dll")) ?: return
        val address = kernel.GetProcAddress(theme, Pointer.createConstant(135)) ?: return
        Function.getFunction(address, Function.ALT_CONVENTION).invokeInt(arrayOf<Any>(2))
    }
}

fun darkTitle(window: java.awt.Window) {
    runCatching {
        Native.load("dwmapi", Dwm::class.java).DwmSetWindowAttribute(Native.getWindowPointer(window), 20, IntByReference(1), 4)
    }
}

/** Стандартне вікно Windows для вибору папки. */
fun pickFolder(start: File?): File? =
    TinyFileDialogs.tinyfd_selectFolderDialog("Виберіть папку", start?.path ?: "")?.let(::File)
