package com.geonwoo.budget.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.writeToURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosBackupFileLauncher : BackupFileLauncher {
    // Keep strong reference to active delegate until picker dismisses
    private var activeDelegate: NSObject? = null

    override fun saveFile(
        fileName: String,
        mimeType: String,
        content: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val tempPath = NSTemporaryDirectory().trimEnd('/') + "/" + fileName
        val tempUrl = NSURL.fileURLWithPath(tempPath)
        val nsContent = NSString.create(string = content)
        val written = nsContent.writeToURL(tempUrl, atomically = true, encoding = NSUTF8StringEncoding, error = null)
        if (!written) {
            onError("Failed to prepare temporary file")
            return
        }

        val picker = UIDocumentPickerViewController(forExportingURLs = listOf(tempUrl), asCopy = true)
        val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                activeDelegate = null
                onSuccess()
            }

            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                activeDelegate = null
            }
        }
        activeDelegate = delegate
        picker.delegate = delegate
        presentPicker(picker, onError)
    }

    override fun openJsonFile(
        onLoaded: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val types = listOf(UTTypeJSON, UTTypePlainText, UTTypeData)
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = types, asCopy = true)
        picker.allowsMultipleSelection = false
        val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                activeDelegate = null
                val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                if (url == null) {
                    onError("No file selected")
                    return
                }
                val accessed = url.startAccessingSecurityScopedResource()
                try {
                    val text = NSString.stringWithContentsOfURL(url, encoding = NSUTF8StringEncoding, error = null)
                    if (text != null) {
                        onLoaded(text)
                    } else {
                        onError("Unable to read selected file")
                    }
                } finally {
                    if (accessed) url.stopAccessingSecurityScopedResource()
                }
            }

            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                activeDelegate = null
            }
        }
        activeDelegate = delegate
        picker.delegate = delegate
        presentPicker(picker, onError)
    }

    private fun presentPicker(picker: UIDocumentPickerViewController, onError: (String) -> Unit) {
        val root = topViewController()
        if (root == null) {
            activeDelegate = null
            onError("Unable to present file picker")
            return
        }
        root.presentViewController(picker, animated = true, completion = null)
    }

    private fun topViewController(): UIViewController? {
        val app = UIApplication.sharedApplication
        val window = app.keyWindow ?: app.windows.firstOrNull() as? platform.UIKit.UIWindow
        var top = window?.rootViewController
        while (top?.presentedViewController != null) {
            top = top.presentedViewController
        }
        return top
    }
}

@Composable
actual fun rememberBackupFileLauncher(): BackupFileLauncher = remember { IosBackupFileLauncher() }
