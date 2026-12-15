package net.magus.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import net.magnum.ui.*

/** Full public-domain texts for practice (Mathers' Abramelin, Dee's Keys, Barrett's Talismanic Magic), from assets/pd_texts.json. */
class TextsActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val src = JsonPd(this, "pd_texts.json")
        setContent { MagnumTheme(Brass) { PdLibraryScreen(src) { finish() } } }
    }
}

/** Warnock's talisman election (shared ui TalismanScreen). */
class TalismanActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); setContent { MagnumTheme(Brass) { TalismanScreen(Brass) { finish() } } } }
}

/** Scrying: speculum, methods from the owner's books, the moment's hour and tattva, and the record of sittings (shared ui ScryingScreen). */
class ScryActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { ScryingScreen(Brass, { finish() }) } } }
}

/** Hebrew amulets, seals and squares from Swart (shared ui AmuletsScreen; data in assets/amulets.json). */
class AmuletActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); val planet = intent?.getStringExtra("planet").orEmpty(); setContent { MagnumTheme(Brass) { net.magnum.ui.AmuletsScreen(Brass, { finish() }, planet) } } }
}

/** The Daniel almanac (shared ui DanielAlmanacScreen; data in assets/daniel.json). */
class DanielActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.DanielAlmanacScreen(Brass, { finish() }) } } }
}

/** The Heptameron circle for the hour (shared ui HeptameronCircleScreen; data in assets/hept_circle.json, Barrett 1801). */
class CircleActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.HeptameronCircleScreen(Brass, { finish() }) } } }
}

/** Planetary condition by sect and solar phase (shared ui ConditionScreen; rules from Demetra George). */
class ConditionActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.ConditionScreen(Brass, { finish() }) } } }
}

/** Warnock's natal talisman test and the genius name (shared ui GeniusScreen). */
class GeniusActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.GeniusScreen(Brass, { finish() }) } } }
}

/** The Golden Dawn telesmatic image builder (shared ui TelesmaticScreen). */
class TelesmaticActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.TelesmaticScreen(Brass, { finish() }) } } }
}

/** The Cube of Space (shared ui CubeOfSpaceScreen). */
class CubeActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.CubeOfSpaceScreen(Brass, { finish() }) } } }
}

/** Hekate's lunar month (shared ui HekateMonthScreen). */
class HekateActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.HekateMonthScreen(Brass, { finish() }) } } }
}

/** Luck and games of chance (shared ui LuckScreen). */
class LuckActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.LuckScreen(Brass, { finish() }) } } }
}

/** Verified source disagreements (shared ui VariantsScreen). */
class VariantsActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.VariantsScreen(Brass, { finish() }) } } }
}

/** Figure Atlas (shared ui FigureGalleryScreen). */
class FiguresActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.FigureGalleryScreen(Brass, { finish() }) } } }
}

/** Practice journal (shared ui PracticeLogScreen). */
class JournalActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.PracticeLogScreen(Brass, onBack = { finish() }) } } }
}

/** 3D orrery (shared ui Orrery3DScreen). */
class OrreryActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.Orrery3DScreen(Brass, { finish() }) } } }
}

/** The Four Worlds in 3D (shared ui FourWorldsScreen). */
class FourWorldsActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.FourWorldsScreen(net.magnum.core.CoreDb.get(this), Brass, { finish() }) } } }
}

/** Armillary sphere in Filament 3D (shared ui ArmillaryScreen). */
class ArmillaryActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.ArmillaryScreen(Brass, { finish() }) } } }
}

/** Study: spaced-repetition flashcards, curriculum, quizzes (shared ui StudyScreen). */
class StudyActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.StudyScreen(net.magnum.core.CoreDb.get(this), Brass, { finish() }) } } }
}

/** Astrology toolkit: returns, horary, synastry (shared ui AstroToolsScreen). */
class AstroToolsActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.AstroToolsScreen(Brass, { finish() }) } } }
}

/** Divination journal across all methods (shared ui). */
class DivinationJournalActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.DivinationJournalScreen(Brass, { finish() }) } } }
}

/** Audio studio (shared ui). */
class AudioStudioActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.AudioStudioScreen(Brass, { finish() }) } } }
}

/** Daily recitations (shared ui). */
class RecitationActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b); net.magnum.core.Settings.load(this); setContent { MagnumTheme(Brass) { net.magnum.ui.RecitationScreen(Brass, { finish() }) } } }
}
