package pl.finances.zenivault.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.finances.zenivault.R

/** Akcje dostępne z nagłówka na każdym ekranie po zalogowaniu. */
class UserActions(
    val currentRoute: String?,
    val goHome: () -> Unit,
    val open: (String) -> Unit,
    val logout: () -> Unit,
)

@Composable
private fun Header(onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brand.Dark)
            .statusBarsPadding()
            .heightIn(min = 60.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Wróć", tint = Color.White)
            }
        }
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "ZeniVault",
            modifier = Modifier.padding(start = 8.dp).height(32.dp),
        )
        Spacer(Modifier.weight(1f))
        actions()
    }
}

@Composable
private fun HeaderLink(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(text, color = Color.White, fontSize = 15.sp)
    }
}

@Composable
fun GuestPage(
    onBack: (() -> Unit)?,
    onAbout: (() -> Unit)?,
    onLogin: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            Header(onBack) {
                if (onAbout != null) HeaderLink("O nas", onAbout)
                if (onLogin != null) HeaderLink("Zaloguj się", onLogin)
            }
        },
        containerColor = Brand.Purple,
        contentColor = Color.White,
    ) { padding ->
        ScrollingColumn(padding, content)
    }
}

/** Ekran po zalogowaniu, którego zawartość przewija się jako całość. */
@Composable
fun UserPage(actions: UserActions, content: @Composable ColumnScope.() -> Unit) {
    UserScaffold(actions) { padding -> ScrollingColumn(padding, content) }
}

/** Ekran po zalogowaniu z długą listą. */
@Composable
fun UserListPage(actions: UserActions, content: LazyListScope.() -> Unit) {
    UserScaffold(actions) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun UserScaffold(actions: UserActions, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        topBar = {
            Header(onBack = actions.goHome.takeIf { actions.currentRoute != Routes.HOME }) {
                HeaderLink("Wyloguj", actions.logout)
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Brand.Dark) {
                AddItem("Dodaj cel", R.drawable.ic_goal, Routes.ADD_GOAL, actions)
                AddItem("Dodaj termin", R.drawable.ic_calendar, Routes.ADD_OBLIGATION, actions)
                AddItem("Dodaj transakcję", R.drawable.ic_transaction, Routes.ADD_TRANSACTION, actions)
            }
        },
        containerColor = Brand.Purple,
        contentColor = Color.White,
        content = content,
    )
}

@Composable
private fun RowScope.AddItem(label: String, @DrawableRes icon: Int, route: String, actions: UserActions) {
    NavigationBarItem(
        selected = actions.currentRoute == route,
        onClick = { actions.open(route) },
        icon = { Icon(painterResource(icon), contentDescription = null) },
        label = { Text(label, textAlign = TextAlign.Center) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Brand.Dark,
            selectedTextColor = Brand.Highlight,
            indicatorColor = Brand.Highlight,
            unselectedIconColor = Color.White,
            unselectedTextColor = Color.White,
        ),
    )
}

@Composable
private fun ScrollingColumn(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        content()
        Footer()
    }
}

@Composable
fun Footer() {
    Text(
        text = "© Wojskowa Akademia Techniczna 2025\nZeniVault",
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        color = Color.White,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
    )
}
