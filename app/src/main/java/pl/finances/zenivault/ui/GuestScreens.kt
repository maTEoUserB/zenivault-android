package pl.finances.zenivault.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.finances.zenivault.R
import pl.finances.zenivault.data.RegisterRequest
import pl.finances.zenivault.data.ZeniVaultApi
import pl.finances.zenivault.emailError
import pl.finances.zenivault.passwordError
import pl.finances.zenivault.usernameError

@Composable
private fun Hero(subtitle: String) {
    Image(
        painter = painterResource(R.drawable.wordmark),
        contentDescription = "ZeniVault",
        modifier = Modifier.fillMaxWidth(0.85f).padding(top = 16.dp),
    )
    Text(subtitle, fontSize = 22.sp, lineHeight = 28.sp, textAlign = TextAlign.Center)
}

@Composable
private fun Illustration() {
    Image(
        painter = painterResource(R.drawable.illustration),
        contentDescription = null,
        modifier = Modifier.fillMaxWidth(0.8f).heightIn(max = 300.dp).padding(16.dp).rotate(6f),
    )
}

@Composable
private fun FormMessage(text: String?) {
    if (text != null) {
        Text(text, color = Brand.WarningOnPurple, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
fun StartScreen(onAbout: () -> Unit, onLogin: () -> Unit, onRegister: (String) -> Unit) {
    var nickname by rememberSaveable { mutableStateOf("") }

    GuestPage(onBack = null, onAbout = onAbout, onLogin = onLogin) {
        Hero("Kontroluj z nami swoje finanse")
        AppTextField(nickname, { nickname = it }, placeholder = "twojnickname", maxLength = 20)
        AppButton("Zacznij teraz", onClick = { onRegister(nickname.trim()) })
        Illustration()
    }
}

@Composable
fun LoginScreen(
    api: ZeniVaultApi,
    sessionExpired: Boolean,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onRegister: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val action = viewModel { ActionViewModel() }
    var username by rememberSaveable { mutableStateOf("") }
    // Hasła celowo nie zapisujemy w stanie ekranu, który system odkłada na dysk.
    var password by remember { mutableStateOf("") }

    OnDone(action, message = null, onDone = onLoggedIn)

    GuestPage(onBack = onBack, onAbout = onAbout, onLogin = null) {
        Hero("Zaloguj się, aby kontrolować swoje finanse")
        AppTextField(username, { username = it }, placeholder = "Twój nickname")
        AppTextField(password, { password = it }, placeholder = "Hasło", keyboardType = KeyboardType.Password)
        AppButton(
            text = "Zaloguj się",
            onClick = { action.run { api.login(username.trim(), password) } },
            enabled = username.isNotBlank() && password.isNotEmpty(),
            busy = action.busy,
        )
        AppButton(
            text = "Nie masz konta? Zarejestruj się",
            onClick = onRegister,
            color = Color.Transparent,
            border = BorderStroke(2.dp, Color.White),
        )
        FormMessage(action.error ?: "Sesja wygasła. Zaloguj się ponownie.".takeIf { sessionExpired })
        Illustration()
    }
}

@Composable
fun RegisterScreen(
    api: ZeniVaultApi,
    initialUsername: String,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onRegistered: () -> Unit,
) {
    val action = viewModel { ActionViewModel() }
    var username by rememberSaveable { mutableStateOf(initialUsername) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repeatedPassword by remember { mutableStateOf("") }
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val usernameError = usernameError(username.trim())
    val emailError = emailError(email.trim())
    val passwordError = passwordError(password)
    val repeatedError = if (password == repeatedPassword) null else "Hasła muszą być identyczne."
    val firstNameError = if (firstName.isBlank()) "Imię jest wymagane." else null
    val lastNameError = if (lastName.isBlank()) "Nazwisko jest wymagane." else null
    val valid = listOf(usernameError, emailError, passwordError, repeatedError, firstNameError, lastNameError)
        .all { it == null }

    OnDone(action, message = "Rejestracja zakończona sukcesem!", onDone = onRegistered)

    @Composable
    fun Field(
        value: String,
        onValueChange: (String) -> Unit,
        placeholder: String,
        error: String?,
        type: KeyboardType = KeyboardType.Text,
    ) = AppTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        error = error.takeIf { submitted },
        errorColor = Brand.WarningOnPurple,
        keyboardType = type,
    )

    GuestPage(onBack = onBack, onAbout = null, onLogin = onLogin) {
        Hero("Dołącz do nas i kontroluj swoje finanse")
        Field(username, { username = it }, "Twój nickname", usernameError)
        Field(email, { email = it }, "Twój email", emailError, KeyboardType.Email)
        Field(password, { password = it }, "Hasło", passwordError, KeyboardType.Password)
        Field(repeatedPassword, { repeatedPassword = it }, "Powtórz hasło", repeatedError, KeyboardType.Password)
        Field(firstName, { firstName = it }, "Imię", firstNameError)
        Field(lastName, { lastName = it }, "Nazwisko", lastNameError)
        AppButton(
            text = "Zarejestruj się",
            onClick = {
                submitted = true
                if (valid) {
                    val request = RegisterRequest(
                        username = username.trim(),
                        email = email.trim(),
                        password = password,
                        firstName = firstName.trim(),
                        lastName = lastName.trim(),
                    )
                    action.run { api.register(request) }
                }
            },
            busy = action.busy,
        )
        FormMessage(action.error)
    }
}

private val features = listOf(
    Triple("💰", "Możliwość monitorowania swojego salda", "miej podgląd swojego salda, również w przeliczeniu na euro."),
    Triple("📊", "Analiza Twoich finansów", "korzystaj ze strony \"Analiza\", aby zrozumieć na co wydajesz najwięcej i przeglądać takie parametry jak średnia wydatków czy przychodów."),
    Triple("🗂️", "Kategorie finansowe", "przypisuj transakcje i zobowiązania do kategorii dla lepszej organizacji budżetu."),
    Triple("🏦", "Oszczędności", "monitoruj swoje saldo oszczędnościowe, również w przeliczeniu na euro."),
    Triple("🎯", "Cele oszczędnościowe", "dodawaj swoje cele oszczędnościowe i monitoruj procent zaoszczędzenia konkretnego celu."),
    Triple("📅", "Kalendarz zobowiązań", "przeglądaj zapłacone i niezapłacone zobowiązania z podziałem na daty."),
    Triple("🧾", "Historia transakcji", "przeglądaj wszystkie swoje przychody i wydatki w jednym miejscu."),
    Triple("🔒", "Bezpieczne logowanie", "chroń swoje dane dzięki bezpiecznemu systemowi uwierzytelniania Keycloak."),
)

@Composable
fun AboutScreen(onBack: () -> Unit, onLogin: () -> Unit) {
    GuestPage(onBack = onBack, onAbout = null, onLogin = onLogin) {
        PageTitle("O aplikacji ZeniVault")
        CreamCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "ZeniVault to aplikacja finansowa, która pomaga Ci zarządzać swoim saldem, " +
                        "oszczędnościami, zobowiązaniami oraz kontrolować wydatki i przychody."
                )
                Text("Oferujemy:")
                features.forEach { (icon, name, description) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(icon, fontSize = 20.sp)
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
                                append(" – $description")
                            }
                        )
                    }
                }
                Text("ZeniVault to Twój osobisty asystent finansowy, który wspiera Cię w codziennym zarządzaniu pieniędzmi.")
            }
        }
        AppButton("Wróć na stronę startową", onClick = onBack)
    }
}
