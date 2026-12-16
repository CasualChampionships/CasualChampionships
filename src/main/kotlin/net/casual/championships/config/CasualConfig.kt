package net.casual.championships.config

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import me.senseiwells.config.JsonConfigFile
import net.casual.championships.common.util.CasualUtils

@Serializable
data class CasualConfig(
    val dev: Boolean = false,
    @SerialName("database_login")
    val database: DatabaseLogin = DatabaseLogin()
) {
    companion object {
        private val file = JsonConfigFile.create(
            CasualUtils.resolve("config.json"),
            ::CasualConfig,
            CasualUtils.logger
        )

        fun read(): CasualConfig {
            return this.file.read()
        }

        fun readOrNull(): CasualConfig? {
            return this.file.readOrNull()
        }
    }
}
