@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.reflect.KProperty

/*
 * The text of the message input field. Compose keeps it in a
 * TextFieldState. The two helpers here let the rest of the code work
 * with a simple TextFieldValue (the text and the cursor in one object).
 */

/**
 * Reads and writes the text and the cursor of [state] like a normal
 * variable: var input by MessageInputText(state)
 */
class MessageInputText(private val state: TextFieldState)
{
    operator fun getValue(owner: Any?, property: KProperty<*>): TextFieldValue
    {
        return TextFieldValue(text = state.text.toString(), selection = state.selection)
    }

    operator fun setValue(owner: Any?, property: KProperty<*>, new_value: TextFieldValue)
    {
        state.edit {
            replace(0, length, new_value.text)
            selection = new_value.selection
        }
    }
}

/**
 * Is called for every change that the user makes, before it is shown.
 * [change_text] gets the text before and after the change and returns
 * the text that is used.
 */
fun message_input_transformation(change_text: (TextFieldValue, TextFieldValue) -> TextFieldValue): InputTransformation
{
    return InputTransformation {
        val old_input = TextFieldValue(text = originalText.toString(), selection = originalSelection)
        val new_input = TextFieldValue(text = asCharSequence().toString(), selection = selection)
        val used_input = change_text(old_input, new_input)
        if (used_input.text != new_input.text)
        {
            replace(0, length, used_input.text)
            selection = used_input.selection
        }
    }
}
