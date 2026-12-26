package com.example.nav3recipes.modularmultiplestacks.feature.featureB.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Top level route: tab B. */
@Serializable
data object CustomTabB : NavKey

/** Not a top level route. Any feature can push this onto its current tab. */
@Serializable
data class CustomFeatureBDetail(val id: Int) : NavKey
