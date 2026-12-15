package net.magnum.core

/**
 * "How to / Diagram / Pose / Pronounce" for a ritual step (requirement P3-058/P3-060): read from the step's own words, this offers the
 * figure to trace, the posture of a named sign, and how to say the divine names it contains. Postures and pronunciations are the common
 * Golden Dawn teaching (Regardie, The Golden Dawn; Kraig, Modern Magick), labelled as tradition; they are guides, not the only form.
 */
object StepGuide {
    data class Pose(val name: String, val how: String)
    data class Say(val word: String, val spoken: String, val meaning: String)
    data class Figure(val kind: String, val which: String, val invoking: Boolean)
    data class Guide(val poses: List<Pose>, val says: List<Say>, val figure: Figure?)

    val POSES = listOf(
        listOf("qabalistic cross") to Pose("Qabalistic Cross", "Touch the forehead (Ateh), the breast or groin (Malkuth), the right shoulder (ve-Geburah), the left shoulder (ve-Gedulah); clasp the hands at the breast (le-Olahm, Amen). Imagine a beam of light along each line."),
        listOf("sign of the enterer", "sign of horus", "enterer") to Pose("Sign of the Enterer (Horus)", "Step forward with the left foot, throw the body and both arms forward, hands flat and palms down, as if projecting force out of the eyes and hands; head level."),
        listOf("sign of silence", "sign of harpocrates", "harpocrates") to Pose("Sign of Silence (Harpocrates)", "Bring the left foot back, stand upright, and lay the forefinger of the left hand on the lips; the right hand hangs at the side."),
        listOf("osiris slain") to Pose("Sign of Osiris Slain (L.V.X.)", "Stand with the arms stretched out level at the sides, the body making a cross; head slightly bowed."),
        listOf("isis mourning", "osiris mourning") to Pose("Sign of Isis Mourning (L)", "Right arm raised straight up, left arm straight out to the side, the two making the letter L; head bowed towards the left hand."),
        listOf("apophis", "typhon") to Pose("Sign of Apophis and Typhon (V)", "Both arms raised above the head and apart, making a V; head thrown back."),
        listOf("osiris risen") to Pose("Sign of Osiris Risen (X)", "Cross the arms on the breast, right over left, head bowed."),
        listOf("god-form", "god form", "assume the form") to Pose("Assuming a god-form", "Stand still and build the image of the deity around your own body, of your height, facing as you face; breathe into it until it feels worn, then speak as it."),
        listOf("vibrat") to Pose("Vibrating a name", "Breathe in fully, imagine the name forming in the heart, then let it sound on the out-breath, deep and slow, so the chest and the space seem to resonate. One name per breath."),
    )
    val SAYS = listOf(
        listOf("yhvh", "yod he vau he", "tetragrammaton") to Say("YHVH", "Yod-Heh-Vahv-Heh (letter by letter)", "the Name of four letters"),
        listOf("adni", "adonai") to Say("ADNI (Adonai)", "Ah-doh-nye", "my Lord"),
        listOf("ahih", "eheieh") to Say("AHIH (Eheieh)", "Eh-heh-yeh", "I am, I shall be"),
        listOf("agla") to Say("AGLA", "Ah-gah-lah", "notariqon of Atah Gibor le-Olam Adonai, Thou art mighty for ever, O Lord"),
        listOf("ateh") to Say("Ateh", "Ah-tah", "Thine (is)"),
        listOf("malkuth") to Say("Malkuth", "Mahl-kooth", "the Kingdom"),
        listOf("geburah") to Say("ve-Geburah", "veh-Geh-boo-rah", "and the Power"),
        listOf("gedulah") to Say("ve-Gedulah", "veh-Geh-doo-lah", "and the Glory"),
        listOf("olahm", "olam") to Say("le-Olahm", "leh-Oh-lahm", "for ever"),
        listOf("ararita") to Say("ARARITA", "Ah-rah-ree-tah", "notariqon: One is His beginning, one is His individuality, His permutation is one"),
        listOf("raphael") to Say("Raphael", "Rah-fah-ehl", "archangel of the East (air)"),
        listOf("gabriel") to Say("Gabriel", "Gah-bree-ehl", "archangel of the West (water)"),
        listOf("michael") to Say("Michael", "Mee-khah-ehl", "archangel of the South (fire)"),
        listOf("auriel", "uriel") to Say("Auriel", "Aw-ree-ehl", "archangel of the North (earth)"),
        listOf("elohim") to Say("Elohim", "El-oh-heem", "God (plural form)"),
        listOf("shaddai el chai") to Say("Shaddai El Chai", "Shah-dye El Khye", "Almighty Living God"),
    )
    private val ELEMENTS = listOf("earth", "air", "water", "fire")
    private val PLANETS = listOf("Saturn", "Jupiter", "Mars", "Venus", "Mercury", "Moon")
    fun guide(step: String): Guide { val s = step.lowercase()
        val poses = POSES.filter { (keys, _) -> keys.any { s.contains(it) } }.map { it.second }.distinctBy { it.name }
        val says = SAYS.filter { (keys, _) -> keys.any { Regex("\\b" + Regex.escape(it) + "\\b").containsMatchIn(s) } }.map { it.second }
        val banish = s.contains("banish"); val inv = !banish
        val fig = when {
            s.contains("pentagram") -> Figure("pentagram", ELEMENTS.firstOrNull { s.contains(it) } ?: "earth", s.contains("invok") || !banish)
            s.contains("hexagram") -> PLANETS.firstOrNull { s.contains(it.lowercase()) }?.let { Figure("hexagram", it, inv) }
            else -> null }
        return Guide(poses, says, fig) }
}
