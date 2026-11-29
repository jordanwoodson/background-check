package dev.bgcheck.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode

/**
 * Scrolls a screen's list until [matcher] is composed. Unfolded, Overview, Monitor and Access
 * continue in a second list to the right of the fold, tagged with the same name plus "-secondary".
 */
internal fun SemanticsNodeInteractionsProvider.scrollPaneTo(listTag: String, matcher: SemanticsMatcher) {
    runCatching { onNodeWithTag(listTag).performScrollToNode(matcher) }
        .recoverCatching { first ->
            runCatching { onNodeWithTag("$listTag-secondary").performScrollToNode(matcher) }.getOrElse { throw first }
        }.getOrThrow()
}
