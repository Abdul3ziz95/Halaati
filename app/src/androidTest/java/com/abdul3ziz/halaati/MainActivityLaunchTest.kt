package com.abdul3ziz.halaati

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumented smoke test: app launches and shows its (localized) name on Home. */
@RunWith(AndroidJUnit4::class)
class MainActivityLaunchTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsAppName() {
        val name = rule.activity.getString(R.string.app_name)
        rule.onNodeWithText(name).assertExists()
    }
}
