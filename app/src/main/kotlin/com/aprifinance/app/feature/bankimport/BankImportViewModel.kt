package com.aprifinance.app.feature.bankimport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.R
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.PendingCaptureEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.domain.BankNotificationParser
import com.aprifinance.app.core.domain.ColumnMapping
import com.aprifinance.app.core.domain.ImportedRow
import com.aprifinance.app.core.domain.StatementImportParser
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

data class BankImportUiState(
  val preferences: UserPreferences = UserPreferences(),
  val pendingCaptures: List<PendingCaptureEntity> = emptyList(),
  val accounts: List<AccountEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val selectedAccountId: Long? = null,
  val rawTable: List<List<String>> = emptyList(),
  val columnMapping: ColumnMapping = ColumnMapping(0, 1, 2),
  val parsedStatementRows: List<ImportedRow> = emptyList(),
  val isImporting: Boolean = false,
  val importResult: Pair<Int, Int>? = null,
  val errorMessage: String? = null,
)

class BankImportViewModel(
  private val financeRepository: FinanceRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private data class ImportDraft(
    val selectedAccountId: Long? = null,
    val rawTable: List<List<String>> = emptyList(),
    val columnMapping: ColumnMapping = ColumnMapping(0, 1, 2),
    val parsedRows: List<ImportedRow> = emptyList(),
    val isImporting: Boolean = false,
    val importResult: Pair<Int, Int>? = null,
    val errorMessage: String? = null,
  )

  private val draft = MutableStateFlow(ImportDraft())

  val uiState: StateFlow<BankImportUiState> = combine(
    preferencesRepository.userPreferences,
    financeRepository.observePendingCaptures(),
    financeRepository.observeAccounts(),
    financeRepository.observeCategories(),
    draft,
  ) { prefs, captures, accounts, categories, d ->
    BankImportUiState(
      preferences = prefs,
      pendingCaptures = captures,
      accounts = accounts,
      categories = categories,
      selectedAccountId = d.selectedAccountId ?: accounts.firstOrNull()?.id,
      rawTable = d.rawTable,
      columnMapping = d.columnMapping,
      parsedStatementRows = d.parsedRows,
      isImporting = d.isImporting,
      importResult = d.importResult,
      errorMessage = d.errorMessage,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = BankImportUiState(),
  )

  fun parsePastedSms(rawText: String) {
    val baseCurrency = uiState.value.preferences.baseCurrencyCode
    val bucket = System.currentTimeMillis() / 60_000L
    val parsed = BankNotificationParser.parse(rawText, baseCurrency, bucket) ?: return
    viewModelScope.launch {
      financeRepository.recordPendingCapture(
        packageName = "manual.paste",
        appLabel = "SMS / Push",
        rawText = rawText.trim(),
        alert = parsed,
      )
    }
  }

  fun selectAccount(accountId: Long) {
    draft.update { it.copy(selectedAccountId = accountId) }
  }

  fun confirmCapture(capture: PendingCaptureEntity) {
    val state = uiState.value
    val accountId = state.selectedAccountId ?: return
    val cat = state.categories.firstOrNull {
      it.type == capture.detectedType && it.iconKey == capture.suggestedCategoryKey
    } ?: state.categories.firstOrNull { it.type == capture.detectedType }

    viewModelScope.launch {
      financeRepository.confirmPendingCapture(
        capture = capture,
        accountId = accountId,
        categoryId = cat?.id,
        baseCurrencyCode = state.preferences.baseCurrencyCode,
      )
    }
  }

  fun ignoreCapture(captureId: Long) {
    viewModelScope.launch {
      financeRepository.ignorePendingCapture(captureId)
    }
  }

  fun loadStatementFile(context: Context, uri: Uri) {
    val defaultCurrency = uiState.value.preferences.baseCurrencyCode
    draft.update { it.copy(isImporting = true, importResult = null, errorMessage = null) }

    viewModelScope.launch {
      try {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val path = uri.toString().lowercase()

        when {
          mime.contains("pdf") || path.endsWith(".pdf") -> {
            val pdfText = extractPdfTextWithMlKit(context, uri)
            val rows = StatementImportParser.parsePdfText(pdfText, defaultCurrency)
            draft.update {
              it.copy(
                rawTable = emptyList(),
                parsedRows = rows,
                isImporting = false,
                errorMessage = if (rows.isEmpty()) context.getString(R.string.import_error_pdf_empty) else null,
              )
            }
          }
          mime.contains("spreadsheet") || path.endsWith(".xlsx") -> {
            val table = withContext(Dispatchers.IO) {
              context.contentResolver.openInputStream(uri)?.use { stream ->
                StatementImportParser.parseXlsxTable(stream)
              } ?: emptyList()
            }
            applyTable(table, defaultCurrency)
          }
          else -> {
            val text = withContext(Dispatchers.IO) {
              context.contentResolver.openInputStream(uri)?.use { stream ->
                val limited = ByteArray(10 * 1024 * 1024)
                var offset = 0
                while (offset < limited.size) {
                  val read = stream.read(limited, offset, limited.size - offset)
                  if (read < 0) break
                  offset += read
                }
                String(limited, 0, offset, Charsets.UTF_8)
              }.orEmpty()
            }
            val table = StatementImportParser.parseCsvTable(text)
            applyTable(table, defaultCurrency)
          }
        }
      } catch (t: Throwable) {
        draft.update {
          it.copy(
            rawTable = emptyList(),
            parsedRows = emptyList(),
            isImporting = false,
            errorMessage = t.localizedMessage ?: context.getString(R.string.import_error_parse),
          )
        }
      }
    }
  }

  private fun applyTable(table: List<List<String>>, defaultCurrency: String) {
    if (table.isEmpty()) {
      draft.update { it.copy(rawTable = emptyList(), parsedRows = emptyList(), isImporting = false) }
      return
    }
    val mapping = StatementImportParser.autoDetectMapping(table.first())
    val rows = StatementImportParser.parseTableRows(table, mapping, defaultCurrency, hasHeader = true)
    draft.update {
      it.copy(
        rawTable = table,
        columnMapping = mapping,
        parsedRows = rows,
        isImporting = false,
      )
    }
  }

  fun updateColumnMapping(dateCol: Int, amountCol: Int, descCol: Int) {
    val current = draft.value
    if (current.rawTable.isEmpty()) return
    val newMap = ColumnMapping(
      dateCol = dateCol.coerceAtLeast(0),
      amountCol = amountCol.coerceAtLeast(0),
      merchantCol = descCol.coerceAtLeast(0),
      currencyCol = current.columnMapping.currencyCol,
    )
    val rows = StatementImportParser.parseTableRows(
      rows = current.rawTable,
      mapping = newMap,
      defaultCurrencyCode = uiState.value.preferences.baseCurrencyCode,
      hasHeader = true,
    )
    draft.update { it.copy(columnMapping = newMap, parsedRows = rows) }
  }

  fun runImport() {
    val state = uiState.value
    val accountId = state.selectedAccountId ?: return
    if (state.parsedStatementRows.isEmpty()) return

    draft.update { it.copy(isImporting = true) }
    viewModelScope.launch {
      val result = financeRepository.importStatementRows(
        accountId = accountId,
        baseCurrencyCode = state.preferences.baseCurrencyCode,
        rows = state.parsedStatementRows,
      )
      draft.update {
        it.copy(
          isImporting = false,
          importResult = result,
          parsedRows = emptyList(),
          rawTable = emptyList(),
        )
      }
    }
  }

  private suspend fun extractPdfTextWithMlKit(context: Context, uri: Uri): String =
    withContext(Dispatchers.IO) {
      val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r")
        ?: return@withContext ""
      val sb = StringBuilder()
      val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
      try {
        pfd.use { descriptor ->
          PdfRenderer(descriptor).use { renderer ->
            val pageLimit = minOf(renderer.pageCount, 8)
            for (i in 0 until pageLimit) {
              renderer.openPage(i).use { page ->
                val maxDim = 1600f
                val scale = minOf(2f, maxDim / maxOf(page.width, page.height).coerceAtLeast(1))
                val targetW = (page.width * scale).toInt().coerceAtLeast(1)
                val targetH = (page.height * scale).toInt().coerceAtLeast(1)
                val bitmap = createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                try {
                  page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                  val text = recognizeTextSuspend(client, InputImage.fromBitmap(bitmap, 0))
                  sb.appendLine(text)
                } finally {
                  bitmap.recycle()
                }
              }
            }
          }
        }
      } finally {
        try {
          client.close()
        } catch (_: Throwable) {
        }
      }
      sb.toString()
    }

  private suspend fun recognizeTextSuspend(client: TextRecognizer, image: InputImage): String =
    suspendCancellableCoroutine { cont ->
      client.process(image)
        .addOnSuccessListener { result ->
          if (cont.isActive) cont.resume(result.text)
        }
        .addOnFailureListener {
          if (cont.isActive) cont.resume("")
        }
    }
}
