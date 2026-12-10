package app.sonavo.updater

sealed interface UpdateCheckStatus {
    data object Idle : UpdateCheckStatus
    data object Checking : UpdateCheckStatus
    data class UpToDate(val currentVersion: String) : UpdateCheckStatus
    data class Available(
        val versionName: String,
        val notes: String,
        val sizeBytes: Long,
        val downloadUrl: String,
    ) : UpdateCheckStatus
    data class Downloading(val versionName: String) : UpdateCheckStatus
    data class Error(val message: String) : UpdateCheckStatus
}
