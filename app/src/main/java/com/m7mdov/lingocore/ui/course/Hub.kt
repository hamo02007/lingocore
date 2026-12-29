package com.m7mdov.lingocore.ui.course

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.CoachRoute
import com.m7mdov.lingocore.ui.LibraryRoute
import com.m7mdov.lingocore.ui.MoreRoute
import com.m7mdov.lingocore.ui.Route
import com.m7mdov.lingocore.ui.glass.AuroraBackground
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.glass
import com.m7mdov.lingocore.ui.screens.IconCircle
import com.m7mdov.lingocore.ui.screens.TabPage
import com.m7mdov.lingocore.ui.theme.Lc

/** "More" tab: entry points to the library, coach, analytics, settings and references. */
@Composable
fun HubTab(vm: AppViewModel) {
    val c = Lc.colors
    TabPage("المزيد") {
        HubCard("المكتبة", "نصوص i+1، جمل 1T، وتعدين الجمل") { vm.push(LibraryRoute) }
        HubCard("المدرب", "محادثات، تدريب متداخل، وسرد 60 ثانية") { vm.push(CoachRoute) }
        HubCard("التحليلات", "التغطية، الاحتفاظ، التنوع، وتوقع المراجعات") { vm.push(Route.Analytics) }
        HubCard("الإعدادات", "الصوت، الزجاج، الثيم، FSRS، اللكنة، والنسخ الاحتياطي") { vm.push(Route.Settings) }
        HubCard("القواعد والمصادر", "قواعد der/die/das والمصادر الرسمية") { vm.push(MoreRoute) }
        Text("مصادر الكلمات: قوائم التردد من wordfreq، وأجناس الأسماء الألمانية من Wiktionary، والترجمة من Google ML Kit على الجهاز.", style = Lc.type.footnote, color = c.inkMuted)
    }
}

@Composable
private fun HubCard(title: String, sub: String, onClick: () -> Unit) {
    val c = Lc.colors
    SolidCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Text(title, style = Lc.type.headline, color = c.ink)
        Text(sub, style = Lc.type.subhead, color = c.ink2)
    }
}

/** Shows an existing tab page as a pushed screen with a floating back button. */
@Composable
fun RouteTab(vm: AppViewModel, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        AuroraBackground(Modifier.fillMaxSize()) { content() }
        Column(Modifier.align(Alignment.TopEnd).padding(end = 12.dp)) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Box(Modifier.padding(top = 10.dp).glass(CircleShape)) {
                IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "رجوع", { vm.pop() })
            }
        }
    }
}
