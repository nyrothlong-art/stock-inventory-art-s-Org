package com.example.util

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.model.InventoryItem
import com.example.model.ProvinceShipment
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object PrintAndExportHelper {

    fun printItemSticker(context: Context, item: InventoryItem, appTitle: String) {
        val barcodeB64 = BarcodeGenerator.bitmapToBase64Png(
            BarcodeGenerator.generateCode128Bitmap(item.trackingCode, 560, 130)
        )
        val qrB64 = BarcodeGenerator.bitmapToBase64Png(
            BarcodeGenerator.generateQrBitmap(item.trackingCode, 220)
        )

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <style>
                @page { margin: 6mm; }
                body { font-family: sans-serif; margin: 0; padding: 8px; color: #000; }
                .sticker { max-width: 320px; margin: 0 auto; border: 2px solid #000; border-radius: 8px; padding: 12px; }
                .hdr { display: flex; justify-content: space-between; align-items: center; border-bottom: 1.5px dashed #000; padding-bottom: 6px; margin-bottom: 8px; }
                .brand { font-size: 12px; font-weight: 800; }
                .branch { font-size: 11px; font-weight: 700; border: 1px solid #000; padding: 2px 6px; border-radius: 4px; }
                .row { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
                .trk { font-family: monospace; font-size: 16px; font-weight: 800; word-break: break-all; margin: 6px 0; }
                .meta { font-size: 11px; line-height: 1.4; }
                .barcode { width: 100%; height: auto; margin-top: 8px; }
                .qr { width: 82px; height: 82px; }
              </style>
            </head>
            <body>
              <div class="sticker">
                <div class="hdr">
                  <span class="brand">${escapeHtml(appTitle)}</span>
                  <span class="branch">${escapeHtml(item.branch)}</span>
                </div>
                <div class="row">
                  <div>
                    <div class="trk">${escapeHtml(item.trackingCode)}</div>
                    <div class="meta">
                      Status: <b>${escapeHtml(item.status)}</b><br/>
                      Carrier: ${escapeHtml(item.carrier.ifBlank { "-" })}<br/>
                      In: ${escapeHtml(item.inDate)} ${escapeHtml(item.inTime)}
                    </div>
                  </div>
                  ${if (qrB64.isNotEmpty()) "<img class='qr' src='data:image/png;base64,$qrB64'/>" else ""}
                </div>
                ${if (barcodeB64.isNotEmpty()) "<img class='barcode' src='data:image/png;base64,$barcodeB64'/>" else ""}
              </div>
            </body>
            </html>
        """.trimIndent()

        printHtmlDocument(context, "Sticker_${item.trackingCode}", html)
    }

    fun printThermalReceipt(context: Context, shipment: ProvinceShipment, appTitle: String) {
        val barcodeB64 = BarcodeGenerator.bitmapToBase64Png(
            BarcodeGenerator.generateCode128Bitmap(shipment.batchCode, 540, 120)
        )
        val itemsHtml = shipment.trackingCodes.mapIndexed { idx, code ->
            "<tr><td>${idx + 1}.</td><td style='font-family:monospace;font-weight:700;'>${escapeHtml(code)}</td></tr>"
        }.joinToString("")

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <style>
                @page { size: 80mm auto; margin: 4mm; }
                body { font-family: sans-serif; width: 72mm; margin: 0 auto; color: #000; font-size: 12px; }
                .center { text-align: center; }
                .title { font-size: 15px; font-weight: 800; margin-bottom: 2px; }
                .sub { font-size: 11px; margin-bottom: 6px; }
                .div { border-top: 1.5px dashed #000; margin: 8px 0; }
                .kv { display: flex; justify-content: space-between; margin: 3px 0; }
                .kv b { font-weight: 700; }
                table { width: 100%; border-collapse: collapse; margin-top: 4px; }
                td { padding: 3px 2px; border-bottom: 1px dotted #ccc; font-size: 11.5px; }
                .total { font-size: 14px; font-weight: 800; text-align: right; margin-top: 6px; }
                .barcode { width: 100%; height: auto; margin-top: 8px; }
              </style>
            </head>
            <body>
              <div class="center">
                <div class="title">${escapeHtml(appTitle)}</div>
                <div class="sub">វិក័យបត្រផ្ញើទំនិញទៅខេត្ត / PROVINCIAL RECEIPT</div>
              </div>
              <div class="div"></div>
              <div class="kv"><span>Company / ក្រុមហ៊ុន:</span><b>${escapeHtml(shipment.company)}</b></div>
              <div class="kv"><span>Branch / សាខា:</span><b>${escapeHtml(shipment.branch)}</b></div>
              <div class="kv"><span>Date / កាលបរិច្ឆេទ:</span><span>${escapeHtml(shipment.createdDate)} ${escapeHtml(shipment.createdTime)}</span></div>
              <div class="kv"><span>Receiver / អ្នកទទួល:</span><b>${escapeHtml(shipment.receiverPhone)}</b></div>
              <div class="kv"><span>Sender / អ្នកផ្ញើ:</span><span>${escapeHtml(shipment.senderPhone.ifBlank { "-" })}</span></div>
              <div class="kv"><span>Destination / គោលដៅ:</span><b>${escapeHtml(shipment.destination)}</b></div>
              <div class="div"></div>
              <table>$itemsHtml</table>
              <div class="total">Total Packages: ${shipment.packageCount}</div>
              <div class="div"></div>
              ${if (barcodeB64.isNotEmpty()) "<img class='barcode' src='data:image/png;base64,$barcodeB64'/>" else ""}
              <div class="center" style="font-family:monospace;font-size:11px;margin-top:4px;">${escapeHtml(shipment.batchCode)}</div>
            </body>
            </html>
        """.trimIndent()

        printHtmlDocument(context, "Receipt_${shipment.batchCode}", html)
    }

    private fun printHtmlDocument(context: Context, jobName: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    /**
     * Generates a valid OOXML .xlsx spreadsheet in cache/exports/ and launches system share sheet.
     */
    fun exportInventoryToXlsx(context: Context, items: List<InventoryItem>): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val fileName = "StockInventory_${System.currentTimeMillis()}.xlsx"
            val outFile = File(exportDir, fileName)

            val headers = listOf(
                "Tracking Code", "Branch", "Status", "Carrier",
                "In Date", "In By", "In Time",
                "Open Date", "Open By", "Open Time",
                "Dispatch Date", "Dispatch By", "Dispatch Time",
                "Delivered Date", "Delivered By", "Delivered Time",
                "Province Company", "Destination", "Receiver Phone", "Sender Phone", "Batch ID"
            )

            val rows = mutableListOf<List<String>>()
            rows.add(headers)
            for (item in items) {
                rows.add(
                    listOf(
                        item.trackingCode, item.branch, item.status, item.carrier,
                        item.inDate, item.inBy, item.inTime,
                        item.openDate.orEmpty(), item.openBy.orEmpty(), item.openTime.orEmpty(),
                        item.dispatchDate.orEmpty(), item.dispatchBy.orEmpty(), item.dispatchTime.orEmpty(),
                        item.deliveredDate.orEmpty(), item.deliveredBy.orEmpty(), item.deliveredTime.orEmpty(),
                        item.provinceCompany.orEmpty(), item.provinceDest.orEmpty(),
                        item.provinceReceiverPhone.orEmpty(), item.provinceSenderPhone.orEmpty(),
                        item.provinceBatchId.orEmpty()
                    )
                )
            }

            writeMinimalXlsx(outFile, rows)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Stock Inventory Export (${items.size} items)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Export Inventory (.xlsx)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeMinimalXlsx(file: File, rows: List<List<String>>) {
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Inventory" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""

        val sheetBuilder = StringBuilder()
        sheetBuilder.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sheetBuilder.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rowIdx, cols ->
            val rNum = rowIdx + 1
            sheetBuilder.append("<row r=\"$rNum\">")
            cols.forEachIndexed { colIdx, value ->
                val ref = "${colLetter(colIdx)}$rNum"
                sheetBuilder.append("<c r=\"$ref\" t=\"inlineStr\"><is><t>${escapeXml(value)}</t></is></c>")
            }
            sheetBuilder.append("</row>")
        }
        sheetBuilder.append("</sheetData></worksheet>")

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun addEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypes)
            addEntry("_rels/.rels", rels)
            addEntry("xl/workbook.xml", workbook)
            addEntry("xl/_rels/workbook.xml.rels", workbookRels)
            addEntry("xl/worksheets/sheet1.xml", sheetBuilder.toString())
        }
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A' + (i % 26)))
            i = (i / 26) - 1
        }
        return sb.toString()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
