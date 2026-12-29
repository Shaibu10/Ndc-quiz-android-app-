package com.example.ui.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.AuditLogEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.LeaderboardEntity
import com.example.data.local.QuizEntity
import com.example.data.local.UserEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SavedPdfResult(
    val savedToPublicDownloads: Boolean,
    val shareUri: Uri?,
    val displayLocation: String
)

private fun persistAndPrepareShare(
    context: Context,
    pdfDocument: PdfDocument,
    fileName: String
): SavedPdfResult {
    // 1. Write a clean temporary copy into cacheDir/pdfs/ for FileProvider sharing
    val shareDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
    val shareFile = File(shareDir, fileName)
    FileOutputStream(shareFile).use { out ->
        pdfDocument.writeTo(out)
    }
    pdfDocument.close()

    // 2. Save a user-visible copy into the real public Downloads folder
    var publicSaved = false
    var locationLabel = shareFile.absolutePath

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/NDCGhanaQuiz")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (itemUri != null) {
            try {
                resolver.openOutputStream(itemUri)?.use { dest ->
                    shareFile.inputStream().use { src -> src.copyTo(dest) }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(itemUri, doneValues, null, null)
                publicSaved = true
                locationLabel = "Downloads/NDCGhanaQuiz/$fileName"
            } catch (e: Exception) {
                resolver.delete(itemUri, null, null)
                e.printStackTrace()
            }
        }
    } else {
        try {
            @Suppress("DEPRECATION")
            val publicDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val appFolder = File(publicDownloads, "NDCGhanaQuiz").apply { mkdirs() }
            val destFile = File(appFolder, fileName)
            shareFile.copyTo(destFile, overwrite = true)
            publicSaved = true
            locationLabel = destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    val shareUri = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
    }.getOrNull()

    return SavedPdfResult(
        savedToPublicDownloads = publicSaved,
        shareUri = shareUri,
        displayLocation = locationLabel
    )
}

private fun notifyAndSharePdf(
    context: Context,
    result: SavedPdfResult,
    chooserTitle: String
) {
    val toastMessage = if (result.savedToPublicDownloads) {
        "Saved to ${result.displayLocation}"
    } else {
        "Export ready to share (could not write to public Downloads)"
    }
    Toast.makeText(context, toastMessage, Toast.LENGTH_LONG).show()

    val uri = result.shareUri ?: return
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun exportUsersToPdf(context: Context, usersToExport: List<UserEntity>) {
    try {
        val pdfDocument = PdfDocument()
        val usersPerPage = 15
        val totalPages = if (usersToExport.isEmpty()) 1 else ((usersToExport.size - 1) / usersPerPage) + 1

        val paintText = Paint().apply {
            color = AndroidColor.BLACK
            textSize = 10f
            isAntiAlias = true
        }
        val paintTitle = Paint().apply {
            color = AndroidColor.rgb(0, 122, 51)
            textSize = 15f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val paintHeader = Paint().apply {
            color = AndroidColor.DKGRAY
            textSize = 9.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val paintSub = Paint().apply {
            color = AndroidColor.rgb(204, 153, 0)
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val paintLine = Paint().apply {
            color = AndroidColor.LTGRAY
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }

        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

        for (p in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, p + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var yOffset = 40f
            if (p == 0) {
                canvas.drawText("NDC QUIZ APP - USER CADRE REPORT", 40f, yOffset, paintTitle)
                yOffset += 18f
                canvas.drawText("Generated: $generatedAt", 40f, yOffset, paintText)
                yOffset += 12f
                canvas.drawText("Total Count: ${usersToExport.size} users listed", 40f, yOffset, paintText)
                yOffset += 24f
            } else {
                canvas.drawText("USER CADRE REPORT (Page ${p + 1} of $totalPages)", 40f, yOffset, paintSub)
                yOffset += 20f
            }

            canvas.drawText("NAME / CONTACT DETAILS", 40f, yOffset, paintHeader)
            canvas.drawText("ROLE", 240f, yOffset, paintHeader)
            canvas.drawText("STATUS", 310f, yOffset, paintHeader)
            canvas.drawText("REGION & CONSTITUENCY", 380f, yOffset, paintHeader)

            yOffset += 6f
            canvas.drawLine(40f, yOffset, 555f, yOffset, paintLine)
            yOffset += 16f

            val startIdx = p * usersPerPage
            val endIdx = minOf(startIdx + usersPerPage, usersToExport.size)

            if (usersToExport.isEmpty()) {
                canvas.drawText("No users available to display.", 40f, yOffset, paintText)
            } else {
                for (i in startIdx until endIdx) {
                    val u = usersToExport[i]
                    paintText.isFakeBoldText = true
                    paintText.textSize = 10f
                    canvas.drawText(u.fullName.take(30), 40f, yOffset, paintText)

                    paintText.isFakeBoldText = false
                    paintText.textSize = 8f
                    canvas.drawText("${u.phoneNumber} • ${u.email}".take(42), 40f, yOffset + 11f, paintText)

                    paintText.textSize = 9f
                    canvas.drawText(u.role, 240f, yOffset + 4f, paintText)
                    canvas.drawText(u.status, 310f, yOffset + 4f, paintText)
                    canvas.drawText("${u.region} / ${u.constituency}".take(32), 380f, yOffset + 4f, paintText)

                    yOffset += 24f
                    canvas.drawLine(40f, yOffset, 555f, yOffset, paintLine)
                    yOffset += 16f
                }
            }

            paintText.isFakeBoldText = false
            paintText.textSize = 8f
            canvas.drawText("Page ${p + 1} of $totalPages", 40f, 810f, paintText)
            pdfDocument.finishPage(page)
        }

        val fileName = "NDC_User_Cadre_Export_${System.currentTimeMillis()}.pdf"
        val result = persistAndPrepareShare(context, pdfDocument, fileName)
        notifyAndSharePdf(context, result, "Share User Cadre PDF Report")
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun exportLeaderboardToPdf(
    context: Context,
    leaderboardToExport: List<LeaderboardEntity>,
    users: List<UserEntity>,
    quizzes: List<QuizEntity>,
    categories: List<CategoryEntity>,
    filterQuizId: String?,
    filterCategoryId: String?,
    filterRegion: String,
    filterPeriod: String
) {
    try {
        val pdfDocument = PdfDocument()
        val sortedEntries = leaderboardToExport.sortedWith(
            compareByDescending<LeaderboardEntity> { it.score }
                .thenBy { it.completionTimeSeconds }
        )
        val phoneByUserId = users.associate { it.id to it.phoneNumber }

        val itemsPerPage = 15
        val totalPages = if (sortedEntries.isEmpty()) 1 else ((sortedEntries.size - 1) / itemsPerPage) + 1

        val paintText = Paint().apply {
            color = AndroidColor.BLACK
            textSize = 9f
            isAntiAlias = true
        }
        val paintTitle = Paint().apply {
            color = AndroidColor.rgb(0, 122, 51)
            textSize = 15f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val paintHeader = Paint().apply {
            color = AndroidColor.DKGRAY
            textSize = 8.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val paintSub = Paint().apply {
            color = AndroidColor.rgb(204, 153, 0)
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val paintLine = Paint().apply {
            color = AndroidColor.LTGRAY
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }

        val activeQuiz = quizzes.find { it.id == filterQuizId }?.title ?: "All Quizzes"
        val activeCategory = categories.find { it.id == filterCategoryId }?.categoryName ?: "All Categories"
        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        for (p in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, p + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var yOffset = 40f
            if (p == 0) {
                canvas.drawText("NDC QUIZ APP - LEADERBOARD REPORT", 40f, yOffset, paintTitle)
                yOffset += 18f
                canvas.drawText("OFFICIAL LEADERBOARD & PERFORMANCE RECORD", 40f, yOffset, paintSub)
                yOffset += 16f

                paintText.textSize = 8.5f
                paintText.color = AndroidColor.GRAY
                canvas.drawText("Generated: $generatedAt", 40f, yOffset, paintText)
                yOffset += 12f
                canvas.drawText(
                    "Filters: Quiz ($activeQuiz) | Category ($activeCategory) | Region ($filterRegion) | Period ($filterPeriod)",
                    40f,
                    yOffset,
                    paintText
                )
                yOffset += 12f
                canvas.drawText("Total Qualified Records: ${sortedEntries.size} entries", 40f, yOffset, paintText)
                yOffset += 22f
            } else {
                canvas.drawText("OFFICIAL LEADERBOARD REPORT (Page ${p + 1} of $totalPages)", 40f, yOffset, paintSub)
                yOffset += 20f
            }

            paintHeader.textSize = 8.5f
            canvas.drawText("RK", 40f, yOffset, paintHeader)
            canvas.drawText("CANDIDATE / LOCATION", 70f, yOffset, paintHeader)
            canvas.drawText("PHONE", 250f, yOffset, paintHeader)
            canvas.drawText("SCORE", 345f, yOffset, paintHeader)
            canvas.drawText("TIME", 400f, yOffset, paintHeader)
            canvas.drawText("QUIZ MODULE", 448f, yOffset, paintHeader)

            yOffset += 6f
            paintLine.color = AndroidColor.LTGRAY
            canvas.drawLine(40f, yOffset, 555f, yOffset, paintLine)
            yOffset += 16f

            val startIdx = p * itemsPerPage
            val endIdx = minOf(startIdx + itemsPerPage, sortedEntries.size)

            if (sortedEntries.isEmpty()) {
                paintText.color = AndroidColor.BLACK
                paintText.textSize = 10f
                canvas.drawText("No leaderboard records available for this filter configuration.", 40f, yOffset, paintText)
            } else {
                for (i in startIdx until endIdx) {
                    val entry = sortedEntries[i]
                    val rankNum = i + 1
                    val phoneNumber = phoneByUserId[entry.userId].orEmpty().ifBlank { "N/A" }

                    paintText.isFakeBoldText = true
                    paintText.textSize = 9.5f
                    paintText.color = when (rankNum) {
                        1 -> AndroidColor.rgb(204, 153, 0)
                        2 -> AndroidColor.rgb(120, 120, 120)
                        3 -> AndroidColor.rgb(180, 110, 50)
                        else -> AndroidColor.BLACK
                    }
                    canvas.drawText("#$rankNum", 40f, yOffset + 4f, paintText)

                    paintText.isFakeBoldText = true
                    paintText.textSize = 9f
                    paintText.color = AndroidColor.BLACK
                    canvas.drawText(entry.userFullName.take(28), 70f, yOffset, paintText)

                    paintText.isFakeBoldText = false
                    paintText.textSize = 7.5f
                    paintText.color = AndroidColor.GRAY
                    canvas.drawText("${entry.region} • ${entry.constituency}".take(34), 70f, yOffset + 11f, paintText)

                    paintText.textSize = 8.5f
                    paintText.color = AndroidColor.BLACK
                    canvas.drawText(phoneNumber.take(16), 250f, yOffset + 4f, paintText)

                    paintText.isFakeBoldText = true
                    paintText.textSize = 9.5f
                    paintText.color = AndroidColor.rgb(0, 122, 51)
                    canvas.drawText("${entry.score} pts", 345f, yOffset + 4f, paintText)

                    paintText.isFakeBoldText = false
                    paintText.textSize = 8.5f
                    paintText.color = AndroidColor.BLACK
                    canvas.drawText("${entry.completionTimeSeconds}s", 400f, yOffset + 4f, paintText)

                    val entryQuizTitle = quizzes.find { it.id == entry.quizId }?.title ?: "Module"
                    val itemDisplay = if (entryQuizTitle.length > 20) entryQuizTitle.take(17) + "..." else entryQuizTitle
                    paintText.textSize = 8f
                    canvas.drawText(itemDisplay, 448f, yOffset + 4f, paintText)

                    yOffset += 24f
                    paintLine.color = AndroidColor.rgb(235, 235, 235)
                    canvas.drawLine(40f, yOffset, 555f, yOffset, paintLine)
                    yOffset += 14f
                }
            }

            paintText.isFakeBoldText = false
            paintText.color = AndroidColor.GRAY
            paintText.textSize = 8f
            canvas.drawText("Page ${p + 1} of $totalPages | Confidential Administrative Record", 40f, 810f, paintText)
            pdfDocument.finishPage(page)
        }

        val fileName = "NDC_Leaderboard_Export_${System.currentTimeMillis()}.pdf"
        val result = persistAndPrepareShare(context, pdfDocument, fileName)
        notifyAndSharePdf(context, result, "Share Leaderboard Report")
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun exportAuditLogsToPdf(
    context: Context,
    logsToExport: List<AuditLogEntity>
) {
    try {
        val pdfDocument = PdfDocument()
        val itemsPerPage = 20
        val totalPages = if (logsToExport.isEmpty()) 1 else ((logsToExport.size - 1) / itemsPerPage) + 1

        val paintText = Paint().apply {
            color = AndroidColor.BLACK
            textSize = 8.5f
            isAntiAlias = true
        }
        val paintTitle = Paint().apply {
            color = AndroidColor.rgb(0, 122, 51)
            textSize = 15f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val paintHeader = Paint().apply {
            color = AndroidColor.DKGRAY
            textSize = 9.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val paintLine = Paint().apply {
            color = AndroidColor.LTGRAY
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }

        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val timeFmt = SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault())

        for (p in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, p + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var yOffset = 40f
            if (p == 0) {
                canvas.drawText("NDC QUIZ APP - AUDIT LOG REPORT", 40f, yOffset, paintTitle)
                yOffset += 18f
                canvas.drawText("Generated: $generatedAt", 40f, yOffset, paintText)
                yOffset += 20f
            }

            canvas.drawText("ACTION", 40f, yOffset, paintHeader)
            canvas.drawText("TARGET", 145f, yOffset, paintHeader)
            canvas.drawText("ADMIN / USER", 390f, yOffset, paintHeader)
            canvas.drawText("TIME", 480f, yOffset, paintHeader)
            yOffset += 6f
            canvas.drawLine(40f, yOffset, 555f, yOffset, paintLine)
            yOffset += 16f

            val startIdx = p * itemsPerPage
            val endIdx = minOf(startIdx + itemsPerPage, logsToExport.size)

            for (i in startIdx until endIdx) {
                val log = logsToExport[i]
                canvas.drawText(log.action.take(20), 40f, yOffset, paintText)
                canvas.drawText(log.target.take(44), 145f, yOffset, paintText)
                canvas.drawText(log.adminName.take(16), 390f, yOffset, paintText)
                canvas.drawText(timeFmt.format(Date(log.timestamp)), 480f, yOffset, paintText)
                yOffset += 20f
            }

            paintText.color = AndroidColor.GRAY
            paintText.textSize = 8f
            canvas.drawText("Page ${p + 1} of $totalPages", 40f, 810f, paintText)
            paintText.color = AndroidColor.BLACK
            paintText.textSize = 8.5f
            pdfDocument.finishPage(page)
        }

        val fileName = "NDC_Audit_Logs_${System.currentTimeMillis()}.pdf"
        val result = persistAndPrepareShare(context, pdfDocument, fileName)
        notifyAndSharePdf(context, result, "Share Audit Log Report")
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
