package org.menagerie.shophopbarhop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import org.menagerie.shophopbarhop.ui.application.App
import org.menagerie.shophopbarhop.ui.theme.MainTheme

/**
 * The main activity for the ShopHopBarHop application.
 */
class MainActivity : ComponentActivity() {
    /**
     * @param savedInstanceState If the activity is being re-initialized after previously being
     * shut down then this Bundle contains the data it most recently supplied in
     * onSaveInstanceState(Bundle). Note: Otherwise it is null.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MainTheme {
                App(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
