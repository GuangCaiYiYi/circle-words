package com.dsh.circlewords

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.TimeUnit

data class OcrToken(
    val text: String,
    val box: Rect,
    val lineText: String
)

object OcrEngine {
    fun recognize(bitmap: Bitmap): List<OcrToken> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = Tasks.await(recognizer.process(image), 60, TimeUnit.SECONDS)
            val tokens = ArrayList<OcrToken>()
            for (block in result.textBlocks) {
                for (line in block.lines) {
                    val lineText = line.text
                    for (element in line.elements) {
                        val box = element.boundingBox ?: continue
                        tokens.add(OcrToken(element.text, box, lineText))
                    }
                }
            }
            return tokens
        } finally {
            recognizer.close()
        }
    }
}
