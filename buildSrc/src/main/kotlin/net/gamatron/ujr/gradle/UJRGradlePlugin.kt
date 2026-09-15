package net.gamatron.ujr.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import net.gamatron.ujr.gradle.extensions.UJRExtension

class UJRGradlePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.extensions.create("ujr", UJRExtension::class.java)
    }
}