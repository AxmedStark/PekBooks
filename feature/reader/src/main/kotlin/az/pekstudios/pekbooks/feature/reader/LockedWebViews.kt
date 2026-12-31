package az.pekstudios.pekbooks.feature.reader

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.core.view.children
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager

/**
 * A book gets nothing but its own pages: no internet, no files, no place on the map, no storage.
 * This is the last wall, behind the cleaner and the rules inside every page.
 */
internal object LockedWebViews : FragmentManager.FragmentLifecycleCallbacks() {

    override fun onFragmentViewCreated(fm: FragmentManager, f: Fragment, v: View, savedInstanceState: Bundle?) = lock(v)

    private fun lock(view: View) {
        if (view is WebView) {
            view.settings.apply {
                blockNetworkLoads = true
                allowFileAccess = false
                allowContentAccess = false
                setGeolocationEnabled(false)
                domStorageEnabled = false
            }
        }
        if (view is ViewGroup) view.children.forEach(::lock)
    }
}
