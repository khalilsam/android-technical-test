package fr.leboncoin.androidrecruitmenttestapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.tokens.darkSparkColors
import com.adevinta.spark.tokens.lightSparkColors
import fr.leboncoin.androidrecruitmenttestapp.navigation.AppNavHost
import fr.leboncoin.androidrecruitmenttestapp.utils.AnalyticsHelper
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val analyticsHelper: AnalyticsHelper by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val colors = if (isSystemInDarkTheme()) darkSparkColors() else lightSparkColors()
            SparkTheme(colors = colors) {
                AppNavHost(analyticsHelper = analyticsHelper)
            }
        }
    }
}
