package az.pekstudios.pekbooks.feature.reader

import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commitNow
import org.readium.r2.navigator.epub.EpubNavigatorFragment

/**
 * When Android creates an activity again, it also brings back the pages of the reader. But they can't live
 * without their book, which has to be opened first. The reader makes new pages then, at the same place.
 * [restore] is `super.onCreate` of the activity.
 */
fun FragmentActivity.createWithoutOldReader(restore: () -> Unit) {
    supportFragmentManager.fragmentFactory = EpubNavigatorFragment.createDummyFactory()
    restore()
    val old = supportFragmentManager.fragments.filterIsInstance<EpubNavigatorFragment>()
    if (old.isNotEmpty()) supportFragmentManager.commitNow(allowStateLoss = true) { old.forEach(::remove) }
}
