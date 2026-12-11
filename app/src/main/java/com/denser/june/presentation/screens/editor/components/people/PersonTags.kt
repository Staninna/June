package com.denser.june.presentation.screens.editor.components.people

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.denser.june.core.R
import com.denser.june.core.domain.model.JournalPerson
import com.denser.june.core.domain.repository.JournalRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/*
 * People on upstream's tag screens. A person is filed under the People tag `@<id>`, but who they
 * are lives on the entries: editing goes through the person's own sheet, and removing takes them
 * off every entry. Upstream's tag screens hand off to these with one call each.
 */

/**
 * Removes what [tagName] stands for: a person from every entry, or else the tag. A person is
 * never only a tag, so deleting just the tag would bring them back the next time an entry is saved.
 */
suspend fun deleteTagOrPerson(repository: JournalRepository, tagName: String) {
    if (JournalPerson.isPersonLabel(tagName)) repository.removePerson(JournalPerson.nameFromLabel(tagName))
    else repository.deleteTag(tagName)
}

/**
 * The person's own edit sheet when [tagName] is a person, instead of the tag customization sheet.
 * Returns false, showing nothing, for any other tag.
 */
@Composable
fun PersonTagEditSheet(
    tagName: String,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onRemove: () -> Unit,
): Boolean {
    val person = personOfTag(tagName) ?: return false
    val repository = koinInject<JournalRepository>()
    val everyone = LocalPeople.current.values.toList()
    PersonDetailSheet(
        person = person,
        onSave = { updated -> scope.launch { repository.updatePerson(updated) } },
        onRemove = { onRemove() },
        onDismiss = onDismiss,
        removeLabel = stringResource(R.string.people_remove_everywhere),
        everyone = everyone,
    )
    return true
}

/** Title and warning of the delete sheet: removing a person says what happens to their entries. */
@Composable
fun deleteTagTexts(tagName: String): Pair<String, String> =
    if (personOfTag(tagName) != null) {
        stringResource(R.string.people_delete_title) to stringResource(R.string.people_delete_warning)
    } else {
        stringResource(R.string.delete_tag_title) to stringResource(R.string.delete_tag_warning)
    }

/**
 * The person's header (context, entry count, their contact) at the top of a person's tag page.
 * Returns false, showing nothing, for any other tag.
 */
@Composable
fun PersonTagHeader(
    tagName: String,
    entryCount: Int,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
): Boolean {
    val person = personOfTag(tagName) ?: return false
    val context = LocalContext.current
    PersonHeader(
        person = person,
        entryCount = entryCount,
        onEdit = onEdit,
        onOpenContact = { lookupKey ->
            if (!openContact(context, lookupKey)) {
                Toast.makeText(context, R.string.people_contact_unavailable, Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier,
    )
    return true
}
