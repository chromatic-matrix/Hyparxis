package net.magnum.suite

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** God-forms: the way out always follows the way in; an entry is remembered. Book reviews: his decision on the phone wins, a left-out book is hidden. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = android.app.Application::class)
class GodFormTest {
    private val c get() = RuntimeEnvironment.getApplication()
    @Test fun outAfterIn() = GodForm.WAYS.forEach { w -> val id = w.stages.map { it.id }; assertEquals(id.toSet().size, id.size); assertEquals(listOf("enter", "within", "leave", "banish"), id.takeLast(4))
        val i = id.indexOf("within"); assertFalse(GodForm.mayGoBack(w, i, true)); assertFalse(GodForm.mayGoBack(w, i + 1, true)); assertFalse(GodForm.mayGoBack(w, i + 2, false)); assertTrue(GodForm.mayGoBack(w, id.indexOf("enter"), false)); assertFalse(GodForm.mayGoBack(w, 0, false)) }
    @Test fun remembered() { assertNull(GodForm.worn(c)); GodForm.enter(c, "Djehuti", "short", 5L); assertEquals(GodForm.Worn("Djehuti", "short", 5L), GodForm.worn(c)); GodForm.left(c); assertNull(GodForm.worn(c)) }
    @Test fun reviews() { val a = BookReviews.all(c); assertTrue(a.size >= 27); assertTrue(a.values.all { it.best.isNotEmpty() && it.what.isNotBlank() }); val id = a.keys.first { it.endsWith("THE-0006") }
        assertEquals("parts", BookReviews.use(c, id)); assertTrue(BookReviews.leftOut(c).isEmpty()); BookReviews.decide(c, id, "out"); assertEquals(setOf(id), BookReviews.leftOut(c)); assertTrue("Leave out" in BookReviews.text(c)) }
}
