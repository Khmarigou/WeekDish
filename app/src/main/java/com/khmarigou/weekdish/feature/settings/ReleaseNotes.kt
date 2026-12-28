package com.khmarigou.weekdish.feature.settings

import androidx.annotation.ArrayRes
import com.khmarigou.weekdish.R

/** Changes of one published version, as lines in the `release_notes.xml` resources (French and English). */
data class ReleaseNotes(val version: String, @param:ArrayRes val changesRes: Int)

/** Every published version, newest first. Add the new version at the top before each release. */
val releaseHistory: List<ReleaseNotes> = listOf(
    ReleaseNotes(version = "1.5", changesRes = R.array.release_notes_1_5),
    ReleaseNotes(version = "1.4.1", changesRes = R.array.release_notes_1_4_1),
    ReleaseNotes(version = "1.4", changesRes = R.array.release_notes_1_4),
    ReleaseNotes(version = "1.3.1", changesRes = R.array.release_notes_1_3_1),
    ReleaseNotes(version = "1.3", changesRes = R.array.release_notes_1_3),
    ReleaseNotes(version = "1.2.1", changesRes = R.array.release_notes_1_2_1),
    ReleaseNotes(version = "1.2", changesRes = R.array.release_notes_1_2),
    ReleaseNotes(version = "1.1", changesRes = R.array.release_notes_1_1),
    ReleaseNotes(version = "1.0", changesRes = R.array.release_notes_1_0)
)
