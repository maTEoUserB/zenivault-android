package pl.finances.zenivault.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import pl.finances.zenivault.R
import pl.finances.zenivault.toShortText
import pl.finances.zenivault.toText
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private val fieldShape = RoundedCornerShape(8.dp)
private val cardShape = RoundedCornerShape(12.dp)

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Brand.Dark,
    contentColor: Color = Color.White,
    border: BorderStroke? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled && !busy,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = contentColor,
            disabledContainerColor = color.copy(alpha = color.alpha * 0.5f),
            disabledContentColor = contentColor.copy(alpha = 0.8f),
        ),
        border = border,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = contentColor, strokeWidth = 2.dp)
        } else {
            Text(text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    error: String? = null,
    errorColor: Color = Brand.Negative,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    maxLength: Int = Int.MAX_VALUE,
) {
    Column(modifier.fillMaxWidth()) {
        if (label != null) FieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = { if (it.length <= maxLength) onValueChange(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder) },
            isError = error != null,
            visualTransformation = if (keyboardType == KeyboardType.Password) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            shape = fieldShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                errorContainerColor = Color.White,
                focusedBorderColor = Brand.Highlight,
                unfocusedBorderColor = Color(0xFFCCCCCC),
            ),
        )
        FieldError(error, errorColor)
    }
}

@Composable
fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String? = null,
) {
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = "0,00 PLN",
        label = label,
        error = error,
        keyboardType = KeyboardType.Decimal,
        maxLength = 16,
    )
}

/** Pole wyglądające jak pole tekstowe, ale otwierające listę albo kalendarz. */
@Composable
private fun PickerField(
    label: String,
    text: String,
    isPlaceholder: Boolean,
    @DrawableRes icon: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    FieldLabel(label)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(fieldShape)
            .background(if (enabled) Color.White else Color(0xFFE2E2D2))
            .border(1.dp, Color(0xFFCCCCCC), fieldShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            color = if (isPlaceholder) Brand.Muted else Color.Black,
        )
        Icon(painterResource(icon), contentDescription = null, tint = Brand.Dark)
    }
}

@Composable
fun <T> SelectField(
    label: String,
    placeholder: String,
    options: List<T>,
    selected: T?,
    optionText: (T) -> String,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
    error: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Box {
            Column {
                PickerField(
                    label = label,
                    text = selected?.let(optionText) ?: placeholder,
                    isPlaceholder = selected == null,
                    icon = R.drawable.ic_arrow_down,
                    enabled = enabled,
                    onClick = { expanded = true },
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionText(option)) },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        },
                    )
                }
            }
        }
        FieldError(error, Brand.Negative)
    }
}

@Composable
fun DateField(label: String, date: LocalDate?, onPick: (LocalDate) -> Unit, error: String? = null) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        PickerField(
            label = label,
            text = date?.toShortText() ?: "dd.mm.rrrr",
            isPlaceholder = date == null,
            icon = R.drawable.ic_calendar,
            enabled = true,
            onClick = {
                val initial = date ?: LocalDate.now()
                DatePickerDialog(
                    context,
                    { _, year, month, day -> onPick(LocalDate.of(year, month + 1, day)) },
                    initial.year,
                    initial.monthValue - 1,
                    initial.dayOfMonth,
                ).show()
            },
        )
        FieldError(error, Brand.Negative)
    }
}

@Composable
fun DateTimeField(label: String, value: LocalDateTime, onPick: (LocalDateTime) -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        PickerField(
            label = label,
            text = value.toText(),
            isPlaceholder = false,
            icon = R.drawable.ic_calendar,
            enabled = true,
            onClick = {
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        val date = LocalDate.of(year, month + 1, day)
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> onPick(LocalDateTime.of(date, LocalTime.of(hour, minute))) },
                            value.hour,
                            value.minute,
                            true,
                        ).show()
                    },
                    value.year,
                    value.monthValue - 1,
                    value.dayOfMonth,
                ).show()
            },
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, modifier = Modifier.padding(bottom = 6.dp), fontWeight = FontWeight.Medium)
}

@Composable
private fun FieldError(error: String?, color: Color) {
    if (error != null) {
        Text(error, modifier = Modifier.padding(top = 4.dp), color = color, fontSize = 14.sp)
    }
}

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder) },
        singleLine = true,
        shape = RoundedCornerShape(50),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.Black,
            unfocusedTextColor = Color.Black,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = Brand.Highlight,
            unfocusedBorderColor = Color.White,
        ),
    )
}

@Composable
fun CreamCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = Brand.Cream, contentColor = Color.Black),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun PageTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 32.sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
fun CardIcon(@DrawableRes image: Int) {
    Image(painterResource(image), contentDescription = null, modifier = Modifier.size(28.dp))
}

/** Pusty stan, ładowanie i błąd na fioletowym tle, wspólne dla wszystkich ekranów z danymi. */
@Composable
fun LoadStatus(viewModel: LoadViewModel<*>, isEmpty: Boolean = false, emptyText: String = "") {
    val error = viewModel.error
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            error != null -> {
                Text(
                    text = error,
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = Brand.WarningOnPurple,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                AppButton("Spróbuj ponownie", onClick = viewModel::load)
            }
            viewModel.data == null ->
                CircularProgressIndicator(modifier = Modifier.padding(32.dp), color = Color.White)
            isEmpty ->
                Text(
                    text = emptyText,
                    modifier = Modifier.padding(24.dp),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
        }
    }
}

@Composable
fun FormDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit = onCancel,
    cancelText: String = "Anuluj",
    confirmColor: Color = Brand.Confirm,
    cancelColor: Color = Brand.Cancel,
    busy: Boolean = false,
    error: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        CreamCard {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
            FieldError(error, Brand.Negative)
            FormButtons(confirmText, onConfirm, onCancel, cancelText, confirmColor, cancelColor, busy)
        }
    }
}

@Composable
fun FormButtons(
    confirmText: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    cancelText: String = "Anuluj",
    confirmColor: Color = Brand.Confirm,
    cancelColor: Color = Brand.Cancel,
    busy: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppButton(cancelText, onCancel, Modifier.weight(1f), color = cancelColor, enabled = !busy)
        AppButton(confirmText, onConfirm, Modifier.weight(1f), color = confirmColor, busy = busy)
    }
}

/** Po udanej operacji pokazuje komunikat i wykonuje [onDone] dokładnie raz. */
@Composable
fun OnDone(action: ActionViewModel, message: String?, onDone: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(action.done) {
        if (action.done) {
            action.reset()
            if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            onDone()
        }
    }
}
