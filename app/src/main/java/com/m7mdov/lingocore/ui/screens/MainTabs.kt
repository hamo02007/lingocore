package com.m7mdov.lingocore.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.R
import com.m7mdov.lingocore.course.CourseViewModel
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.course.ChaptersTab
import com.m7mdov.lingocore.ui.course.DictionaryTab
import com.m7mdov.lingocore.ui.course.HubTab
import com.m7mdov.lingocore.ui.glass.AuroraBackground
import com.m7mdov.lingocore.ui.glass.LocalGlass
import com.m7mdov.lingocore.ui.glass.glass
import com.m7mdov.lingocore.ui.glass.pressScale
import com.m7mdov.lingocore.ui.theme.Lc
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

private data class TabDef(val label: String, val icon: ImageVector)

private val TABS = listOf(
    TabDef("الفصول", Icons.Filled.Star),
    TabDef("القاموس", Icons.Filled.Search),
    TabDef("التدريب", Icons.Filled.Home),
    TabDef("الاستوديو", Icons.Filled.Face),
    TabDef("المزيد", Icons.Filled.Menu),
)
private const val PAGE_TRAINING = 2

@Composable
fun MainTabs(vm: AppViewModel, cvm: CourseViewModel, blur: Boolean) {
    val pager = rememberPagerState { TABS.size }
    val scope = rememberCoroutineScope()
    var compact by remember { mutableStateOf(false) }
    val env = LocalGlass.current
    val conn = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -6f) compact = true else if (available.y > 6f) compact = false
                return Offset.Zero
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        AuroraBackground(Modifier.fillMaxSize().then(if (blur) Modifier.hazeSource(env.haze) else Modifier)) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize().nestedScroll(conn),
                beyondViewportPageCount = 0,
                key = { it },
            ) { page ->
                when (page) {
                    0 -> ChaptersTab(vm, cvm)
                    1 -> DictionaryTab(vm, cvm)
                    2 -> DashboardTab(vm)
                    3 -> ShadowTab(vm)
                    else -> HubTab(vm)
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 10.dp)) {
            ResumeAccessory(vm, compact)
            FloatingTabBar(
                current = { pager.currentPage + pager.currentPageOffsetFraction },
                selected = pager.currentPage,
                compact = compact,
                onSelect = { i -> scope.launch { if (env.reduceMotion) pager.scrollToPage(i) else pager.animateScrollToPage(i) } },
            )
        }
        if (pager.currentPage == PAGE_TRAINING) QuickFab(vm, Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun FloatingTabBar(current: () -> Float, selected: Int, compact: Boolean, onSelect: (Int) -> Unit) {
    val c = Lc.colors
    val h by animateDpAsState(if (compact) 52.dp else 64.dp, label = "tabH")
    val hPad by animateDpAsState(if (compact) 48.dp else 12.dp, label = "tabPad")
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .padding(horizontal = hPad)
            .fillMaxWidth()
            .height(h)
            .glass(shape)
            .drawBehind {
                // selection capsule follows the pager in the draw phase only
                val tabW = size.width / TABS.size
                val pos = current()
                val left = size.width - (pos + 1) * tabW // RTL
                drawRoundRect(
                    c.accent.copy(alpha = if (c.dark) 0.28f else 0.16f),
                    topLeft = Offset(left + 4.dp.toPx(), 5.dp.toPx()),
                    size = Size(tabW - 8.dp.toPx(), size.height - 10.dp.toPx()),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TABS.forEachIndexed { i, t ->
            val interaction = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pressScale(interaction)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Tab) { onSelect(i) }
                    .semantics { contentDescription = t.label },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val col = if (selected == i) c.accent else c.ink2
                Icon(t.icon, contentDescription = null, tint = col, modifier = Modifier.size(if (compact) 22.dp else 24.dp))
                if (!compact) Text(t.label, style = Lc.type.caption, color = col, maxLines = 1)
            }
        }
    }
}

/** "Now playing"-style bottom accessory: the exact resume point. */
@Composable
private fun ResumeAccessory(vm: AppViewModel, compact: Boolean) {
    val st by vm.state.collectAsStateWithLifecycle()
    val sp = st.sprint ?: return
    if (sp.lang != st.activeLang || sp.onBreak) return
    val c = Lc.colors
    val interaction = remember { MutableInteractionSource() }
    AnimatedVisibility(!compact, enter = fadeIn(), exit = fadeOut()) {
        Row(
            Modifier
                .padding(horizontal = 24.dp, vertical = 6.dp)
                .fillMaxWidth()
                .height(48.dp)
                .pressScale(interaction)
                .glass(RoundedCornerShape(50))
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) { vm.startOrResumeSprint() }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.PlayArrow, null, tint = c.accent)
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.resume_mini_fmt, sp.index + 1, sp.steps.size, mmss(sp.elapsedMs)),
                style = Lc.type.subhead, color = c.ink, maxLines = 1,
            )
        }
    }
}

/** Expandable floating action cluster (opens / closes, morphs + into ×). */
@Composable
private fun QuickFab(vm: AppViewModel, modifier: Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    val c = Lc.colors
    Column(
        modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(start = 20.dp, bottom = 150.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(open, enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut() + scaleOut(targetScale = 0.8f)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FabAction(stringResource(R.string.fab_sprint)) { open = false; vm.startOrResumeSprint() }
                FabAction(stringResource(R.string.fab_placement)) { open = false; vm.openPlacement() }
            }
        }
        val interaction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(56.dp)
                .pressScale(interaction)
                .glass(CircleShape, tint = c.accent)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) { open = !open }
                .semantics { contentDescription = "إجراءات سريعة" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (open) Icons.Filled.Close else Icons.Filled.Add, null, tint = c.onAccent)
        }
    }
}

@Composable
private fun FabAction(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .height(48.dp)
            .pressScale(interaction)
            .glass(RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = Lc.type.callout, color = Lc.colors.ink) }
}
