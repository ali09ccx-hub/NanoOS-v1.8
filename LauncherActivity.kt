package com.nanoos

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * الشاشة الرئيسية لنظام NanoOS.
 * تعرض تطبيقات لينكس فقط (وليس تطبيقات Android).
 * الملفات المستوردة من الهاتف تُنقل إلى المجلد المشترك الذي يراه نظام لينكس في /mnt/shared
 */
class LauncherActivity : Activity() {

    private class Item(val id: String, val title: String, val emoji: String, val color: Int, val special: Boolean)

    private val items = ArrayList<Item>()
    private lateinit var batteryText: TextView
    private val reqImport = 78

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun col(s: String): Int = Color.parseColor(s)

    private fun sharedDir(): File {
        val base = getExternalFilesDir(null) ?: filesDir
        val dir = File(base, "shared")
        dir.mkdirs()
        return dir
    }

    private val adapter = object : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            return tile(items[position])
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0 && scale > 0) batteryText.text = "🔋 ${level * 100 / scale}%"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(col("#0B0F2A"), col("#1A1250"), col("#3B1B73"))
        )

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL

        // ----- الشريط العلوي -----
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(20), dp(6), dp(20), dp(6))

        val brand = TextView(this)
        brand.text = "NanoOS"
        brand.textSize = 18f
        brand.setTypeface(null, Typeface.BOLD)
        brand.setTextColor(Color.WHITE)

        val sub = TextView(this)
        sub.text = "  Linux ARM 32-bit"
        sub.textSize = 12f
        sub.setTextColor(col("#99FFFFFF"))

        val spacer = View(this)

        val clock = TextClock(this)
        clock.format12Hour = "h:mm a"
        clock.format24Hour = "HH:mm"
        clock.textSize = 14f
        clock.setTextColor(Color.WHITE)

        batteryText = TextView(this)
        batteryText.textSize = 13f
        batteryText.setTextColor(Color.WHITE)
        batteryText.setPadding(dp(14), 0, 0, 0)

        bar.addView(brand)
        bar.addView(sub)
        bar.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))
        bar.addView(clock)
        bar.addView(batteryText)
        content.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)))

        // ----- شبكة تطبيقات لينكس -----
        val grid = GridView(this)
        grid.numColumns = GridView.AUTO_FIT
        grid.columnWidth = dp(100)
        grid.stretchMode = GridView.STRETCH_COLUMN_WIDTH
        grid.verticalSpacing = dp(10)
        grid.setPadding(dp(28), dp(14), dp(28), dp(14))
        grid.clipToPadding = false
        grid.selector = GradientDrawable()
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, pos, _ -> onItemClick(items[pos]) }
        grid.setOnItemLongClickListener { _, _, pos, _ -> onItemLongClick(items[pos]); true }
        content.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        root.addView(
            content,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        reload()
    }

    override fun onPause() {
        super.onPause()
        try { unregisterReceiver(batteryReceiver) } catch (e: Exception) { }
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        }
    }

    // ----- العناصر -----

    private fun reload() {
        items.clear()
        items.add(Item("terminal", "الطرفية", "🖥️", col("#37474F"), false))
        items.add(Item("files", "الملفات", "📁", col("#1E88E5"), false))
        items.add(Item("editor", "المحرر", "📝", col("#F9A825"), false))
        items.add(Item("python", "بايثون", "🐍", col("#2E7D32"), false))
        items.add(Item("games", "الألعاب", "🎮", col("#E64A19"), false))
        items.add(Item("store", "متجر لينكس", "🛒", col("#00897B"), false))
        items.add(Item("import", "استيراد من الهاتف", "📥", col("#8E24AA"), true))
        items.add(Item("settings", "الإعدادات", "⚙️", col("#546E7A"), false))

        val files = sharedDir().listFiles()
        if (files != null) {
            for (f in files.sortedBy { it.name.lowercase() }) {
                if (f.isFile) items.add(Item("file:" + f.name, f.name, "📦", col("#5D4037"), false))
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun tile(item: Item): View {
        val colView = LinearLayout(this)
        colView.orientation = LinearLayout.VERTICAL
        colView.gravity = Gravity.CENTER_HORIZONTAL
        colView.setPadding(0, dp(6), 0, dp(6))

        val box = TextView(this)
        box.text = item.emoji
        box.textSize = 30f
        box.gravity = Gravity.CENTER
        val bg = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(lighten(item.color), item.color)
        )
        bg.cornerRadius = dp(18).toFloat()
        box.background = bg
        box.elevation = dp(4).toFloat()
        box.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, dp(18).toFloat())
            }
        }
        colView.addView(box, LinearLayout.LayoutParams(dp(64), dp(64)))

        val name = TextView(this)
        name.text = item.title
        name.setTextColor(Color.WHITE)
        name.textSize = 11f
        name.maxLines = 2
        name.ellipsize = TextUtils.TruncateAt.END
        name.gravity = Gravity.CENTER
        name.setPadding(dp(2), dp(6), dp(2), 0)
        colView.addView(
            name,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        return colView
    }

    private fun lighten(c: Int): Int {
        val r = (Color.red(c) + 50).coerceAtMost(255)
        val g = (Color.green(c) + 50).coerceAtMost(255)
        val b = (Color.blue(c) + 50).coerceAtMost(255)
        return Color.rgb(r, g, b)
    }

    private fun onItemClick(item: Item) {
        if (item.special) {
            pickFiles()
        } else {
            val i = Intent(this, MainActivity::class.java)
            i.putExtra("app", item.title)
            i.putExtra("id", item.id)
            startActivity(i)
        }
    }

    private fun onItemLongClick(item: Item) {
        if (!item.id.startsWith("file:")) return
        val name = item.id.removePrefix("file:")
        AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(arrayOf("حذف الملف من النظام")) { _, _ ->
                File(sharedDir(), name).delete()
                reload()
            }
            .show()
    }

    // ----- الاستيراد من ذاكرة الهاتف -----

    private fun pickFiles() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "*/*"
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        try {
            startActivityForResult(i, reqImport)
        } catch (e: Exception) {
            toast("تعذّر فتح منتقي الملفات")
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != reqImport || resultCode != RESULT_OK || data == null) return

        val uris = ArrayList<Uri>()
        val clip = data.clipData
        if (clip != null) {
            for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
        } else {
            val single = data.data
            if (single != null) uris.add(single)
        }
        Thread {
            var n = 0
            for (u in uris) if (copyIn(u)) n++
            runOnUiThread {
                toast("تم نقل $n ملف إلى النظام")
                reload()
            }
        }.start()
    }

    private fun copyIn(uri: Uri): Boolean {
        return try {
            var name = "file_" + System.currentTimeMillis()
            val cursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            if (cursor != null) {
                cursor.use {
                    if (it.moveToFirst()) {
                        val n = it.getString(0)
                        if (n != null) name = n
                    }
                }
            }
            val safe = name.replace("/", "_")
            val input = contentResolver.openInputStream(uri) ?: return false
            input.use { ins ->
                File(sharedDir(), safe).outputStream().use { out -> ins.copyTo(out) }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        // الشاشة الرئيسية لا تُغلق بزر الرجوع
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
