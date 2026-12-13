package com.aprifinance.app.feature.scanner

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.scale
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.model.CurrencyFormatter
import com.aprifinance.app.core.model.SupportedCurrency
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScannerScreen(
  viewModel: ReceiptScannerViewModel,
  onClose: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val isRussian = state.preferences.languageTag == "ru"

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  var errorMessage by remember { mutableStateOf<String?>(null) }
  val readImageErr = stringResource(R.string.scanner_error_read_image)
  val cameraErr = stringResource(R.string.scanner_error_camera)
  val captureErr = stringResource(R.string.scanner_error_capture)
  val coroutineScope = rememberCoroutineScope()

  val galleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      errorMessage = null
      viewModel.setProcessing(true)
      coroutineScope.launch {
        try {
          val image = withContext(Dispatchers.IO) {
            decodeGalleryInputImage(context, uri)
          }
          if (image == null) {
            viewModel.setProcessing(false)
            errorMessage = readImageErr
          } else {
            runMlKitOnInputImage(
              image = image,
              onComplete = { text, qrs -> viewModel.onScanResult(text, qrs) },
            )
          }
        } catch (t: Throwable) {
          Log.e("ReceiptScanner", "Gallery decode failed", t)
          viewModel.setProcessing(false)
          errorMessage = readImageErr
        }
      }
    }
  }

  var showPasteDialog by remember { mutableStateOf(false) }
  var showAddItemDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<EditableReceiptItem?>(null) }
  var showSplitGroupDialog by remember { mutableStateOf(false) }

  BackHandler(enabled = state.isReviewing) {
    viewModel.rescan()
  }

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              if (state.isReviewing) {
                stringResource(R.string.scanner_review_title)
              } else {
                stringResource(R.string.scanner_title)
              },
            )
          },
          navigationIcon = {
            IconButton(onClick = onClose) {
              Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel))
            }
          },
          actions = {
            if (state.isReviewing) {
              TextButton(onClick = viewModel::rescan) {
                Text(stringResource(R.string.scanner_rescan))
              }
            }
          },
        )
      },
    ) { innerPadding ->
      if (!state.isReviewing) {
        CameraCaptureContent(
          hasCameraPermission = hasCameraPermission,
          isProcessing = state.isProcessing,
          errorMessage = errorMessage,
          onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          onCaptureStarted = {
            errorMessage = null
            viewModel.setProcessing(true)
          },
          onCaptureProxy = { proxy ->
            processImageProxy(proxy) { text, qrs ->
              viewModel.onScanResult(text, qrs)
            }
          },
          onCaptureError = { msg ->
            viewModel.setProcessing(false)
            errorMessage = msg
          },
          onPickGallery = {
            galleryLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          onPasteText = { showPasteDialog = true },
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        )
      } else {
        ReceiptReviewContent(
          state = state,
          isRussian = isRussian,
          onMerchantChange = viewModel::updateMerchant,
          onSelectAccount = viewModel::selectAccount,
          onSelectItemCategory = viewModel::setItemCategory,
          onEditItem = { editingItem = it },
          onRemoveItem = viewModel::removeItem,
          onAddItem = { showAddItemDialog = true },
          onSaveExpense = { viewModel.saveAsExpense(onClose) },
          onSendToSplit = { showSplitGroupDialog = true },
          contentPadding = innerPadding,
        )
      }
    }
  }

  if (showPasteDialog) {
    PasteReceiptDialog(
      onDismiss = { showPasteDialog = false },
      onConfirm = { pasted ->
        showPasteDialog = false
        val isQr = pasted.trimStart().startsWith("http", ignoreCase = true) || pasted.contains("s=")
        viewModel.onScanResult(
          ocrText = if (isQr) "" else pasted,
          qrValues = if (isQr) listOf(pasted) else emptyList(),
        )
      },
    )
  }

  if (showAddItemDialog) {
    AddReceiptItemDialog(
      onDismiss = { showAddItemDialog = false },
      onConfirm = { name, price ->
        viewModel.addManualItem(name, price)
        showAddItemDialog = false
      },
    )
  }

  editingItem?.let { item ->
    AddReceiptItemDialog(
      initialName = item.name,
      initialPrice = String.format(java.util.Locale.US, "%.2f", item.totalMinor / 100.0),
      isEdit = true,
      onDismiss = { editingItem = null },
      onConfirm = { name, price ->
        viewModel.updateItem(item.id, name, price)
        editingItem = null
      },
    )
  }

  if (showSplitGroupDialog) {
    AlertDialog(
      onDismissRequest = { showSplitGroupDialog = false },
      title = { Text(stringResource(R.string.scanner_choose_split_group)) },
      text = {
        if (state.splitGroups.isEmpty()) {
          Text(stringResource(R.string.split_empty_groups))
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.splitGroups.forEach { group ->
              FilledTonalButton(
                onClick = {
                  showSplitGroupDialog = false
                  viewModel.sendToSplitGroup(group.id, onClose)
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("${group.name} (${SupportedCurrency.fromCode(group.currencyCode).symbol})")
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showSplitGroupDialog = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun CameraCaptureContent(
  hasCameraPermission: Boolean,
  isProcessing: Boolean,
  errorMessage: String?,
  onRequestPermission: () -> Unit,
  onCaptureStarted: () -> Unit,
  onCaptureProxy: (ImageProxy) -> Unit,
  onCaptureError: (String) -> Unit,
  onPickGallery: () -> Unit,
  onPasteText: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val imageCapture = remember {
    ImageCapture.Builder()
      .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
      .build()
  }
  var previewView by remember { mutableStateOf<PreviewView?>(null) }
  var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
  var isCameraBound by remember { mutableStateOf(false) }

  val cameraUnavailableMsg = stringResource(R.string.scanner_error_camera)
  val captureFailedMsg = stringResource(R.string.scanner_error_capture)

  LaunchedEffect(hasCameraPermission, previewView, lifecycleOwner) {
    val pv = previewView
    if (!hasCameraPermission || pv == null) {
      isCameraBound = false
      return@LaunchedEffect
    }
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    cameraProviderFuture.addListener({
      try {
        val cameraProvider = cameraProviderFuture.get()
        boundProvider = cameraProvider
        val preview = Preview.Builder().build().also {
          it.surfaceProvider = pv.surfaceProvider
        }
        cameraProvider.unbindAll()
        cameraProvider.bindToLifecycle(
          lifecycleOwner,
          CameraSelector.DEFAULT_BACK_CAMERA,
          preview,
          imageCapture,
        )
        isCameraBound = true
      } catch (t: Throwable) {
        isCameraBound = false
        onCaptureError(t.localizedMessage ?: cameraUnavailableMsg)
      }
    }, ContextCompat.getMainExecutor(context))
  }

  DisposableEffect(lifecycleOwner) {
    onDispose {
      try {
        boundProvider?.unbindAll()
      } catch (_: Throwable) {
      }
    }
  }

  Column(
    modifier = modifier.padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (!errorMessage.isNullOrBlank()) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
      ) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (hasCameraPermission) {
          AndroidView(
            factory = { ctx ->
              PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
              }.also { previewView = it }
            },
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.scanner_permission_needed),
              style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onRequestPermission) {
              Text(stringResource(R.string.scanner_grant_permission))
            }
          }
        }

        if (isProcessing) {
          CircularProgressIndicator()
        }
      }
    }

    if (hasCameraPermission) {
      Button(
        onClick = {
          onCaptureStarted()
          try {
            imageCapture.takePicture(
              ContextCompat.getMainExecutor(context),
              object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                  onCaptureProxy(image)
                }

                override fun onError(exception: ImageCaptureException) {
                  onCaptureError(exception.localizedMessage ?: captureFailedMsg)
                }
              },
            )
          } catch (t: Throwable) {
            onCaptureError(t.localizedMessage ?: captureFailedMsg)
          }
        },
        enabled = !isProcessing && isCameraBound,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.scanner_capture))
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      OutlinedButton(
        onClick = onPickGallery,
        enabled = !isProcessing,
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.scanner_gallery))
      }
      OutlinedButton(
        onClick = onPasteText,
        enabled = !isProcessing,
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.scanner_paste_text))
      }
    }
  }
}

@Composable
private fun ReceiptReviewContent(
  state: ReceiptScannerUiState,
  isRussian: Boolean,
  onMerchantChange: (String) -> Unit,
  onSelectAccount: (Long) -> Unit,
  onSelectItemCategory: (Long, Long) -> Unit,
  onEditItem: (EditableReceiptItem) -> Unit,
  onRemoveItem: (Long) -> Unit,
  onAddItem: () -> Unit,
  onSaveExpense: () -> Unit,
  onSendToSplit: () -> Unit,
  contentPadding: PaddingValues,
) {
  val selectedAccount = state.accounts.firstOrNull { it.id == state.selectedAccountId }
  val currencyCode = selectedAccount?.currencyCode ?: state.preferences.baseCurrencyCode

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 8.dp,
      bottom = contentPadding.calculateBottomPadding() + 24.dp,
      start = 16.dp,
      end = 16.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      OutlinedTextField(
        value = state.merchant,
        onValueChange = onMerchantChange,
        label = { Text(stringResource(R.string.scanner_merchant)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    item {
      Text(stringResource(R.string.tx_account), style = MaterialTheme.typography.labelLarge)
      Spacer(modifier = Modifier.height(6.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.accounts, key = { it.id }) { acc ->
          FilterChip(
            selected = acc.id == state.selectedAccountId,
            onClick = { onSelectAccount(acc.id) },
            label = { Text(acc.name) },
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = CurrencyFormatter.formatMinor(state.totalMinor, currencyCode),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        FilledTonalButton(onClick = onAddItem) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(stringResource(R.string.scanner_add_item))
        }
      }
    }

    if (state.items.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
          Text(
            text = stringResource(R.string.scanner_empty_notice),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(state.items, key = { it.id }) { item ->
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = CurrencyFormatter.formatMinor(item.totalMinor, currencyCode),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              IconButton(onClick = { onEditItem(item) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { onRemoveItem(item.id) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(state.expenseCategories, key = { it.id }) { cat ->
                FilterChip(
                  selected = item.categoryId == cat.id,
                  onClick = { onSelectItemCategory(item.id, cat.id) },
                  label = { Text(cat.displayName(isRussian)) },
                )
              }
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onSendToSplit,
          enabled = state.totalMinor > 0L,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
        ) {
          Text(stringResource(R.string.scanner_send_split))
        }
        Button(
          onClick = onSaveExpense,
          enabled = state.totalMinor > 0L && state.selectedAccountId != null,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
        ) {
          Text(stringResource(R.string.scanner_save_expense))
        }
      }
    }
  }
}

@Composable
private fun PasteReceiptDialog(
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var text by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.scanner_paste_text)) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = { Text(stringResource(R.string.scanner_paste_hint)) },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
private fun AddReceiptItemDialog(
  initialName: String = "",
  initialPrice: String = "",
  isEdit: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (String, String) -> Unit,
) {
  var name by remember { mutableStateOf(initialName) }
  var price by remember { mutableStateOf(initialPrice) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(if (isEdit) R.string.scanner_edit_item else R.string.scanner_add_item)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.scanner_item_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = price,
          onValueChange = { price = it },
          label = { Text(stringResource(R.string.scanner_item_price)) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(name, price) },
        enabled = name.isNotBlank() && price.isNotBlank(),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

private const val MAX_SCAN_DIMENSION_PX = 2048

private fun decodeGalleryInputImage(context: Context, uri: Uri): InputImage? {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
    try {
      val source = ImageDecoder.createSource(context.contentResolver, uri)
      val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = false
        val maxDim = max(info.size.width, info.size.height)
        if (maxDim > MAX_SCAN_DIMENSION_PX && maxDim > 0) {
          val scale = MAX_SCAN_DIMENSION_PX.toFloat() / maxDim.toFloat()
          val targetW = (info.size.width * scale).roundToInt().coerceAtLeast(1)
          val targetH = (info.size.height * scale).roundToInt().coerceAtLeast(1)
          decoder.setTargetSize(targetW, targetH)
        }
      }
      return InputImage.fromBitmap(bitmap, 0)
    } catch (t: Throwable) {
      Log.w("ReceiptScanner", "ImageDecoder failed, falling back to stream decode", t)
    }
  }
  return decodeBitmapViaStream(context, uri)
}

private fun decodeBitmapViaStream(context: Context, uri: Uri): InputImage? {
  val resolver = context.contentResolver
  val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  resolver.openInputStream(uri)?.use { stream ->
    BitmapFactory.decodeStream(stream, null, bounds)
  } ?: return null

  val maxDim = max(bounds.outWidth, bounds.outHeight)
  var sampleSize = 1
  if (maxDim > MAX_SCAN_DIMENSION_PX) {
    while ((maxDim / sampleSize) > MAX_SCAN_DIMENSION_PX) {
      sampleSize *= 2
    }
  }

  val decodeOpts = BitmapFactory.Options().apply {
    inSampleSize = sampleSize
    inPreferredConfig = Bitmap.Config.ARGB_8888
  }
  val bitmap = resolver.openInputStream(uri)?.use { stream ->
    BitmapFactory.decodeStream(stream, null, decodeOpts)
  } ?: return null

  val rotationDegrees = try {
    resolver.openInputStream(uri)?.use { stream ->
      when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
      }
    } ?: 0
  } catch (_: Throwable) {
    0
  }

  return InputImage.fromBitmap(bitmap, rotationDegrees)
}

private fun downscaleBitmapIfNeeded(bitmap: Bitmap): Bitmap {
  val maxDim = max(bitmap.width, bitmap.height)
  if (maxDim <= MAX_SCAN_DIMENSION_PX || maxDim <= 0) return bitmap
  val scale = MAX_SCAN_DIMENSION_PX.toFloat() / maxDim.toFloat()
  val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
  val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
  return bitmap.scale(targetW, targetH)
}

private fun processImageProxy(
  imageProxy: ImageProxy,
  onComplete: (String, List<String>) -> Unit,
) {
  val inputImage = try {
    val bitmap = downscaleBitmapIfNeeded(imageProxy.toBitmap())
    val rotation = imageProxy.imageInfo.rotationDegrees
    InputImage.fromBitmap(bitmap, rotation)
  } catch (t: Throwable) {
    Log.e("ReceiptScanner", "Camera ImageProxy decode failed", t)
    null
  } finally {
    imageProxy.close()
  }

  if (inputImage == null) {
    onComplete("", emptyList())
    return
  }

  runMlKitOnInputImage(
    image = inputImage,
    onComplete = onComplete,
  )
}

private fun runMlKitOnInputImage(
  image: InputImage,
  onComplete: (String, List<String>) -> Unit,
) {
  val textClient = try {
    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
  } catch (t: Throwable) {
    Log.e("ReceiptScanner", "TextRecognition.getClient failed", t)
    onComplete("", emptyList())
    return
  }
  val barcodeClient = try {
    BarcodeScanning.getClient()
  } catch (t: Throwable) {
    Log.e("ReceiptScanner", "BarcodeScanning.getClient failed", t)
    null
  }

  fun finish(text: String, qrs: List<String>) {
    try {
      textClient.close()
    } catch (_: Throwable) {
    }
    try {
      barcodeClient?.close()
    } catch (_: Throwable) {
    }
    onComplete(text, qrs)
  }

  try {
    textClient.process(image)
      .addOnSuccessListener { visionText ->
        val recognizedText = OcrLayoutReconstructor.reconstructLines(visionText)
        if (barcodeClient == null) {
          finish(recognizedText, emptyList())
        } else {
          barcodeClient.process(image)
            .addOnSuccessListener { barcodes ->
              finish(recognizedText, barcodes.mapNotNull { it.rawValue })
            }
            .addOnFailureListener {
              finish(recognizedText, emptyList())
            }
        }
      }
      .addOnFailureListener { e ->
        Log.w("ReceiptScanner", "TextRecognition process failed", e)
        if (barcodeClient == null) {
          finish("", emptyList())
        } else {
          barcodeClient.process(image)
            .addOnSuccessListener { barcodes ->
              finish("", barcodes.mapNotNull { it.rawValue })
            }
            .addOnFailureListener {
              finish("", emptyList())
            }
        }
      }
  } catch (t: Throwable) {
    Log.e("ReceiptScanner", "ML Kit processing threw", t)
    finish("", emptyList())
  }
}
