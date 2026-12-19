package cz.skolnicek.app.pdf

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import cz.skolnicek.app.data.model.AppState
import java.io.File
import java.time.LocalDate

object SchedulePdfExporter {

    const val MIME_TYPE = "application/pdf"
    private const val CACHE_DIR = "exports"

    fun fileName(weekStart: LocalDate): String = "skolnicek-rozvrh-$weekStart.pdf"

    fun render(state: AppState, weekStart: LocalDate): ByteArray =
        SchedulePdfRenderer.render(SchedulePdfModel.build(state, weekStart))

    fun writeToCache(context: Context, state: AppState, weekStart: LocalDate): File {
        val directory = File(context.cacheDir, CACHE_DIR).apply { mkdirs() }
        directory.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".pdf") }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(4)
            ?.forEach { it.delete() }
        return File(directory, fileName(weekStart)).apply {
            writeBytes(render(state, weekStart))
        }
    }

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
