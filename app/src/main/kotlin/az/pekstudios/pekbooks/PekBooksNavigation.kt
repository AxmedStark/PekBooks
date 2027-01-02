package az.pekstudios.pekbooks

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.feature.library.HomeScreen
import az.pekstudios.pekbooks.feature.library.OpenFileScreen
import az.pekstudios.pekbooks.feature.reader.ReaderScreen
import az.pekstudios.pekbooks.feature.search.SearchScreen
import kotlinx.serialization.Serializable

@Serializable
internal data object HomeRoute

@Serializable
internal data object SearchRoute

/** Holds the id as text, because the navigation library can only save simple values. */
@Serializable
internal data class ReaderRoute(val bookKey: String)

/** The address of a single file that the user chose. */
@Serializable
internal data class OpenFileRoute(val address: String)

internal fun NavGraphBuilder.pekBooksScreens(navController: NavController) {
    composable<HomeRoute> {
        HomeScreen(
            onBookClick = navController::openReader,
            onFileChosen = navController::openFile,
            onSearchClick = navController::openSearch,
        )
    }

    composable<SearchRoute> { SearchScreen(onBackClick = navController::leaveSearch) }

    // Without an animation. Else an open book would still be fading out while the next one is already there,
    // and it shows the phone's bars when it is gone.
    composable<OpenFileRoute>(enterTransition = { EnterTransition.None }) { backStackEntry ->
        OpenFileScreen(
            address = backStackEntry.toRoute<OpenFileRoute>().address,
            onOpened = navController::openReader,
            onBackClick = navController::leaveFile,
        )
    }

    composable<ReaderRoute>(
        exitTransition = { if (targetState.destination.hasRoute<OpenFileRoute>()) ExitTransition.None else null },
    ) { backStackEntry ->
        ReaderScreen(bookId = backStackEntry.bookId(), onBackClick = navController::leaveReader)
    }
}

/** Two quick taps must not open it twice. */
internal fun NavController.openSearch() {
    navigate(SearchRoute) {
        launchSingleTop = true
    }
}

internal fun NavController.leaveSearch() {
    popBackStack<SearchRoute>(inclusive = true)
}

/** Whatever was open is closed, so the way back always leads to the first screen. */
internal fun NavController.openFile(address: String) {
    navigate(OpenFileRoute(address)) {
        popUpTo<HomeRoute>()
    }
}

/** The reader takes the place of the screen that copied the file. */
internal fun NavController.openReader(id: BookId) {
    navigate(ReaderRoute(id.key)) {
        popUpTo<HomeRoute>()
    }
}

internal fun NavController.leaveFile() {
    popBackStack<OpenFileRoute>(inclusive = true)
}

/** A second quick tap must not close the first screen too, that would leave an empty one. */
internal fun NavController.leaveReader() {
    popBackStack<ReaderRoute>(inclusive = true)
}

internal fun NavBackStackEntry.bookId(): BookId = BookId(toRoute<ReaderRoute>().bookKey)
