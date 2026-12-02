package build.config

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

import groovy.transform.CompileStatic

import org.gradle.api.Plugin
import org.gradle.api.Project

@CompileStatic
class Reproducible implements Plugin<Project> {

    @Override
    void apply(Project project) {
        project.extensions.extraProperties.set(
                'formattedBuildDate',
                DateTimeFormatter.ISO_INSTANT.format(buildTime)
        )
        project.extensions.extraProperties.set(
                'buildDate',
                buildTime.atZone(ZoneOffset.UTC)
        )
    }

    private static Instant getBuildTime() {
        final epoch = System.getenv('SOURCE_DATE_EPOCH')?.trim()
        epoch?.isLong()
                ? Instant.ofEpochSecond(epoch as long)
                : Instant.now()
    }
}
