package qdvc.aliasqueue.android.app.model

/**
 * One alias address.
 *
 * The app keeps every alias in a single list. The **unused** entries, in list
 * order, are the queue: the first unused entry is the one handed out next. A
 * **used** entry records when it was handed out ([usedAt]) and for what
 * ([service]), plus an optional free-text [note]. The position of a used entry
 * in the list carries no meaning.
 *
 * [id] is an app-level identity that never changes, so a record can be edited or
 * returned to the queue without being confused with another entry that happens
 * to share its address.
 */
data class Alias(
    val id: String,
    val address: String,
    val addedAt: Long,
    val usedAt: Long? = null,
    val service: String? = null,
    val note: String? = null,
) {
    val isUsed: Boolean get() = usedAt != null
}
