package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object ProjectGalleryRoute

@Serializable
data class EditorRoute(val projectId: String)

@Serializable
data object SettingsRoute
