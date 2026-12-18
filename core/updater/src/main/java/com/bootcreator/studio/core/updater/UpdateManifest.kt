package com.bootcreator.studio.core.updater

import kotlinx.serialization.Serializable

@Serializable
data class UpdateManifest(
    val schemaVersion: Int = 2,
    val apk: ApkReleaseInfo,
    val module: ModuleReleaseInfo,
)

@Serializable
data class ApkReleaseInfo(
    val versionName: String,
    val versionCode: Int,
    val minModuleVersionCode: Int,
    val apkUrl: String,
    val sha256: String,
    val changelog: String = "",
)

@Serializable
data class ModuleReleaseInfo(
    val versionName: String,
    val versionCode: Int,
    val zipUrl: String,
    val sha256: String,
    val changelog: String = "",
)
