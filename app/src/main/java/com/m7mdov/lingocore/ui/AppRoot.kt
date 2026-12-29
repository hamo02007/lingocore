package com.m7mdov.lingocore.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.m7mdov.lingocore.course.CourseViewModel
import com.m7mdov.lingocore.perf.GlassTier
import com.m7mdov.lingocore.ui.course.ChapterScreen
import com.m7mdov.lingocore.ui.course.RouteTab
import com.m7mdov.lingocore.ui.course.SessionScreen
import com.m7mdov.lingocore.ui.glass.AuroraBackground
import com.m7mdov.lingocore.ui.glass.GlassEnv
import com.m7mdov.lingocore.ui.glass.LocalGlass
import com.m7mdov.lingocore.ui.screens.AnalyticsScreen
import com.m7mdov.lingocore.ui.screens.CoachTab
import com.m7mdov.lingocore.ui.screens.LibraryTab
import com.m7mdov.lingocore.ui.screens.MainTabs
import com.m7mdov.lingocore.ui.screens.MoreTab
import com.m7mdov.lingocore.ui.screens.OnboardingScreen
import com.m7mdov.lingocore.ui.screens.PlacementResultScreen
import com.m7mdov.lingocore.ui.screens.PlacementScreen
import com.m7mdov.lingocore.ui.screens.ReaderScreen
import com.m7mdov.lingocore.ui.screens.RoleplayScreen
import com.m7mdov.lingocore.ui.screens.SettingsScreen
import com.m7mdov.lingocore.ui.screens.StudyScreen
import com.m7mdov.lingocore.ui.theme.LingoTheme
import dev.chrisbanes.haze.HazeState

@Composable
fun AppRoot(vm: AppViewModel) {
    val cvm: CourseViewModel = viewModel()
    val prefs by vm.settings.collectAsStateWithLifecycle()
    val stack by vm.stack.collectAsStateWithLifecycle()
    val tier by vm.tier.collectAsStateWithLifecycle()
    val dark = when (prefs.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val reduceMotion = prefs.reduceMotion || vm.systemReduceMotion
    val haze = remember { HazeState() }
    val env = remember(tier, reduceMotion) { GlassEnv(tier, haze, reduceMotion) }

    LingoTheme(dark = dark, highContrast = vm.systemHighContrast) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalGlass provides env) {
            BackHandler(enabled = stack.size > 1) {
                if (stack.last() == SessionRoute) cvm.closeSession()
                vm.pop()
            }
            AuroraBackground(Modifier.fillMaxSize()) {
                val top = stack.last()
                AnimatedContent(
                    targetState = top,
                    transitionSpec = {
                        if (reduceMotion) fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                        else (slideInHorizontally(tween(320)) { -it / 5 } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(320)) { it / 5 } + fadeOut(tween(200)))
                    },
                    label = "nav",
                    contentKey = { it::class },
                ) { route ->
                    Box(Modifier.fillMaxSize()) {
                        when (route) {
                            Route.Onboarding -> OnboardingScreen(vm)
                            Route.Placement -> PlacementScreen(vm)
                            Route.PlacementResult -> PlacementResultScreen(vm)
                            Route.Main -> MainTabs(vm, cvm, blur = tier != GlassTier.LITE)
                            Route.Study -> StudyScreen(vm)
                            is Route.Reader -> ReaderScreen(vm, route.textId)
                            is Route.Roleplay -> RoleplayScreen(vm, route.id)
                            Route.Analytics -> AnalyticsScreen(vm)
                            Route.Settings -> SettingsScreen(vm)
                            is ChapterRoute -> ChapterScreen(vm, cvm, route.chapter)
                            SessionRoute -> SessionScreen(vm, cvm)
                            LibraryRoute -> RouteTab(vm) { LibraryTab(vm) }
                            CoachRoute -> RouteTab(vm) { CoachTab(vm) }
                            MoreRoute -> RouteTab(vm) { MoreTab(vm) }
                        }
                    }
                }
            }
        }
    }
}
