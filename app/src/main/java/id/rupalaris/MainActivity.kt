package id.rupalaris

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.widget.*
import java.text.NumberFormat
import java.util.Locale
import kotlin.concurrent.thread

private const val SIDE = 1080
private val GREEN = Color.parseColor("#0F6B4F")
private val CREAM = Color.parseColor("#FFF9F0")
private val INK = Color.parseColor("#1F2421")

class MainActivity : Activity() {
    private var source: Bitmap? = null
    private var result: Bitmap? = null
    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private lateinit var price: EditText
    private lateinit var light: SeekBar
    private lateinit var position: SeekBar
    private lateinit var save: Button

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }
        status = label("Belum ada foto. Pilih satu dulu.")
        preview = ImageView(this).apply {
            adjustViewBounds = true
            contentDescription = "Pratinjau foto"
        }
        price = EditText(this).apply {
            hint = "Harga, contoh 25000"
            inputType = InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(10))
            setTextColor(INK)
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) = render()
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        light = slider(100, 20)
        position = slider(100, 50)
        save = button("Simpan") { saveResult() }.apply { isEnabled = false }
        listOf(button("Pilih foto") { pick() }, status, preview, label("Kecerahan"), light,
            label("Geser potongan"), position, price, save).forEach { box.addView(it) }
        setContentView(ScrollView(this).apply { setBackgroundColor(CREAM); addView(box) })
    }

    private fun label(t: String) = TextView(this).apply { text = t; setTextColor(INK); setPadding(0, 24, 0, 8) }

    private fun button(t: String, run: () -> Unit) = Button(this).apply {
        text = t
        setOnClickListener { run() }
    }

    private fun slider(top: Int, start: Int) = SeekBar(this).apply {
        max = top
        progress = start
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) = render()
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }

    private fun pick() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        startActivityForResult(intent, 1)
    }

    override fun onActivityResult(code: Int, res: Int, data: Intent?) {
        super.onActivityResult(code, res, data)
        val uri = data?.data ?: return
        if (code == 1 && res == RESULT_OK) load(uri)
    }

    // ImageDecoder otomatis mengikuti rotasi EXIF
    private fun load(uri: Uri) {
        status.text = "Membuka foto..."
        save.isEnabled = false
        thread {
            val bmp = runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { d, info, _ ->
                    val short = minOf(info.size.width, info.size.height)
                    if (short > SIDE) {
                        val k = SIDE.toFloat() / short
                        d.setTargetSize((info.size.width * k).toInt(), (info.size.height * k).toInt())
                    }
                    d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }.getOrNull()
            runOnUiThread {
                if (bmp == null) {
                    status.text = "Foto gagal dibuka. Coba foto lain."
                    save.isEnabled = result != null
                } else {
                    source = bmp
                    status.text = ""
                    render()
                }
            }
        }
    }

    private fun render() {
        val src = source ?: return
        val side = minOf(src.width, src.height)
        val left = (src.width - side) * position.progress / 100
        val top = (src.height - side) * position.progress / 100
        val out = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val add = light.progress.toFloat()
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(floatArrayOf(
                1f, 0f, 0f, 0f, add,
                0f, 1f, 0f, 0f, add,
                0f, 0f, 1f, 0f, add,
                0f, 0f, 0f, 1f, 0f))
        }
        canvas.drawBitmap(src, Rect(left, top, left + side, top + side), Rect(0, 0, SIDE, SIDE), paint)
        price.text.toString().toLongOrNull()?.let { value ->
            val text = "Rp" + NumberFormat.getIntegerInstance(Locale("id", "ID")).format(value)
            val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 72f
                typeface = Typeface.DEFAULT_BOLD
                color = Color.WHITE
            }
            val width = pen.measureText(text)
            canvas.drawRoundRect(40f, 920f, 100f + width, 1040f, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GREEN })
            canvas.drawText(text, 70f, 1005f, pen)
        }
        result = out
        preview.setImageBitmap(out)
        save.isEnabled = true
    }

    private fun saveResult() {
        val bmp = result ?: return
        save.isEnabled = false
        thread {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "rupalaris_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Rupalaris")
            }
            var uri: Uri? = null
            val ok = runCatching {
                uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                contentResolver.openOutputStream(uri!!)!!.use { check(bmp.compress(Bitmap.CompressFormat.JPEG, 85, it)) }
            }.isSuccess
            if (!ok) uri?.let { contentResolver.delete(it, null, null) }
            runOnUiThread {
                status.text = if (ok) "Sudah jadi! Cek folder Pictures/Rupalaris." else "Gagal menyimpan. Coba lagi."
                save.isEnabled = true
            }
        }
    }
}
