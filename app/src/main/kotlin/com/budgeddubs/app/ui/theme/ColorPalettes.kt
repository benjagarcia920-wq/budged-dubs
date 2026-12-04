package com.budgeddubs.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.budgeddubs.app.data.model.ThemePalette

data class PalettePreviewColors(
    val primary: Color,
    val secondary: Color,
    val surface: Color,
    val accent: Color,
)

/**
 * Registro extensible de paletas artesanales de Budged dubs.
 * Al ser código abierto, agregar una paleta nueva solo requiere añadir un valor a [ThemePalette]
 * y su entrada aquí en [preview], [lightScheme] y [darkScheme].
 */
object TallerPalettes {

    fun preview(palette: ThemePalette): PalettePreviewColors = when (palette) {
        ThemePalette.JADE_MINERAL -> PalettePreviewColors(Color(0xFF165E4F), Color(0xFFB87A2A), Color(0xFFF7F4EE), Color(0xFF9E4A36))
        ThemePalette.TERRACOTA_OAXACA -> PalettePreviewColors(Color(0xFFB84A2C), Color(0xFF3E6E5C), Color(0xFFFBF5EF), Color(0xFFC98B2B))
        ThemePalette.INDIGO_TALAVERA -> PalettePreviewColors(Color(0xFF22408C), Color(0xFFC98316), Color(0xFFF5F6FA), Color(0xFF1D6D7A))
        ThemePalette.AMBAR_COPAL -> PalettePreviewColors(Color(0xFF945D10), Color(0xFF274D52), Color(0xFFF9F5EB), Color(0xFF7F492C))
        ThemePalette.CUARZO_CIRUELA -> PalettePreviewColors(Color(0xFF76335C), Color(0xFF4E6E5D), Color(0xFFF8F4F7), Color(0xFF9C596E))
        ThemePalette.BOSQUE_PINO -> PalettePreviewColors(Color(0xFF1F4F38), Color(0xFF9D5A36), Color(0xFFF2F6F3), Color(0xFF4E6E3C))
        ThemePalette.OBSIDIANA_ORO -> PalettePreviewColors(Color(0xFF2B2A29), Color(0xFFB38B3A), Color(0xFFF5F3EE), Color(0xFF7A6331))
        ThemePalette.CORAL_PACIFICO -> PalettePreviewColors(Color(0xFFD65143), Color(0xFF197A82), Color(0xFFFFF6F3), Color(0xFFE08C3A))
        ThemePalette.LAVANDA_SIERRA -> PalettePreviewColors(Color(0xFF5D4C8A), Color(0xFF3E786E), Color(0xFFF5F4FA), Color(0xFF8C5D88))
        ThemePalette.CACAO_CANELA -> PalettePreviewColors(Color(0xFF6B3E26), Color(0xFFB56E38), Color(0xFFF9F4EE), Color(0xFF4F6B4E))
        ThemePalette.AZUL_AGAVE -> PalettePreviewColors(Color(0xFF1D6373), Color(0xFF6B8A5B), Color(0xFFF2F7F7), Color(0xFFC27E3A))
        ThemePalette.NOCHE_NEON -> PalettePreviewColors(Color(0xFF007A8C), Color(0xFF568203), Color(0xFFF1F7F9), Color(0xFFB83280))
        ThemePalette.DYNAMIC -> PalettePreviewColors(Color(0xFF3D647E), Color(0xFF8C6239), Color(0xFFF4F6F8), Color(0xFF567A5A))
    }

    fun lightScheme(palette: ThemePalette): ColorScheme = when (palette) {
        ThemePalette.JADE_MINERAL, ThemePalette.DYNAMIC -> lightColorScheme(
            primary = Color(0xFF165E4F),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCFECE3),
            onPrimaryContainer = Color(0xFF073229),
            secondary = Color(0xFFB07222),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFAEBCD),
            onSecondaryContainer = Color(0xFF432803),
            tertiary = Color(0xFF9E4A36),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFBE1D9),
            onTertiaryContainer = Color(0xFF44190E),
            background = Color(0xFFF6F2EA),
            onBackground = Color(0xFF1B1D1B),
            surface = Color(0xFFFFFDF8),
            onSurface = Color(0xFF1B1D1B),
            surfaceVariant = Color(0xFFEAE5DA),
            onSurfaceVariant = Color(0xFF4D4F4B),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAF7F1),
            surfaceContainer = Color(0xFFF1ECE2),
            surfaceContainerHigh = Color(0xFFE9E3D7),
            outline = Color(0xFF868277),
            outlineVariant = Color(0xFFD6D0C4),
        )

        ThemePalette.TERRACOTA_OAXACA -> lightColorScheme(
            primary = Color(0xFFB5472A),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCE0D6),
            onPrimaryContainer = Color(0xFF4A1608),
            secondary = Color(0xFF386B59),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD7EFE6),
            onSecondaryContainer = Color(0xFF113328),
            tertiary = Color(0xFFC4861C),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFBECD0),
            onTertiaryContainer = Color(0xFF4A2E02),
            background = Color(0xFFFAF3EB),
            onBackground = Color(0xFF211A17),
            surface = Color(0xFFFFFBF7),
            onSurface = Color(0xFF211A17),
            surfaceVariant = Color(0xFFEFE4D9),
            onSurfaceVariant = Color(0xFF5A4B44),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFDF6EE),
            surfaceContainer = Color(0xFFF4E9DE),
            surfaceContainerHigh = Color(0xFFEBDDD0),
            outline = Color(0xFF8F7D72),
            outlineVariant = Color(0xFFDDCFC2),
        )

        ThemePalette.INDIGO_TALAVERA -> lightColorScheme(
            primary = Color(0xFF22428F),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDCE5FF),
            onPrimaryContainer = Color(0xFF0A1D4D),
            secondary = Color(0xFFC78114),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFCECD0),
            onSecondaryContainer = Color(0xFF462A00),
            tertiary = Color(0xFF1A6D7A),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFD3EEF2),
            onTertiaryContainer = Color(0xFF07343B),
            background = Color(0xFFF4F5FA),
            onBackground = Color(0xFF171B26),
            surface = Color(0xFFFCFDFE),
            onSurface = Color(0xFF171B26),
            surfaceVariant = Color(0xFFE4E7F1),
            onSurfaceVariant = Color(0xFF484E5F),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7F8FC),
            surfaceContainer = Color(0xFFECEFF7),
            surfaceContainerHigh = Color(0xFFE3E7F2),
            outline = Color(0xFF7B8194),
            outlineVariant = Color(0xFFCFD4E2),
        )

        ThemePalette.AMBAR_COPAL -> lightColorScheme(
            primary = Color(0xFF8E580C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFBE7C6),
            onPrimaryContainer = Color(0xFF3E2400),
            secondary = Color(0xFF275056),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD4EAEF),
            onSecondaryContainer = Color(0xFF0D2D32),
            tertiary = Color(0xFF7F472B),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF6E0D5),
            onTertiaryContainer = Color(0xFF3A1A0A),
            background = Color(0xFFF8F4EA),
            onBackground = Color(0xFF1E1B16),
            surface = Color(0xFFFFFCF6),
            onSurface = Color(0xFF1E1B16),
            surfaceVariant = Color(0xFFECE5D6),
            onSurfaceVariant = Color(0xFF534C40),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAF6EE),
            surfaceContainer = Color(0xFFF1EBDF),
            surfaceContainerHigh = Color(0xFFE8E0D1),
            outline = Color(0xFF887E6E),
            outlineVariant = Color(0xFFD8CEBC),
        )

        ThemePalette.CUARZO_CIRUELA -> lightColorScheme(
            primary = Color(0xFF76325C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF8DDF0),
            onPrimaryContainer = Color(0xFF3A0F2B),
            secondary = Color(0xFF466D5B),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD7EDE2),
            onSecondaryContainer = Color(0xFF153426),
            tertiary = Color(0xFF9C5468),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFBE0E7),
            onTertiaryContainer = Color(0xFF461624),
            background = Color(0xFFF8F3F6),
            onBackground = Color(0xFF211A1E),
            surface = Color(0xFFFFFBFD),
            onSurface = Color(0xFF211A1E),
            surfaceVariant = Color(0xFFEDE2E9),
            onSurfaceVariant = Color(0xFF574A52),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAF6F8),
            surfaceContainer = Color(0xFFF2EBF0),
            surfaceContainerHigh = Color(0xFFEAE0E7),
            outline = Color(0xFF8C7B85),
            outlineVariant = Color(0xFFDACCD5),
        )

        ThemePalette.BOSQUE_PINO -> lightColorScheme(
            primary = Color(0xFF1E5239),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCDEBD9),
            onPrimaryContainer = Color(0xFF0A2E1D),
            secondary = Color(0xFF9B5833),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF9E2D4),
            onSecondaryContainer = Color(0xFF421F0B),
            tertiary = Color(0xFF4D6D3B),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFDFEDD4),
            onTertiaryContainer = Color(0xFF1D3311),
            background = Color(0xFFF2F6F2),
            onBackground = Color(0xFF181F1B),
            surface = Color(0xFFFAFDFB),
            onSurface = Color(0xFF181F1B),
            surfaceVariant = Color(0xFFE2EAE4),
            onSurfaceVariant = Color(0xFF47534B),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF5F9F6),
            surfaceContainer = Color(0xFFEBF1EC),
            surfaceContainerHigh = Color(0xFFE1E9E3),
            outline = Color(0xFF78857C),
            outlineVariant = Color(0xFFCAD5CD),
        )

        ThemePalette.OBSIDIANA_ORO -> lightColorScheme(
            primary = Color(0xFF2B2926),
            onPrimary = Color(0xFFFFF9EC),
            primaryContainer = Color(0xFFEDE2C8),
            onPrimaryContainer = Color(0xFF261E0D),
            secondary = Color(0xFFA87F2D),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF7EBD0),
            onSecondaryContainer = Color(0xFF3E2D08),
            tertiary = Color(0xFF7A6331),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFEFE6D2),
            onTertiaryContainer = Color(0xFF34270C),
            background = Color(0xFFF5F3EE),
            onBackground = Color(0xFF191816),
            surface = Color(0xFFFFFEFB),
            onSurface = Color(0xFF191816),
            surfaceVariant = Color(0xFFE8E4DC),
            onSurfaceVariant = Color(0xFF524E47),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF9F7F2),
            surfaceContainer = Color(0xFFF0ECE4),
            surfaceContainerHigh = Color(0xFFE7E2D8),
            outline = Color(0xFF837D73),
            outlineVariant = Color(0xFFD4CEC3),
        )

        ThemePalette.CORAL_PACIFICO -> lightColorScheme(
            primary = Color(0xFFD14D3F),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDFDA),
            onPrimaryContainer = Color(0xFF52120B),
            secondary = Color(0xFF17767E),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCFF0F3),
            onSecondaryContainer = Color(0xFF063438),
            tertiary = Color(0xFFD68432),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFCE9D4),
            onTertiaryContainer = Color(0xFF4A2804),
            background = Color(0xFFFFF6F3),
            onBackground = Color(0xFF241A18),
            surface = Color(0xFFFFFCFB),
            onSurface = Color(0xFF241A18),
            surfaceVariant = Color(0xFFF5E6E1),
            onSurfaceVariant = Color(0xFF5E4A45),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFF8F5),
            surfaceContainer = Color(0xFFFAEDE8),
            surfaceContainerHigh = Color(0xFFF3E2DC),
            outline = Color(0xFF937B74),
            outlineVariant = Color(0xFFE2CCC5),
        )

        ThemePalette.LAVANDA_SIERRA -> lightColorScheme(
            primary = Color(0xFF5B4987),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE6DFFF),
            onPrimaryContainer = Color(0xFF221545),
            secondary = Color(0xFF39736A),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD3EFEA),
            onSecondaryContainer = Color(0xFF0F352F),
            tertiary = Color(0xFF8C5A86),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF7E0F4),
            onTertiaryContainer = Color(0xFF3E183A),
            background = Color(0xFFF5F4FA),
            onBackground = Color(0xFF1B1924),
            surface = Color(0xFFFCFCFF),
            onSurface = Color(0xFF1B1924),
            surfaceVariant = Color(0xFFE7E4F2),
            onSurfaceVariant = Color(0xFF4E4A5C),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF8F7FC),
            surfaceContainer = Color(0xFFEFEDF6),
            surfaceContainerHigh = Color(0xFFE6E3F0),
            outline = Color(0xFF817C91),
            outlineVariant = Color(0xFFD3CEE0),
        )

        ThemePalette.CACAO_CANELA -> lightColorScheme(
            primary = Color(0xFF6B3E26),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF7DFD2),
            onPrimaryContainer = Color(0xFF341809),
            secondary = Color(0xFFB36C36),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFBE7D5),
            onSecondaryContainer = Color(0xFF442409),
            tertiary = Color(0xFF4D6B4C),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFDCECD9),
            onTertiaryContainer = Color(0xFF183017),
            background = Color(0xFFF9F4EE),
            onBackground = Color(0xFF211A15),
            surface = Color(0xFFFFFCF9),
            onSurface = Color(0xFF211A15),
            surfaceVariant = Color(0xFFEEE4DA),
            onSurfaceVariant = Color(0xFF5A4C42),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFCF7F2),
            surfaceContainer = Color(0xFFF3EAE1),
            surfaceContainerHigh = Color(0xFFEADFD4),
            outline = Color(0xFF8F7E71),
            outlineVariant = Color(0xFFDDCEC1),
        )

        ThemePalette.AZUL_AGAVE -> lightColorScheme(
            primary = Color(0xFF1C6272),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCDEBF2),
            onPrimaryContainer = Color(0xFF06303A),
            secondary = Color(0xFF658556),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFDDECD5),
            onSecondaryContainer = Color(0xFF203417),
            tertiary = Color(0xFFC07B38),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFCE9D5),
            onTertiaryContainer = Color(0xFF472706),
            background = Color(0xFFF1F7F7),
            onBackground = Color(0xFF162022),
            surface = Color(0xFFFAFEFE),
            onSurface = Color(0xFF162022),
            surfaceVariant = Color(0xFFE0ECEC),
            onSurfaceVariant = Color(0xFF445456),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF5FAFA),
            surfaceContainer = Color(0xFFEAF2F2),
            surfaceContainerHigh = Color(0xFFDFEAEB),
            outline = Color(0xFF76888A),
            outlineVariant = Color(0xFFC7D7D8),
        )

        ThemePalette.NOCHE_NEON -> lightColorScheme(
            primary = Color(0xFF007687),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFC5F2FA),
            onPrimaryContainer = Color(0xFF003139),
            secondary = Color(0xFF507D05),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFDEF5B3),
            onSecondaryContainer = Color(0xFF1E3300),
            tertiary = Color(0xFFB52F7D),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFD8EC),
            onTertiaryContainer = Color(0xFF4B0930),
            background = Color(0xFFF0F6F8),
            onBackground = Color(0xFF121C20),
            surface = Color(0xFFFAFDFF),
            onSurface = Color(0xFF121C20),
            surfaceVariant = Color(0xFFDFEAEE),
            onSurfaceVariant = Color(0xFF425258),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF4F9FB),
            surfaceContainer = Color(0xFFE8F1F4),
            surfaceContainerHigh = Color(0xFFDCE8EC),
            outline = Color(0xFF72868D),
            outlineVariant = Color(0xFFC4D6DC),
        )
    }

    fun darkScheme(palette: ThemePalette, amoled: Boolean): ColorScheme {
        val baseBg = if (amoled) Color(0xFF000000) else when (palette) {
            ThemePalette.JADE_MINERAL, ThemePalette.DYNAMIC -> Color(0xFF101514)
            ThemePalette.TERRACOTA_OAXACA -> Color(0xFF16110F)
            ThemePalette.INDIGO_TALAVERA -> Color(0xFF0E121E)
            ThemePalette.AMBAR_COPAL -> Color(0xFF14110D)
            ThemePalette.CUARZO_CIRUELA -> Color(0xFF161015)
            ThemePalette.BOSQUE_PINO -> Color(0xFF0E1411)
            ThemePalette.OBSIDIANA_ORO -> Color(0xFF111110)
            ThemePalette.CORAL_PACIFICO -> Color(0xFF181110)
            ThemePalette.LAVANDA_SIERRA -> Color(0xFF12101A)
            ThemePalette.CACAO_CANELA -> Color(0xFF16120F)
            ThemePalette.AZUL_AGAVE -> Color(0xFF0D1517)
            ThemePalette.NOCHE_NEON -> Color(0xFF0A1114)
        }
        val surface = if (amoled) Color(0xFF0A0A0A) else when (palette) {
            ThemePalette.JADE_MINERAL, ThemePalette.DYNAMIC -> Color(0xFF171E1C)
            ThemePalette.TERRACOTA_OAXACA -> Color(0xFF201815)
            ThemePalette.INDIGO_TALAVERA -> Color(0xFF161B2B)
            ThemePalette.AMBAR_COPAL -> Color(0xFF1D1913)
            ThemePalette.CUARZO_CIRUELA -> Color(0xFF20171E)
            ThemePalette.BOSQUE_PINO -> Color(0xFF151E19)
            ThemePalette.OBSIDIANA_ORO -> Color(0xFF1A1917)
            ThemePalette.CORAL_PACIFICO -> Color(0xFF221816)
            ThemePalette.LAVANDA_SIERRA -> Color(0xFF1B1826)
            ThemePalette.CACAO_CANELA -> Color(0xFF211A16)
            ThemePalette.AZUL_AGAVE -> Color(0xFF141F22)
            ThemePalette.NOCHE_NEON -> Color(0xFF111B20)
        }
        val surfaceLow = if (amoled) Color(0xFF101010) else lift(surface, 0.03f)
        val surfaceContainer = if (amoled) Color(0xFF141414) else lift(surface, 0.05f)
        val surfaceHigh = if (amoled) Color(0xFF1C1C1C) else lift(surface, 0.08f)

        return when (palette) {
            ThemePalette.JADE_MINERAL, ThemePalette.DYNAMIC -> buildDark(
                primary = Color(0xFF72D9BF), onPrimary = Color(0xFF043228), primaryCont = Color(0xFF13483C), onPrimaryCont = Color(0xFFC8F5E8),
                secondary = Color(0xFFEBB867), onSecondary = Color(0xFF3E2600), secondaryCont = Color(0xFF533910), onSecondaryCont = Color(0xFFFCE5BE),
                tertiary = Color(0xFFF2A28D), onTertiary = Color(0xFF4A190E), tertiaryCont = Color(0xFF5D291C), onTertiaryCont = Color(0xFFFDE0D7),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFECE9E2), muted = Color(0xFFB5B7B1), outline = Color(0xFF7D817C), outlineVar = Color(0xFF323937),
            )
            ThemePalette.TERRACOTA_OAXACA -> buildDark(
                primary = Color(0xFFF49578), onPrimary = Color(0xFF4E1607), primaryCont = Color(0xFF6B2814), onPrimaryCont = Color(0xFFFEE0D6),
                secondary = Color(0xFF8CD1B8), onSecondary = Color(0xFF0E3427), secondaryCont = Color(0xFF1D4B3B), onSecondaryCont = Color(0xFFD5F2E7),
                tertiary = Color(0xFFF2BE63), onTertiary = Color(0xFF422900), tertiaryCont = Color(0xFF5A3C0B), onTertiaryCont = Color(0xFFFCE9C5),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFF1E8E2), muted = Color(0xFFC2B2A9), outline = Color(0xFF8C7B72), outlineVar = Color(0xFF3D312C),
            )
            ThemePalette.INDIGO_TALAVERA -> buildDark(
                primary = Color(0xFF9AB8FF), onPrimary = Color(0xFF0A2156), primaryCont = Color(0xFF1B3472), onPrimaryCont = Color(0xFFDCE5FF),
                secondary = Color(0xFFF5BF60), onSecondary = Color(0xFF422800), secondaryCont = Color(0xFF593907), onSecondaryCont = Color(0xFFFCE9C4),
                tertiary = Color(0xFF7BD3E0), onTertiary = Color(0xFF05333A), tertiaryCont = Color(0xFF114B54), onTertiaryCont = Color(0xFFD1F1F5),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFE9ECF5), muted = Color(0xFFB1B8CC), outline = Color(0xFF7B8298), outlineVar = Color(0xFF2D344A),
            )
            ThemePalette.AMBAR_COPAL -> buildDark(
                primary = Color(0xFFF2BE64), onPrimary = Color(0xFF3E2400), primaryCont = Color(0xFF5A3806), onPrimaryCont = Color(0xFFFBE7C5),
                secondary = Color(0xFF8CCBD3), onSecondary = Color(0xFF0A2F34), secondaryCont = Color(0xFF1B454B), onSecondaryCont = Color(0xFFD3EEF2),
                tertiary = Color(0xFFE5A482), onTertiary = Color(0xFF3E1C0B), tertiaryCont = Color(0xFF582E18), onTertiaryCont = Color(0xFFF9E0D3),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFEEE8DD), muted = Color(0xFFBDB4A5), outline = Color(0xFF877E6F), outlineVar = Color(0xFF3A3429),
            )
            ThemePalette.CUARZO_CIRUELA -> buildDark(
                primary = Color(0xFFEB9FC9), onPrimary = Color(0xFF42102E), primaryCont = Color(0xFF5B2244), onPrimaryCont = Color(0xFFFADDF0),
                secondary = Color(0xFF9ACCB4), onSecondary = Color(0xFF123425), secondaryCont = Color(0xFF264C3A), onSecondaryCont = Color(0xFFD6EFE3),
                tertiary = Color(0xFFF2A6BA), onTertiary = Color(0xFF481423), tertiaryCont = Color(0xFF632839), onTertiaryCont = Color(0xFFFCE0E8),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFEFE7EC), muted = Color(0xFFC0B1BA), outline = Color(0xFF8A7A83), outlineVar = Color(0xFF3B2E36),
            )
            ThemePalette.BOSQUE_PINO -> buildDark(
                primary = Color(0xFF86D6A8), onPrimary = Color(0xFF0A321D), primaryCont = Color(0xFF184931), onPrimaryCont = Color(0xFFCDEEDB),
                secondary = Color(0xFFE7A47D), onSecondary = Color(0xFF441F0B), secondaryCont = Color(0xFF603219), onSecondaryCont = Color(0xFFFBE1D2),
                tertiary = Color(0xFFB3D39B), onTertiary = Color(0xFF1F3511), tertiaryCont = Color(0xFF344E23), onTertiaryCont = Color(0xFFDFEFD3),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFE7EFE9), muted = Color(0xFFAFBCB3), outline = Color(0xFF78857C), outlineVar = Color(0xFF2B3830),
            )
            ThemePalette.OBSIDIANA_ORO -> buildDark(
                primary = Color(0xFFE5C478), onPrimary = Color(0xFF362705), primaryCont = Color(0xFF4D3B12), onPrimaryCont = Color(0xFFFAF0D4),
                secondary = Color(0xFFC9B99B), onSecondary = Color(0xFF2D2618), secondaryCont = Color(0xFF423A2B), onSecondaryCont = Color(0xFFF1E8D8),
                tertiary = Color(0xFFD9A66C), onTertiary = Color(0xFF3B2207), tertiaryCont = Color(0xFF523514), onTertiaryCont = Color(0xFFFBE4CA),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFF2EFE8), muted = Color(0xFFBCB6AA), outline = Color(0xFF878175), outlineVar = Color(0xFF35332E),
            )
            ThemePalette.CORAL_PACIFICO -> buildDark(
                primary = Color(0xFFFF988B), onPrimary = Color(0xFF54110A), primaryCont = Color(0xFF75261D), onPrimaryCont = Color(0xFFFFDFDA),
                secondary = Color(0xFF76D6DE), onSecondary = Color(0xFF043438), secondaryCont = Color(0xFF104D52), onSecondaryCont = Color(0xFFCFF2F5),
                tertiary = Color(0xFFF6B975), onTertiary = Color(0xFF472503), tertiaryCont = Color(0xFF613A11), onTertiaryCont = Color(0xFFFEE8CF),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFF5EAE7), muted = Color(0xFFC7B2AC), outline = Color(0xFF917C76), outlineVar = Color(0xFF3F312E),
            )
            ThemePalette.LAVANDA_SIERRA -> buildDark(
                primary = Color(0xFFC4B3FF), onPrimary = Color(0xFF281952), primaryCont = Color(0xFF3F2E70), onPrimaryCont = Color(0xFFE8E0FF),
                secondary = Color(0xFF87D4C7), onSecondary = Color(0xFF0A342E), secondaryCont = Color(0xFF1C4D46), onSecondaryCont = Color(0xFFD2F1EC),
                tertiary = Color(0xFFE3A8DC), onTertiary = Color(0xFF42183E), tertiaryCont = Color(0xFF5C2D57), onTertiaryCont = Color(0xFFF8E0F5),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFECEAF5), muted = Color(0xFFB7B2C7), outline = Color(0xFF827C94), outlineVar = Color(0xFF343045),
            )
            ThemePalette.CACAO_CANELA -> buildDark(
                primary = Color(0xFFE8AC88), onPrimary = Color(0xFF421D09), primaryCont = Color(0xFF5E2F16), onPrimaryCont = Color(0xFFFCE2D4),
                secondary = Color(0xFFF0B47D), onSecondary = Color(0xFF422205), secondaryCont = Color(0xFF5E3613), onSecondaryCont = Color(0xFFFCE7D2),
                tertiary = Color(0xFFA2CA9F), onTertiary = Color(0xFF173316), tertiaryCont = Color(0xFF2C4A2B), onTertiaryCont = Color(0xFFDCEFD9),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFF0E8E1), muted = Color(0xFFC2B3A7), outline = Color(0xFF8D7D71), outlineVar = Color(0xFF3C322B),
            )
            ThemePalette.AZUL_AGAVE -> buildDark(
                primary = Color(0xFF7FD2E3), onPrimary = Color(0xFF04323C), primaryCont = Color(0xFF114B57), onPrimaryCont = Color(0xFFCDEEF5),
                secondary = Color(0xFFA9CE98), onSecondary = Color(0xFF1C3513), secondaryCont = Color(0xFF324D27), onSecondaryCont = Color(0xFFDFEFD7),
                tertiary = Color(0xFFF2B678), onTertiary = Color(0xFF452404), tertiaryCont = Color(0xFF603711), onTertiaryCont = Color(0xFFFEE8D2),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFE7F0F0), muted = Color(0xFFADBCBE), outline = Color(0xFF77888A), outlineVar = Color(0xFF2B393B),
            )
            ThemePalette.NOCHE_NEON -> buildDark(
                primary = Color(0xFF5CE6FA), onPrimary = Color(0xFF00333B), primaryCont = Color(0xFF004F5B), onPrimaryCont = Color(0xFFC6F6FE),
                secondary = Color(0xFFB5EC5E), onSecondary = Color(0xFF1E3300), secondaryCont = Color(0xFF314D08), onSecondaryCont = Color(0xFFE1F9B6),
                tertiary = Color(0xFFFF88CA), onTertiary = Color(0xFF4F0933), tertiaryCont = Color(0xFF6D194A), onTertiaryCont = Color(0xFFFFD8ED),
                bg = baseBg, surface = surface, sLow = surfaceLow, sCont = surfaceContainer, sHigh = surfaceHigh,
                fg = Color(0xFFE8F3F7), muted = Color(0xFFAABEC5), outline = Color(0xFF728890), outlineVar = Color(0xFF27373E),
            )
        }
    }

    private fun lift(color: Color, delta: Float): Color = Color(
        red = (color.red + delta).coerceAtMost(1f),
        green = (color.green + delta).coerceAtMost(1f),
        blue = (color.blue + delta).coerceAtMost(1f),
    )

    private fun buildDark(
        primary: Color,
        onPrimary: Color,
        primaryCont: Color,
        onPrimaryCont: Color,
        secondary: Color,
        onSecondary: Color,
        secondaryCont: Color,
        onSecondaryCont: Color,
        tertiary: Color,
        onTertiary: Color,
        tertiaryCont: Color,
        onTertiaryCont: Color,
        bg: Color,
        surface: Color,
        sLow: Color,
        sCont: Color,
        sHigh: Color,
        fg: Color,
        muted: Color,
        outline: Color,
        outlineVar: Color,
    ): ColorScheme = darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryCont,
        onPrimaryContainer = onPrimaryCont,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryCont,
        onSecondaryContainer = onSecondaryCont,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryCont,
        onTertiaryContainer = onTertiaryCont,
        background = bg,
        onBackground = fg,
        surface = surface,
        onSurface = fg,
        surfaceVariant = sHigh,
        onSurfaceVariant = muted,
        surfaceContainerLowest = bg,
        surfaceContainerLow = sLow,
        surfaceContainer = sCont,
        surfaceContainerHigh = sHigh,
        outline = outline,
        outlineVariant = outlineVar,
    )
}
