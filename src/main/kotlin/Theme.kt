import androidx.compose.ui.graphics.Color

data class Palette(
    val bg: Color,
    val card: Color,
    val card2: Color,
    val accent: Color,
    val onAccent: Color,
    val muted: Color,
    val text: Color,
)
val PALETTES = listOf(
    Palette(Color(0xFF14111F), Color(0xFF1F1B30), Color(0xFF2B2543), Color(0xFFA78BFA), Color(0xFF1B1035), Color(0xFF9B95B8), Color(0xFFF3F0FF)),
    Palette(Color(0xFF0E1913), Color(0xFF16261D), Color(0xFF203629), Color(0xFF3FBF7F), Color(0xFF06190F), Color(0xFF8FB09E), Color(0xFFF0FAF4)),
    Palette(Color(0xFF0F1622), Color(0xFF172236), Color(0xFF21314D), Color(0xFF5B9DF5), Color(0xFF071526), Color(0xFF94A7C4), Color(0xFFF0F5FF)),
    Palette(Color(0xFF0D1A1B), Color(0xFF152728), Color(0xFF1F3A3B), Color(0xFF2BB3A3), Color(0xFF031A18), Color(0xFF8DB1AF), Color(0xFFEFFAF9)),
    Palette(Color(0xFF1C1011), Color(0xFF2A1819), Color(0xFF3B2224), Color(0xFFE50914), Color(0xFFFFFFFF), Color(0xFFB89597), Color(0xFFFFF0F0)),
    Palette(Color(0xFF1A140D), Color(0xFF2A2016), Color(0xFF3B2D1E), Color(0xFFE8A04A), Color(0xFF2A1805), Color(0xFFB8A58F), Color(0xFFFFF6EC)),
    Palette(Color(0xFFFFFFFF), Color(0xFFF1F3F4), Color(0xFFE2E5E9), Color(0xFF1A73E8), Color(0xFFFFFFFF), Color(0xFF5F6368), Color(0xFF202124)),
    Palette(Color(0xFF000000), Color(0xFF121212), Color(0xFF242424), Color(0xFF8AB4F8), Color(0xFF00182E), Color(0xFF9AA0A6), Color(0xFFE8EAED)),
)
val BRIGHTS = listOf(
    Color(0xFFB14DFF),
    Color(0xFF00E676),
    Color(0xFF2979FF),
    Color(0xFF1DE9B6),
    Color(0xFFE5484D),   // яскраво-червоний — колір активної пісні за замовчуванням
    Color(0xFFFF9100),
)
val NEON_BUTTONS = listOf(
    Color(0xFFBF00FF), Color(0xFF39FF14), Color(0xFF1F75FF), Color(0xFF00FFE1),
    Color(0xFFFF1F1F), Color(0xFFFF8A00), Color.White, Color.Black,
)
val NEON_PALETTES = listOf(
    Palette(Color(0xFF07030F), Color(0xFF12081F), Color(0xFF250F40), Color(0xFFBF00FF), Color(0xFFFFFFFF), Color(0xFFD59BFF), Color(0xFFFAF2FF)),
    Palette(Color(0xFF020A02), Color(0xFF071607), Color(0xFF0E2E0B), Color(0xFF39FF14), Color(0xFF031800), Color(0xFFA4EE98), Color(0xFFF3FFF0)),
    Palette(Color(0xFF02060F), Color(0xFF061024), Color(0xFF0B204A), Color(0xFF1F75FF), Color(0xFFFFFFFF), Color(0xFF93BAFF), Color(0xFFF0F6FF)),
    Palette(Color(0xFF010C0B), Color(0xFF041A18), Color(0xFF07352F), Color(0xFF00FFE1), Color(0xFF00201C), Color(0xFF8EEEE0), Color(0xFFEFFFFD)),
    Palette(Color(0xFF0F0202), Color(0xFF1F0606), Color(0xFF400C0C), Color(0xFFFF1F1F), Color(0xFFFFFFFF), Color(0xFFFF9A9A), Color(0xFFFFF0F0)),
    Palette(Color(0xFF0F0700), Color(0xFF1F1002), Color(0xFF402205), Color(0xFFFF8A00), Color(0xFF1F1000), Color(0xFFFFC27A), Color(0xFFFFF7ED)),
    Palette(Color(0xFFFFFFFF), Color(0xFFF2F4FF), Color(0xFFE0E5FF), Color(0xFF0047FF), Color(0xFFFFFFFF), Color(0xFF545A75), Color(0xFF0B0D1A)),
    Palette(Color(0xFF000000), Color(0xFF0B0B0F), Color(0xFF18181F), Color(0xFF00F5FF), Color(0xFF001A1C), Color(0xFF9FB4BC), Color(0xFFF5F5F5)),
)
