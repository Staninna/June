package com.denser.june.presentation.screens.editor

import com.denser.june.core.domain.model.JournalPerson
import com.denser.june.core.domain.model.resolvePeople
import com.denser.june.core.domain.model.unifyPeople
import com.denser.june.core.domain.model.withPerson

/*
 * The people on the entry being edited, as plain steps on [EditorState]. EditorVM (upstream's
 * file) only calls these; writing a changed person to every entry stays in the view model.
 */

/** The entry with [tags]; any `@name` among them becomes a person on it. */
internal fun EditorState.withTags(tags: List<String>): EditorState = withLabels(tags, people)

/** The entry with the tags and people edited together in the tags dialog. */
internal fun EditorState.withLabels(tags: List<String>, people: List<JournalPerson>): EditorState {
    val unified = unifyPeople(tags, people, knownPeople)
    return copy(tags = unified.tags, people = unified.people.resolvePeople(knownPeople))
}

internal fun EditorState.withPersonAdded(person: JournalPerson): EditorState = copy(people = people.withPerson(person))

internal fun EditorState.withPersonChanged(person: JournalPerson): EditorState =
    copy(people = people.map { if (it.id == person.id) person else it })

internal fun EditorState.withoutPerson(id: String): EditorState = copy(people = people.filterNot { it.id == id })

/**
 * The entry once the journal's people are known. A new entry started from a person (its route
 * carried `@<id>` or `@name`) gets that person now.
 */
internal fun EditorState.withKnownPeople(known: List<JournalPerson>): EditorState {
    val started = pendingPeople.mapNotNull { label ->
        known.firstOrNull { it.key == label }
            ?: JournalPerson.nameFromLabel(label).takeIf { it.isNotEmpty() }?.let(JournalPerson::named)
    }
    val people = started.fold(people) { all, person -> all.withPerson(person) }.resolvePeople(known)
    return copy(knownPeople = known, people = people, pendingPeople = emptyList())
}

/** The person as the journal knew them before an edit: on this entry, or on any other. */
internal fun EditorState.personWithId(id: String): JournalPerson? =
    people.firstOrNull { it.id == id } ?: knownPeople.firstOrNull { it.id == id }

/**
 * The entry's labels as upstream's tag sheet picks them: its tags, then each person as `@<id>`.
 * People are filed under that label, so they show and toggle in the sheet like any People tag.
 */
internal val EditorState.labelKeys: List<String>
    get() = com.denser.june.core.domain.model.labelKeys(tags, people)

/**
 * The tag library for upstream's tag sheet: the journal's tags, plus the people on this entry who
 * are not stored yet, so they show by name too.
 */
internal val EditorState.labelLibrary: List<com.denser.june.core.domain.model.Tag>
    get() {
        val listed = availableTags.mapTo(HashSet()) { it.name }
        val unlisted = people.filter { it.key !in listed }.map { person ->
            com.denser.june.core.domain.model.Tag(
                name = person.key,
                category = com.denser.june.core.domain.model.enums.TagCategory.People,
                displayName = person.name.trim(),
            )
        }
        return availableTags + unlisted
    }

/**
 * The tags and people picked in upstream's tag sheet: a label `@<id>` is that person, anything
 * else stays a tag (an `@name` among them becomes a person in [withLabels]).
 */
internal fun EditorState.splitLabelKeys(labels: List<String>): Pair<List<String>, List<JournalPerson>> {
    val tags = mutableListOf<String>()
    val picked = mutableListOf<JournalPerson>()
    for (label in labels) {
        val person = if (JournalPerson.isPersonLabel(label)) personWithId(JournalPerson.nameFromLabel(label)) else null
        if (person != null) picked += person else tags += label
    }
    return tags to picked
}
