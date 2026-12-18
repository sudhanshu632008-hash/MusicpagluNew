package com.sudhanshu.musicpaglu.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Writes [root] to [target] as gzip-compressed JSON, by way of a temporary
 * file, so a write that fails leaves the last good file as it was.
 */
fun writeGzipJson(target: File, root: JsonObject) {
    runCatching {
        val temp = File(target.parentFile, target.name + ".tmp")
        GZIPOutputStream(temp.outputStream()).use { it.write(root.toString().toByteArray(Charsets.UTF_8)) }
        if (!temp.renameTo(target)) {
            target.delete()
            if (!temp.renameTo(target)) temp.delete()
        }
    }
}

/**
 * [decode] of the file [writeGzipJson] made, whose "v" is [version] and "kind"
 * is [kind]. Null when there is none; a file that is old, damaged or of another
 * kind gives null too, and is deleted rather than tried at every launch.
 */
fun <T : Any> readGzipJson(file: File, version: Int, kind: String, decode: (JsonObject) -> T): T? {
    if (!file.exists()) return null
    val value = runCatching {
        // Read whole first: a file still open (a header that is not gzip) cannot be deleted everywhere.
        val text = GZIPInputStream(file.readBytes().inputStream()).use { it.readBytes() }.toString(Charsets.UTF_8)
        val root = Json.parseToJsonElement(text).jsonObject
        require(root["v"]?.jsonPrimitive?.intOrNull == version)
        require(root["kind"]?.jsonPrimitive?.contentOrNull == kind)
        decode(root)
    }.getOrNull()
    if (value == null) runCatching { file.delete() }
    return value
}
