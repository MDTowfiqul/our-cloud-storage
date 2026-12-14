package com.drdisagree.teledrive.domain.model

/**
 * The five app color themes. Stored by name in preferences; values written by
 * older builds (the upstream seed-color names) no longer parse and fall back
 * to [MONOCHROME], which is also the default for existing users.
 */
enum class ThemeColor {
    MONOCHROME,
    EMERALD,
    OCEAN,
    SUNSET,
    VIOLET
}
