import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

private val clipboard get() = Toolkit.getDefaultToolkit().systemClipboard

/** Картинка з буфера (скриншот або скопійований файл) як файл на диску. */
private fun clipboardImage(): File? = runCatching {
    if (clipboard.isDataFlavorAvailable(DataFlavor.imageFlavor)) {
        val image = clipboard.getData(DataFlavor.imageFlavor) as Image
        val copy = BufferedImage(image.getWidth(null), image.getHeight(null), BufferedImage.TYPE_INT_RGB)
        copy.createGraphics().apply { drawImage(image, 0, 0, null); dispose() }
        File.createTempFile("paste", ".png").also { it.deleteOnExit(); ImageIO.write(copy, "png", it) }
    } else if (clipboard.isDataFlavorAvailable(DataFlavor.javaFileListFlavor)) {
        (clipboard.getData(DataFlavor.javaFileListFlavor) as List<*>).filterIsInstance<File>()
            .firstOrNull { it.extension.lowercase() in listOf("png", "jpg", "jpeg") }
    } else null
}.getOrNull()

/** Ctrl+V з картинкою в буфері; звичайний текст вставляється як завжди. */
fun Modifier.pasteImage(use: (File) -> Unit) = onPreviewKeyEvent {
    if (it.type != KeyEventType.KeyDown || !it.isCtrlPressed || it.key != Key.V) false
    else clipboardImage()?.let { file -> use(file); true } ?: false
}

fun copyFile(file: File) = copyFiles(listOf(file))

fun copyFiles(files: List<File>) {
    val content = object : Transferable {
        override fun getTransferDataFlavors() = arrayOf(DataFlavor.javaFileListFlavor)
        override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.javaFileListFlavor
        override fun getTransferData(flavor: DataFlavor): Any = files
    }
    clipboard.setContents(content, null)
}

fun pickPhotos(): List<File> {
    val dialog = java.awt.FileDialog(null as java.awt.Frame?, "Виберіть до 10 зображень", java.awt.FileDialog.LOAD)
    dialog.isMultipleMode = true
    dialog.file = "*.png;*.jpg;*.jpeg"
    dialog.isVisible = true
    return dialog.files.take(10)
}
