package com.m7mdov.lingocore.ui

import androidx.compose.runtime.Immutable

// Additional typed routes (Route is sealed in this package).
@Immutable
data class ChapterRoute(val chapter: Int) : Route
data object SessionRoute : Route
data object LibraryRoute : Route
data object CoachRoute : Route
data object MoreRoute : Route
