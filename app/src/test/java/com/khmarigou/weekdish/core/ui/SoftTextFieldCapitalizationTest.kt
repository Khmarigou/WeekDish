package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Test

class SoftTextFieldCapitalizationTest {

    @Test
    fun `free text fields start with a capital letter`() {
        assertEquals(KeyboardCapitalization.Sentences, KeyboardOptions.Default.withSentenceCapitalization().capitalization)
        val withAction = KeyboardOptions(imeAction = ImeAction.Done).withSentenceCapitalization()
        assertEquals(KeyboardCapitalization.Sentences, withAction.capitalization)
        assertEquals(ImeAction.Done, withAction.imeAction)
    }

    @Test
    fun `addresses, numbers and explicit choices are left alone`() {
        val url = KeyboardOptions(keyboardType = KeyboardType.Uri).withSentenceCapitalization()
        assertEquals(KeyboardCapitalization.Unspecified, url.capitalization)
        val number = KeyboardOptions(keyboardType = KeyboardType.Number).withSentenceCapitalization()
        assertEquals(KeyboardCapitalization.Unspecified, number.capitalization)
        val none = KeyboardOptions(capitalization = KeyboardCapitalization.None).withSentenceCapitalization()
        assertEquals(KeyboardCapitalization.None, none.capitalization)
    }
}
