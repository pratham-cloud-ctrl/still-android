package app.still.focus

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat

object StillFonts {
    @Volatile var serif: Typeface = Typeface.create("serif", Typeface.NORMAL)
        private set
    @Volatile var sans: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        private set
    fun load(context: Context) {
        serif = ResourcesCompat.getFont(context, R.font.instrument_serif) ?: serif
        sans = ResourcesCompat.getFont(context, R.font.dm_sans) ?: sans
    }
}
