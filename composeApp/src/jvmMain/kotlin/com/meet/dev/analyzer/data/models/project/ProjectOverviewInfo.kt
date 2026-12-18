package com.meet.dev.analyzer.data.models.project

data class ProjectOverviewInfo(
    val projectPath: String,
    val projectName: String,
    val sizeReadable: String,
    val totalSizeBytes: Long,
    val gradleVersion: String?,
    val kotlinVersion: String?,
    val androidGradlePluginVersion: String?,
    val buildToolsSdk: String?,
    val compileSdkVersion: String?,
    val targetSdkVersion: String?,
    val minSdkVersion: String?,
    val isMultiModule: Boolean,
    val ndkVersion: String?,
    val cmakeVersion: String?,
    val platformList: List<Platform>,
    val jdkVersion: String?,
    val buildDsl: String?,
)
enum class Platform(val text : String) {
    Android("Android"),
    JVM("JVM"),
    JS("JS"),
    Wasm("Wasm"),
    iOS("iOS"),
    Server("Server")
}