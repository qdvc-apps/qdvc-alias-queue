package qdvc.aliasqueue.android.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import qdvc.aliasqueue.android.app.model.Alias
import qdvc.aliasqueue.android.app.model.AliasBook
import qdvc.aliasqueue.android.app.util.AliasParsing
import qdvc.aliasqueue.android.app.util.DateFormatting
import qdvc.aliasqueue.android.app.util.Messages
import qdvc.aliasqueue.android.app.util.Spelling
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

class PureLogicTest {

    // --- helpers ------------------------------------------------------------ //

    private fun ids(): () -> String {
        var n = 0
        return { "id${++n}" }
    }

    private fun queued(id: String, address: String = "$id@example.com") =
        Alias(id = id, address = address, addedAt = 0)

    private fun used(id: String, at: Long, service: String? = null) =
        Alias(id = id, address = "$id@example.com", addedAt = 0, usedAt = at, service = service)

    private fun queueIds(all: List<Alias>) = AliasBook.queue(all).map { it.id }

    // --- AliasBook: adding -------------------------------------------------- //

    @Test
    fun addAppendsToTheBackOfTheQueue() {
        val start = listOf(queued("a"), used("u", 5), queued("b"))
        val r = AliasBook.add(start, listOf("x@duck.com", "y@duck.com"), now = 9, newId = ids())
        assertEquals(listOf("a", "b", "id1", "id2"), queueIds(r.list))
        assertEquals(9L, r.added.first().addedAt)
        assertTrue(r.duplicates.isEmpty())
    }

    @Test
    fun addSkipsAddressesAlreadyListedEvenIfUsedAndIgnoresCase() {
        val start = listOf(queued("a", "Quiet.Fox@duck.com"), used("u", 5))
        val r = AliasBook.add(
            start,
            listOf("quiet.fox@DUCK.com", "u@example.com", "new@duck.com"),
            now = 1,
            newId = ids(),
        )
        assertEquals(listOf("quiet.fox@DUCK.com", "u@example.com"), r.duplicates)
        assertEquals(listOf("new@duck.com"), r.added.map { it.address })
    }

    // --- AliasBook: marking used and undoing --------------------------------- //

    @Test
    fun markUsedRecordsServiceAndTime_andBlankServiceMeansNotRecorded() {
        val start = listOf(queued("a"), queued("b"))
        val after = AliasBook.markUsed(start, "a", "  Harbourview Hotel ", "   ", now = 42)!!
        val a = after.first { it.id == "a" }
        assertEquals(42L, a.usedAt)
        assertEquals("Harbourview Hotel", a.service)
        assertNull(a.note)
        assertEquals(listOf("b"), queueIds(after))

        val blank = AliasBook.markUsed(start, "b", "", null, now = 1)!!
        assertNull(blank.first { it.id == "b" }.service)
    }

    @Test
    fun markUsedOnAMissingOrAlreadyUsedAliasIsNotAChange() {
        val start = listOf(queued("a"), used("u", 3))
        assertNull(AliasBook.markUsed(start, "nope", "x", null, 1))
        assertNull(AliasBook.markUsed(start, "u", "x", null, 1))
    }

    @Test
    fun undoReturnsTheAliasToTheSameQueuePosition() {
        val start = listOf(queued("a"), queued("b"), queued("c"), queued("d"))
        val index = AliasBook.queueIndexOf(start, "c")
        assertEquals(2, index)
        val marked = AliasBook.markUsed(start, "c", "Gym", "locker 12", now = 7)!!
        val undone = AliasBook.returnToQueue(marked, "c", index)!!
        assertEquals(listOf("a", "b", "c", "d"), queueIds(undone))
        val c = undone.first { it.id == "c" }
        assertNull(c.usedAt)
        assertNull(c.service)
        assertNull(c.note)
    }

    @Test
    fun returnToQueueAtZeroPutsItNext_pastTheEndPutsItLast() {
        val start = listOf(used("u", 1), queued("a"), used("v", 2), queued("b"))
        assertEquals(listOf("u", "a", "b"), queueIds(AliasBook.returnToQueue(start, "u", 0)!!))
        assertEquals(listOf("v", "a", "b"), queueIds(AliasBook.returnToQueue(start, "v", 0)!!))
        assertEquals(listOf("a", "b", "v"), queueIds(AliasBook.returnToQueue(start, "v", 99)!!))
        assertNull(AliasBook.returnToQueue(start, "a", 0)) // not used
    }

    // --- AliasBook: moving, editing, deleting -------------------------------- //

    @Test
    fun moveToFrontAndBackSkipUsedEntries() {
        val start = listOf(queued("a"), used("u", 1), queued("b"), queued("c"))
        assertEquals(listOf("c", "a", "b"), queueIds(AliasBook.moveToFront(start, "c")!!))
        assertEquals(listOf("b", "c", "a"), queueIds(AliasBook.moveToBack(start, "a")!!))
    }

    @Test
    fun movesThatChangeNothingReturnNull() {
        val start = listOf(queued("a"), queued("b"))
        assertNull(AliasBook.moveToFront(start, "a"))
        assertNull(AliasBook.moveToBack(start, "b"))
        assertNull(AliasBook.moveToFront(listOf(used("u", 1)), "u"))
    }

    @Test
    fun editRecordOnlyAppliesToUsedAliasesAndReportsNoOpEdits() {
        val start = listOf(used("u", 1, service = "Old"), queued("a"))
        val edited = AliasBook.editRecord(start, "u", "New", "note")!!
        assertEquals("New", edited.first { it.id == "u" }.service)
        assertEquals("note", edited.first { it.id == "u" }.note)
        assertNull(AliasBook.editRecord(start, "u", " Old ", ""))
        assertNull(AliasBook.editRecord(start, "a", "x", null))
    }

    @Test
    fun deleteRemovesOnlyThatEntry() {
        val start = listOf(queued("a"), queued("b"))
        assertEquals(listOf("b"), AliasBook.delete(start, "a")!!.map { it.id })
        assertNull(AliasBook.delete(start, "zzz"))
    }

    @Test
    fun usedIsMostRecentFirst() {
        val start = listOf(used("old", 1), queued("a"), used("new", 9), used("mid", 5))
        assertEquals(listOf("new", "mid", "old"), AliasBook.used(start).map { it.id })
    }

    // --- AliasBook: importing ----------------------------------------------- //

    @Test
    fun mergeKeepsLocalCopiesAndRenamesClashingIds() {
        val local = listOf(queued("a", "same@duck.com"), queued("b"))
        val incoming = listOf(
            Alias("x", "SAME@duck.com", 0, usedAt = 3, service = "Theirs"),
            Alias("b", "other@duck.com", 0),
            Alias("y", "gone@duck.com", 0, usedAt = 4, service = "Cafe"),
        )
        val r = AliasBook.merge(local, incoming, newId = { "fresh" })
        assertEquals(2, r.added)
        assertEquals(1, r.skipped)
        assertNull(r.list.first { it.id == "a" }.service) // local record untouched
        assertEquals("other@duck.com", r.list.first { it.id == "fresh" }.address)
        assertEquals(listOf("a", "b", "fresh"), queueIds(r.list))
        assertEquals("Cafe", r.list.first { it.id == "y" }.service)
    }

    // --- parsing ------------------------------------------------------------ //

    @Test
    fun parseSplitsOnLinesSpacesCommasAndSemicolons() {
        val r = AliasParsing.parse("a1@duck.com\nb2@duck.com, c3@duck.com;d4@duck.com  e5@duck.com")
        assertEquals(
            listOf("a1@duck.com", "b2@duck.com", "c3@duck.com", "d4@duck.com", "e5@duck.com"),
            r.valid,
        )
        assertTrue(r.invalid.isEmpty())
    }

    @Test
    fun parseStripsMailtoBracketsQuotesAndSentenceDots() {
        val r = AliasParsing.parse("<mailto:Quiet.Fox+tag@mozmail.com>. \"x_y-z@example.co.uk\" (k@duck.com).")
        assertEquals(listOf("Quiet.Fox+tag@mozmail.com", "x_y-z@example.co.uk", "k@duck.com"), r.valid)
    }

    @Test
    fun parseReportsWhatItCouldNotReadAndCountsRepeats() {
        val r = AliasParsing.parse("good@duck.com notanemail @duck.com x@nodot GOOD@duck.com a@-bad.com")
        assertEquals(listOf("good@duck.com"), r.valid)
        assertEquals(listOf("notanemail", "@duck.com", "x@nodot", "a@-bad.com"), r.invalid)
        assertEquals(1, r.repeated)
    }

    @Test
    fun parseOfBlankTextIsEmpty() {
        val r = AliasParsing.parse("  \n , ; ")
        assertTrue(r.valid.isEmpty())
        assertTrue(r.invalid.isEmpty())
        assertFalse(AliasParsing.isAddress(""))
    }

    // --- spelling ----------------------------------------------------------- //

    @Test
    fun spellUsesNatoForTheLocalPartAndWordsForTheDomain() {
        val spoken = Spelling.spell("aB3.x-_+@duck.com").map { it.spoken }
        assertEquals(
            listOf(
                "Alfa", "Capital Bravo", "Three", "dot", "X-ray", "dash", "underscore", "plus",
                "at", "duck", "dot", "com",
            ),
            spoken,
        )
    }

    @Test
    fun spellCopesWithOddInput() {
        assertEquals(listOf("Alfa", "Bravo"), Spelling.spell("ab").map { it.spoken })
        // Empty domain labels (a typo such as "a..b") are skipped rather than spoken.
        assertEquals(listOf("X-ray", "at", "a", "dot", "b"), Spelling.spell("x@a..b").map { it.spoken })
        assertEquals("#", Spelling.spellChar('#').spoken)
    }

    // --- dates -------------------------------------------------------------- //

    private val zone = ZoneId.of("Europe/London")

    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun describeNamesTodayAndYesterdayByCalendarDay() {
        val now = at(2026, 12, 21, 0, 10)
        assertEquals("Today, 00:05", DateFormatting.describe(at(2026, 12, 21, 0, 5), now, zone, Locale.UK, true))
        assertEquals("Yesterday, 23:55", DateFormatting.describe(at(2026, 12, 20, 23, 55), now, zone, Locale.UK, true))
        assertEquals("19 Dec 2026, 08:00", DateFormatting.describe(at(2026, 12, 19, 8, 0), now, zone, Locale.UK, true))
    }

    @Test
    fun backupFileNameUsesTheLocalDate() {
        assertEquals(
            "qdvc-alias-queue-backup-2026-12-21.json",
            DateFormatting.backupFileName(at(2026, 12, 21, 23, 59), zone),
        )
    }

    // --- messages ----------------------------------------------------------- //

    @Test
    fun messagesCountProperly() {
        assertEquals("Added 1 alias.", Messages.added(1, 0, 0))
        assertEquals(
            "Added 3 aliases. Skipped 2 already in your list. 1 entry wasn't recognised.",
            Messages.added(3, 2, 1),
        )
        assertEquals("No aliases added. 2 entries weren't recognised.", Messages.added(0, 0, 2))
        assertEquals("3 ready to add, 1 not recognised", Messages.addPreview(3, 0, 1))
        assertEquals("2 ready to add, 1 already in your list", Messages.addPreview(2, 1, 0))
        assertEquals("", Messages.addPreview(0, 0, 0))
        assertEquals("Nothing new to import. Skipped 4 already in your list.", Messages.imported(0, 4))
        assertEquals("Marked as used for Gym.", Messages.markedUsed(" Gym "))
        assertEquals("Marked as used.", Messages.markedUsed(null))
    }

    @Test
    fun lowStockWarningRespectsTheThresholdAndCanBeTurnedOff() {
        assertNull(Messages.lowStock(queued = 5, warnAt = 4))
        assertEquals("Only 4 aliases left in the queue.", Messages.lowStock(4, 4))
        assertEquals("Only 1 alias left in the queue.", Messages.lowStock(1, 4))
        assertNull(Messages.lowStock(0, 4))
        assertNull(Messages.lowStock(1, 0))
    }
}
