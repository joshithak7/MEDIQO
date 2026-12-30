package com.example.mediqo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppStatusBadge
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.MediQOTheme
import org.junit.Rule
import org.junit.Test

class MediQOUiTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun designSystemComponents_renderCorrectly() {
        rule.setContent {
            MediQOTheme {
                AppPrimaryButton(text = "Sign In Securely", onClick = {})
                AppStatusBadge(label = "Verified", textColor = AppColors.SuccessGreen, backgroundColor = AppColors.SuccessGreenBg)
            }
        }
        rule.onNodeWithText("Sign In Securely").assertIsDisplayed()
        rule.onNodeWithText("Verified").assertIsDisplayed()
    }
}
