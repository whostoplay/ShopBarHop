package org.menagerie.shophopbarhop.ui.navigation

/**
 * A sealed class that defines the screens in the application.
 *
 * Each screen is represented by an object that extends this class and has a unique route.
 *
 * @property route The route of the screen, used for navigation.
 */
sealed class Screen(val route: String) {
    /**
     * The home screen, which displays the list of saved barcodes.
     */
    object Home : Screen("home")

    /**
     * The camera screen, used for scanning new barcodes.
     */
    object Camera : Screen("camera")
}
