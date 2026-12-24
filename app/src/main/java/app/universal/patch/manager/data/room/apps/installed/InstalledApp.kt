package app.universal.patch.manager.data.room.apps.installed

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import app.universal.patch.manager.data.room.profile.PatchProfilePayload
import app.universal.patch.manager.R

enum class InstallType(val stringResource: Int) {
    DEFAULT(R.string.install_type_system_installer),
    CUSTOM(R.string.install_type_custom_installer),
    SAVED(R.string.saved_install),
    SHIZUKU(R.string.install_type_shizuku_label),
    SHIZUKU_PLAY_STORE(R.string.install_type_shizuku_play_store)
}

@Entity(tableName = "installed_app")
data class InstalledApp(
    @PrimaryKey
    @ColumnInfo(name = "current_package_name") val currentPackageName: String,
    @ColumnInfo(name = "original_package_name") val originalPackageName: String,
    @ColumnInfo(name = "version") val version: String,
    @ColumnInfo(name = "install_type") val installType: InstallType,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "selection_payload") val selectionPayload: PatchProfilePayload? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "custom_installer_package_name")
    val customInstallerPackageName: String? = null,
    @ColumnInfo(name = "repatch_source_path") val repatchSourcePath: String? = null,
    // Root mount was removed; saved variant keys still include this, so records keep it (false).
    @ColumnInfo(name = "use_mount") val useMount: Boolean? = null,
    @ColumnInfo(name = "version_code") val versionCode: Long? = null
)
