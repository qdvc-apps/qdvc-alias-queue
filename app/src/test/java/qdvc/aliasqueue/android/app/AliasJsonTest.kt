package qdvc.aliasqueue.android.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import qdvc.aliasqueue.android.app.data.AliasJson
import qdvc.aliasqueue.android.app.model.Alias

/**
 * Round trips through the real writer and parser. Needs the real org.json on the
 * test classpath (`testImplementation(libs.org.json)`), because local unit tests
 * otherwise see Android's stubs, which throw.
 */
class AliasJsonTest {

    @Test
    fun roundTripKeepsEveryFieldAndTheOrder() {
        val list = listOf(
            Alias("b", "b@duck.com", 10),
            Alias("u", "u@duck.com", 5, usedAt = 99, service = "Harbourview Hotel", note = "Room 4\n\"quoted\""),
            Alias("a", "a@duck.com", 20),
        )
        assertEquals(list, AliasJson.decode(AliasJson.encode(list)))
    }

    @Test
    fun anEmptyListRoundTrips() {
        assertEquals(emptyList<Alias>(), AliasJson.decode(AliasJson.encode(emptyList())))
    }

    @Test(expected = AliasJson.NotOurFormat::class)
    fun someoneElsesJsonIsRefused() {
        AliasJson.decode("""{"aliases": []}""")
    }

    @Test(expected = AliasJson.NotOurFormat::class)
    fun aNewerFormatIsRefusedRatherThanHalfRead() {
        AliasJson.decode("""{"format":"qdvc-alias-queue","version":99,"aliases":[]}""")
    }

    @Test(expected = Exception::class)
    fun damagedTextThrowsInsteadOfReadingAsEmpty() {
        AliasJson.decode("""{"format":"qdvc-alias-queue","version":1,"aliases":[{"address":""")
    }

    @Test
    fun entriesWithoutAnAddressAreSkippedAndMissingFieldsDefault() {
        val decoded = AliasJson.decode(
            """{"format":"qdvc-alias-queue","version":1,"aliases":[
                 {"id":"x"},
                 {"address":"k@duck.com"}
               ]}"""
        )
        assertEquals(1, decoded.size)
        assertEquals("k@duck.com", decoded[0].address)
        assertEquals(0L, decoded[0].addedAt)
        assertTrue(decoded[0].id.isNotBlank())
        assertEquals(null, decoded[0].usedAt)
    }
}
