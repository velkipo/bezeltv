package dev.velkipo.bezeltv.data.helper

enum class HelperUpdateLevel {
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    INCOMPATIBLE
}

data class HelperVersionEvaluation(
    val installedVersionCode: Long,
    val installedVersionName: String,
    val knownVersionCode: Long,
    val knownVersionName: String,
    val minCompatibleVersionCode: Long,
    val level: HelperUpdateLevel
)

/**
 * Pure deterministic evaluator comparing the locally verified BezelTV Helper package version
 * against the known published and minimum compatible versions embedded at build time.
 */
object HelperVersionPolicy {

    fun evaluate(
        installedVersionCode: Long,
        installedVersionName: String?,
        knownVersionCode: Long,
        knownVersionName: String,
        minCompatibleVersionCode: Long
    ): HelperVersionEvaluation {
        val normalizedInstalledName = installedVersionName?.trim().orEmpty()
            .ifEmpty { installedVersionCode.toString() }
        val normalizedKnownName = knownVersionName.trim()
            .ifEmpty { knownVersionCode.toString() }

        val level = when {
            installedVersionCode < minCompatibleVersionCode -> HelperUpdateLevel.INCOMPATIBLE
            installedVersionCode < knownVersionCode -> HelperUpdateLevel.UPDATE_AVAILABLE
            else -> HelperUpdateLevel.UP_TO_DATE
        }

        return HelperVersionEvaluation(
            installedVersionCode = installedVersionCode,
            installedVersionName = normalizedInstalledName,
            knownVersionCode = knownVersionCode,
            knownVersionName = normalizedKnownName,
            minCompatibleVersionCode = minCompatibleVersionCode,
            level = level
        )
    }
}
