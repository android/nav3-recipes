package com.example.nav3recipes.modularmultiplestacks.feature.featureA.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Top level route: tab A. */
@Serializable
data object CustomTabA : NavKey

@Serializable
data class CustomFeatureADetail(val id: Int) : NavKey
