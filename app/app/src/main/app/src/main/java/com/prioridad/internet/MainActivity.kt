package com.prioridad.internet

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.VpnService
import android.os.*
import android.text.*
import android.view.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class PriorityVpnService : VpnService() {
    private var vpn: ParcelFileDescriptor? = null

    companion object {
        var isRunning = false
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            isRunning = false
            vpn?.close()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val allowed = intent?.getStringArrayListExtra("APPS") ?: arrayListOf()
        val chId = "prioridad_vpn"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(chId, "Prioridad VPN", NotificationManager.IMPORTANCE_LOW))
        }

        val stopPi = PendingIntent.getService(
            this, 0, Intent(this, PriorityVpnService::class.java).apply { action = "STOP" },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, chId)
            .setContentTitle("Prioridad de Internet Activa")
            .setContentText("Solo ${allowed.size} app(s) con conexión")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .addAction(android.R.drawable.ic_media_pause, "Detener", stopPi)
            .setOngoing(true)
            .build()

        startForeground(1, notif)

        val builder = Builder()
            .setSession("Prioridad de Internet")
            .addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addRoute("::", 0)

        try {
            builder.addDisallowedApplication(packageName)
            allowed.forEach { builder.addDisallowedApplication(it) }
        } catch (_: Exception) {}

        vpn?.close()
        vpn = builder.establish()
        isRunning = true
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        vpn?.close()
        super.onDestroy()
    }
}

class MainActivity : AppCompatActivity() {
    data class Item(val name: String, val pkg: String, val icon: Drawable, var ok: Boolean)

    private val all = mutableListOf<Item>()
    private val shown = mutableListOf<Item>()
    private val saved = mutableSetOf<String>()
    private lateinit var btn: Button
    private lateinit var adapter: BaseAdapter

    private val vpnLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) toggleVpn(true)
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val prefs = getSharedPreferences("p_prefs", Context.MODE_PRIVATE)
        saved.addAll(prefs.getStringSet("apps", emptySet()) ?: emptySet())

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F1115"))
            setPadding(32, 48, 32, 24)
        }

        val title = TextView(this).apply {
            text = "Prioridad de Internet"
            textSize = 22f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 20)
        }

        val search = EditText(this).apply {
            hint = "Buscar aplicación..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1A1D24"))
            setPadding(24, 24, 24, 24)
        }

        btn = Button(this).apply {
            setOnClickListener {
                if (PriorityVpnService.isRunning) toggleVpn(false)
                else {
                    val i = VpnService.prepare(this@MainActivity)
                    if (i != null) vpnLauncher.launch(i) else toggleVpn(true)
                }
            }
        }

        val list = ListView(this)
        root.addView(title)
        root.addView(search)
        root.addView(btn)
        root.addView(list)
        setContentView(root)

        val pm = packageManager
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { it.packageName != packageName && pm.getLaunchIntentForPackage(it.packageName) != null }
            .forEach {
                all.add(Item(pm.getApplicationLabel(it).toString(), it.packageName, pm.getApplicationIcon(it), saved.contains(it.packageName)))
            }

        adapter = object : BaseAdapter() {
            override fun getCount() = shown.size
            override fun getItem(p: Int) = shown[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, v: View?, g: ViewGroup): View {
                val item = shown[p]
                val row = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(16, 20, 16, 20)
                }
                val iv = ImageView(this@MainActivity).apply { setImageDrawable(item.icon) }
                val tv = TextView(this@MainActivity).apply {
                    text = item.name
                    setTextColor(if (item.ok) Color.parseColor("#00E676") else Color.WHITE)
                    textSize = 16f
                    setPadding(24, 0, 0, 0)
                }
                val cb = CheckBox(this@MainActivity).apply {
                    isChecked = item.ok
                    isClickable = false
                }
                row.addView(iv, LinearLayout.LayoutParams(96, 96))
                row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(cb)
                row.setOnClickListener {
                    item.ok = !item.ok
                    if (item.ok) saved.add(item.pkg) else saved.remove(item.pkg)
                    prefs.edit().putStringSet("apps", saved).apply()
                    refreshBtn()
                    notifyDataSetChanged()
                    if (PriorityVpnService.isRunning) toggleVpn(true)
                }
                return row
            }
        }
        list.adapter = adapter

        fun filter(q: String) {
            shown.clear()
            shown.addAll(all.filter { it.name.lowercase().contains(q.lowercase()) }
                .sortedWith(compareByDescending<Item> { it.ok }.thenBy { it.name.lowercase() }))
            adapter.notifyDataSetChanged()
        }
        filter("")
        refreshBtn()

        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = filter(s?.toString() ?: "")
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }

    private fun toggleVpn(start: Boolean) {
        val i = Intent(this, PriorityVpnService::class.java)
        if (start) {
            i.putStringArrayListExtra("APPS", ArrayList(saved))
            ContextCompat.startForegroundService(this, i)
            PriorityVpnService.isRunning = true
        } else {
            i.action = "STOP"
            startService(i)
            PriorityVpnService.isRunning = false
        }
        refreshBtn()
    }

    private fun refreshBtn() {
        if (PriorityVpnService.isRunning) {
            btn.text = "DETENER PRIORIDAD (${saved.size} apps)"
            btn.setBackgroundColor(Color.parseColor("#FF5252"))
            btn.setTextColor(Color.WHITE)
        } else {
            btn.text = "ACTIVAR PRIORIDAD (${saved.size} apps)"
            btn.setBackgroundColor(Color.parseColor("#00E676"))
            btn.setTextColor(Color.BLACK)
        }
    }
}
