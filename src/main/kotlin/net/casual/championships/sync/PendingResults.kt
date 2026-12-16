package net.casual.championships.sync

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.casual.arcade.utils.JsonUtils
import net.casual.championships.common.minigame.results.MinigameResults
import net.casual.championships.common.util.CasualUtils
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.*

class PendingResults(private val root: Path) {
    fun add(database: String, event: String, results: MinigameResults) {
        val directory = this.root.resolve(database).createDirectories()
        val path = directory.resolve("${results.uuid}.json")
        val temporary = directory.resolve("${results.uuid}.json.tmp")
        JsonUtils.encodeWith(Entry(event, results), Entry.CODEC, temporary)
        temporary.moveTo(path, StandardCopyOption.REPLACE_EXISTING)
    }

    fun paths(database: String): List<Path> {
        val directory = this.root.resolve(database)
        if (!directory.isDirectory()) {
            return listOf()
        }
        return directory.listDirectoryEntries("*.json").sorted()
    }

    fun read(path: Path): Entry? {
        try {
            return JsonUtils.decodeWith(Entry.CODEC, path).getOrThrow()
        } catch (exception: Exception) {
            val invalid = path.resolveSibling("${path.name}.invalid")
            CasualUtils.logger.error("Failed to read pending results, moving to $invalid", exception)
            path.moveTo(invalid, StandardCopyOption.REPLACE_EXISTING)
            return null
        }
    }

    data class Entry(val event: String, val results: MinigameResults) {
        companion object {
            val CODEC: Codec<Entry> = RecordCodecBuilder.create { instance ->
                instance.group(
                    Codec.STRING.fieldOf("event").forGetter(Entry::event),
                    MinigameResults.CODEC.fieldOf("results").forGetter(Entry::results)
                ).apply(instance, ::Entry)
            }
        }
    }
}
