package com.dar.daret_rev.utils

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportService {
    fun export(type: String, path: String, name: String): Boolean {
        return when (type) {
            "ALL" -> exportAll(path, name)
            else -> false
        }
    }

    private fun exportAll(path: String, name: String): Boolean {
        return try {
            val rootPath = File("").absolutePath
            val dbFile = "mchs.db"
            if (!File(dbFile).exists()) return false

            val exportsPath = "$rootPath/exports"
            val fileName = if (name.endsWith(".mchs")) name else "$name.mchs"
            val fullPath = "$path/$fileName"

            val sourceFilePath = "$rootPath/$dbFile"
            val exportFilePath = "$exportsPath/$dbFile"
            val sourceFile = File(sourceFilePath)
            val exportFile = File(exportFilePath)

            if (sourceFile.exists()) {
                sourceFile.copyTo(exportFile, true)
            }

            zipFile(exportsPath, fullPath)

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun zipFile(sourceFilePath: String, zipFilePath: String) {
        val sourceFile = File(zipFilePath)

        // создвем поток архивирования
        ZipOutputStream(FileOutputStream(sourceFile)).use { zos ->
            FileInputStream(sourceFile).use { fis ->

                // создаем запись для файла
                val zipEntry = ZipEntry(sourceFile.name)
                zos.putNextEntry(zipEntry)

                // создаем буффер для копирования
                val buffer = ByteArray(1024)
                var len: Int
                while (fis.read(buffer).also { len = it } > 0) {
                    zos.write(buffer, 0, len)
                }

                zos.closeEntry()
            }
        }
    }
}