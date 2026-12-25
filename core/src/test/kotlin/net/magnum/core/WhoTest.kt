package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.io.File
class WhoTest {
    private val d by lazy { Who.read(File("build-assets/who.tsvz").inputStream()) }
    private fun one(n: String, p: String) = d.named(n, p).first { it.name == n && it.people == p }
    @Test fun figures() { assertTrue(d.all.size > 27000); val h = one("Hermes", "Greek"); assertTrue(h.beside.contains("Egyptian" to "Thoth")); assertTrue("commerce" in h.offices); assertEquals(false, h.female)
        assertTrue(d.parents(h).map { d.all[it.to].name }.containsAll(listOf("Zeus", "Maia"))); assertEquals("Achilles", d.find("Akhilleus").first().name); assertEquals("Odin", d.find("Yggr").first().name)
        println(d.offices.take(20)); println("sun " + d.sexes("the sun").take(12)); println("moon " + d.sexes("the moon").take(12)) }
    @Test fun everyLinkIsHeldFromBothEnds() { val inv = mapOf('P' to 'C', 'C' to 'P', 'S' to 'S', 'B' to 'B'); d.all.forEach { o -> o.kin.forEach { k -> assertTrue("${o.name} ${k.rel} ${d.all[k.to].name}", d.all[k.to].kin.any { it.to == o.i && it.rel == inv[k.rel] }) } } }
    @Test fun roads() { val p = listOf("Achilles" to "Ajax", "Achilles" to "Zeus", "Helen" to "Clytemnestra", "Medea" to "Circe", "Heracles" to "Perseus", "Hector" to "Paris", "Apollo" to "Dionysus", "Orestes" to "Atreus")
        p.forEach { (a, b) -> val x = d.named(a, "Greek").maxBy { it.kin.size }; val y = d.named(b, "Greek").maxBy { it.kin.size }; val r = d.road(x.i, y.i); println("$a > $b: ${r?.let { d.blood(it) }} | ${r?.let { d.say(it) }}") }
        val o = d.road(one("Orestes", "Greek").i, one("Atreus", "Greek").i)!!; assertEquals("grandson", d.blood(o)); val z = d.road(one("Hermes", "Greek").i, one("Zeus", "Greek").i)!!; assertEquals("son", d.blood(z)) }
    @Test fun kindred() { listOf("Thoth" to "Egyptian", "Freya" to "Norse", "Hephaestus" to "Greek").forEach { (a, p) -> println("$a: " + d.kindred(one(a, p)).map { "${it.first.name} (${it.first.people}) ${it.second}" }) } }
}
