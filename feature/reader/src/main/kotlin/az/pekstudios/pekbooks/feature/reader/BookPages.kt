@file:OptIn(ExperimentalReadiumApi::class)

package az.pekstudios.pekbooks.feature.reader

import android.view.View
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.commitNow
import org.readium.r2.navigator.DecorableNavigator
import org.readium.r2.navigator.Decoration
import org.readium.r2.navigator.HyperlinkNavigator
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.input.InputListener
import org.readium.r2.navigator.input.TapEvent
import org.readium.r2.navigator.util.DirectionalNavigationAdapter
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.AbsoluteUrl

/** Can be seen on light, sepia and dark pages. */
private val FOUND_COLOR = Color(0xFFFFC107)

private const val FOUND = "found"

/**
 * The text of the book, shown by Readium. A tap on the left or right edge turns the page, any
 * other one is an [onTap]. [startPlace] counts only when the pages are shown for the first time.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BookPages(
    book: Publication,
    startPlace: Locator?,
    preferences: EpubPreferences,
    state: BookPagesState,
    onPlaceChange: (Locator) -> Unit,
    onTap: () -> Unit,
    onLinkClick: (AbsoluteUrl) -> Unit,
) {
    val activity = LocalActivity.current as FragmentActivity
    val currentOnPlaceChange by rememberUpdatedState(onPlaceChange)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLinkClick by rememberUpdatedState(onLinkClick)

    // For a moment the last reader can still be there. With the same id the pages would land in that one.
    val pagesId = remember { View.generateViewId() }

    AndroidView(
        factory = { context ->
            PagesFrame(context).apply { addView(FragmentContainerView(context).apply { id = pagesId }) }
        },
        // The same space with and without the bars of the phone, or the text would jump with every tap.
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)),
    )

    DisposableEffect(book, activity) {
        val fragments = activity.supportFragmentManager
        val listener = object : EpubNavigatorFragment.Listener {
            override fun onExternalLinkActivated(url: AbsoluteUrl) = currentOnLinkClick(url)

            override fun shouldFollowInternalLink(link: Link, context: HyperlinkNavigator.LinkContext?): Boolean {
                state.follow(link)
                return false
            }
        }
        val navigator = EpubNavigatorFactory(book)
            .createFragmentFactory(
                initialLocator = startPlace,
                initialPreferences = preferences,
                listener = listener,
                configuration = EpubNavigatorFragment.Configuration().apply { shouldApplyInsetsPadding = false },
            )
            .instantiate(activity.classLoader, EpubNavigatorFragment::class.java.name) as EpubNavigatorFragment

        // First of all, because the pages start to load as soon as they are on the screen.
        fragments.registerFragmentLifecycleCallbacks(LockedWebViews, true)
        fragments.commitNow(allowStateLoss = true) { replace(pagesId, navigator) }
        navigator.addInputListener(DirectionalNavigationAdapter(navigator))
        navigator.addInputListener(
            object : InputListener {
                override fun onTap(event: TapEvent): Boolean {
                    currentOnTap()
                    return true
                }
            },
        )
        state.navigator = navigator

        onDispose {
            state.navigator = null
            fragments.unregisterFragmentLifecycleCallbacks(LockedWebViews)
            if (!fragments.isDestroyed) fragments.commitNow(allowStateLoss = true) { remove(navigator) }
        }
    }

    LaunchedEffect(state.navigator, preferences) {
        (state.navigator as? EpubNavigatorFragment)?.submitPreferences(preferences)
    }
    LaunchedEffect(state.navigator, state.marked) {
        val style = Decoration.Style.Highlight(tint = FOUND_COLOR.toArgb())
        val marks = listOfNotNull(state.marked).map { Decoration(FOUND, it, style) }
        (state.navigator as? DecorableNavigator)?.applyDecorations(marks, group = FOUND)
    }
    LaunchedEffect(state.navigator) {
        state.navigator?.currentLocator?.collect {
            state.placesBeforeLinks.onPlaceChange()
            currentOnPlaceChange(it)
        }
    }
}
