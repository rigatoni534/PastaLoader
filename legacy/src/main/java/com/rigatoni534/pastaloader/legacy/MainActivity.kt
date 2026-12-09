package com.rigatoni534.pastaloader.legacy

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.snackbar.Snackbar
import com.rigatoni534.pastaloader.core.AppState
import com.rigatoni534.pastaloader.core.Catalog
import com.rigatoni534.pastaloader.core.LoaderModel
import com.google.android.material.R as M

/** PastaLoader for Android 5+: Material 3 Expressive with plain Views. */
class MainActivity : AppCompatActivity(), LoaderModel.Listener {
    private lateinit var model: LoaderModel
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var content: LinearLayout
    private lateinit var hero: Hero
    private val cards = LinkedHashMap<String, Card>()
    private var first = true

    private class Hero(val root: View) {
        val shape: CookieView = root.findViewById(R.id.heroShape)
        val title: TextView = root.findViewById(R.id.heroTitle)
        val text: TextView = root.findViewById(R.id.heroText)
        val updateAll: MaterialButton = root.findViewById(R.id.updateAll)
        val checkNow: MaterialButton = root.findViewById(R.id.checkNow)
    }

    private class Card(val root: View) {
        val shape: CookieView = root.findViewById(R.id.shape)
        val title: TextView = root.findViewById(R.id.title)
        val chip: TextView = root.findViewById(R.id.chip)
        val status: TextView = root.findViewById(R.id.status)
        val summary: TextView = root.findViewById(R.id.summary)
        val error: TextView = root.findViewById(R.id.error)
        val progress: LinearProgressIndicator = root.findViewById(R.id.progress)
        val actions: View = root.findViewById(R.id.actions)
        val primary: MaterialButton = root.findViewById(R.id.primary)
        val notes: MaterialButton = root.findViewById(R.id.notes)
        val uninstall: MaterialButton = root.findViewById(R.id.uninstall)
        val page: MaterialButton = root.findViewById(R.id.page)
        val body: View = root.findViewById(R.id.body)
        val remove: MaterialButton = root.findViewById(R.id.remove)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val look = getSharedPreferences("look", Context.MODE_PRIVATE)
        AppCompatDelegate.setDefaultNightMode(look.getInt("night", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM))
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        model = LoaderModel.get(this, Catalog.Tier.LEGACY)
        swipe = findViewById(R.id.swipe)
        content = findViewById(R.id.content)
        swipe.setOnRefreshListener { model.refresh() }
        findViewById<View>(R.id.look).setOnClickListener { chooseTheme(look) }

        val inflater = LayoutInflater.from(this)
        hero = Hero(inflater.inflate(R.layout.item_hero, content, false)).also { content.addView(it.root) }
        hero.shape.setColors(color(androidx.appcompat.R.attr.colorPrimary), color(M.attr.colorOnPrimary))
        hero.shape.setActive(true)
        hero.shape.setOnClickListener { hero.shape.poke() }
        hero.updateAll.setOnClickListener { model.updateAll() }
        hero.checkNow.setOnClickListener { model.refresh() }

        buildList()
        bind()
    }

    private var builtVersion = -1
    private var addCard: View? = null

    /** (Re)builds the cards below the header: once at the start, and again when an app is added or removed. */
    private fun buildList() {
        builtVersion = model.listVersion()
        while (content.childCount > 2) content.removeViewAt(2)
        cards.clear()
        val inflater = LayoutInflater.from(this)
        var lastGroup = ""
        for (s in model.states()) {
            if (s.def.group != lastGroup) {
                lastGroup = s.def.group
                content.addView(groupHeader(lastGroup))
            }
            val card = Card(inflater.inflate(R.layout.item_app, content, false))
            card.shape.setIcon(iconFor(s.def.icon))
            content.addView(card.root)
            cards[s.def.key] = card
        }
        val add = inflater.inflate(R.layout.item_add, content, false)
        addCard = add
        val shape = add.findViewById<CookieView>(R.id.addShape)
        shape.setColors(color(M.attr.colorTertiaryContainer), color(M.attr.colorOnTertiaryContainer))
        shape.setIcon(com.rigatoni534.pastaloader.core.R.drawable.ms_add)
        shape.setActive(true)
        val text = add.findViewById<android.widget.EditText>(R.id.addText)
        val go = { if (text.text.isNotBlank()) model.addRepo(text.text.toString()) }
        add.findViewById<View>(R.id.addButton).setOnClickListener { go() }
        text.setOnEditorActionListener { _, _, _ -> go(); true }
        content.addView(add)
    }

    override fun onStart() {
        super.onStart()
        model.addListener(this)
        if (first) { first = false; model.refresh() } else model.rescan()
    }

    override fun onStop() {
        model.removeListener(this)
        super.onStop()
    }

    private fun color(attr: Int) = MaterialColors.getColor(content, attr)

    private fun iconFor(name: String): Int = when (name) {
        "ms_chat_bubble" -> com.rigatoni534.pastaloader.core.R.drawable.ms_chat_bubble
        "ms_keyboard" -> com.rigatoni534.pastaloader.core.R.drawable.ms_keyboard
        "ms_science_fill" -> com.rigatoni534.pastaloader.core.R.drawable.ms_science_fill
        else -> com.rigatoni534.pastaloader.core.R.drawable.ms_download
    }

    private fun groupHeader(name: String): View = TextView(this).apply {
        text = name
        androidx.core.widget.TextViewCompat.setTextAppearance(this, M.style.TextAppearance_Material3_TitleMedium)
        setTextColor(color(androidx.appcompat.R.attr.colorPrimary))
        setPadding(dp(8), dp(12), 0, dp(10))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ---------------------------------------------------------------- model events

    override fun onChanged() = bind()

    override fun onMessage(message: String) {
        Snackbar.make(swipe, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onNeedInstallPermission(settings: Intent) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Allow installing apps")
            .setMessage("Android needs you to allow PastaLoader to install apps. Turn on “Allow from this source”, then come back and tap again.")
            .setPositiveButton("Open settings") { _, _ -> runCatching { startActivity(settings) } }
            .setNegativeButton("Not now", null)
            .show()
    }

    // ---------------------------------------------------------------- drawing

    private fun bind() {
        if (builtVersion != model.listVersion()) buildList()
        addCard?.let { a ->
            val adding = model.adding()
            a.findViewById<TextView>(R.id.addStatus).apply { visibility = if (adding != null) View.VISIBLE else View.GONE; text = adding }
            a.findViewById<View>(R.id.addProgress).visibility = if (adding != null) View.VISIBLE else View.GONE
            a.findViewById<View>(R.id.addButton).isEnabled = adding == null
            a.findViewById<View>(R.id.addText).isEnabled = adding == null
        }
        swipe.isRefreshing = model.refreshing()
        val updates = model.updatesAvailable()
        val checking = model.refreshing()
        hero.title.text = when {
            checking -> "Checking…"
            updates > 0 -> if (updates == 1) "1 update ready" else "$updates updates ready"
            else -> "All up to date"
        }
        hero.text.text = if (updates > 0) "Update everything in one go." else "Pull down to look again."
        hero.updateAll.visibility = if (updates > 0) View.VISIBLE else View.GONE
        hero.checkNow.isEnabled = !checking
        for (s in model.states()) bindCard(cards.getValue(s.def.key), s)
    }

    private fun bindCard(c: Card, s: AppState) {
        val kind = s.kind()
        val unsupported = kind == AppState.Kind.UNSUPPORTED
        val hasUpdate = kind == AppState.Kind.UPDATE
        val downloading = s.phase == AppState.Phase.DOWNLOADING
        val busy = downloading || s.phase == AppState.Phase.INSTALLING
        val active = hasUpdate || busy

        c.shape.setColors(color(if (active) androidx.appcompat.R.attr.colorPrimary else M.attr.colorPrimaryContainer), color(if (active) M.attr.colorOnPrimary else M.attr.colorOnPrimaryContainer))
        c.shape.setActive(active)
        c.shape.setSpinning(busy)
        c.title.text = s.def.title
        c.chip.visibility = if (s.def.channel != null) View.VISIBLE else View.GONE
        c.chip.text = s.def.channel
        c.summary.text = s.def.summary
        c.body.alpha = if (unsupported) 0.6f else 1f
        c.status.text = when {
            s.phase == AppState.Phase.CHECKING && !s.installed() && s.latest == null -> "Checking…"
            downloading -> if (s.progress >= 0f) "Downloading ${(s.progress * 100).toInt()}%" else "Downloading…"
            s.phase == AppState.Phase.INSTALLING -> "Installing…"
            unsupported -> s.needsText()
            kind == AppState.Kind.NOT_INSTALLED -> s.latest?.let { "Version ${it.version}" } ?: if (s.error != null) "Couldn't check" else "Checking…"
            hasUpdate -> "${s.installedVersion} → ${s.latest?.version}"
            kind == AppState.Kind.UP_TO_DATE -> "Up to date · ${s.installedVersion}"
            else -> "Installed · ${s.installedVersion} · couldn't check"
        }
        val errorText = if (!busy && !unsupported) s.error else null
        c.error.visibility = if (errorText != null) View.VISIBLE else View.GONE
        c.error.text = errorText

        if (busy) {
            c.progress.visibility = View.VISIBLE
            if (downloading && s.progress >= 0f) {
                c.progress.isIndeterminate = false
                c.progress.setProgressCompat((s.progress * 100).toInt(), true)
            } else if (!c.progress.isIndeterminate) {
                c.progress.visibility = View.INVISIBLE
                c.progress.isIndeterminate = true
                c.progress.visibility = View.VISIBLE
            }
        } else {
            c.progress.visibility = View.GONE
        }

        c.actions.visibility = if (unsupported) View.GONE else View.VISIBLE
        val canInstall = (hasUpdate || kind == AppState.Kind.NOT_INSTALLED) && s.latest != null
        val open = model.openIntent(s)
        c.primary.visibility = if (busy) View.GONE else View.VISIBLE
        when {
            hasUpdate || kind == AppState.Kind.NOT_INSTALLED -> {
                c.primary.text = if (hasUpdate) "Update" else "Install"
                c.primary.setIconResource(com.rigatoni534.pastaloader.core.R.drawable.ms_download)
                c.primary.isEnabled = canInstall
                c.primary.setOnClickListener { model.install(s) }
            }
            kind == AppState.Kind.UNKNOWN -> {
                c.primary.text = "Open page"
                c.primary.icon = null
                c.primary.isEnabled = true
                c.primary.setOnClickListener { view(s.def.pageUrl) }
            }
            open != null -> {
                c.primary.text = "Open"
                c.primary.icon = null
                c.primary.isEnabled = true
                c.primary.setOnClickListener { start(open) }
            }
            else -> {
                c.primary.text = "Installed"
                c.primary.icon = null
                c.primary.isEnabled = false
            }
        }
        val notes = s.latest?.notes ?: ""
        c.notes.visibility = if (notes.isNotBlank() && !busy) View.VISIBLE else View.GONE
        c.notes.setOnClickListener { showNotes(s) }
        c.remove.visibility = if (s.def.custom && !busy) View.VISIBLE else View.GONE
        c.remove.setOnClickListener { model.removeCustom(s) }
        c.uninstall.visibility = if (s.installed() && !busy) View.VISIBLE else View.GONE
        c.uninstall.setOnClickListener { start(model.uninstallIntent(s)) }
        c.page.setOnClickListener { view(s.latest?.pageUrl ?: s.def.pageUrl) }
    }

    private fun showNotes(s: AppState) {
        val text = (s.latest?.notes ?: "").lines()
            .map { it.trim().trimStart('#').trim().removePrefix("- ").removePrefix("* ").replace("**", "") }
            .filter { it.isNotBlank() }.joinToString("\n").ifBlank { "No release notes." }
        MaterialAlertDialogBuilder(this).setTitle("${s.def.title} ${s.latest?.version ?: ""}").setMessage(text)
            .setPositiveButton("Close", null).show()
    }

    private fun chooseTheme(look: android.content.SharedPreferences) {
        val modes = intArrayOf(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES)
        val current = modes.indexOf(look.getInt("night", modes[0])).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this).setTitle("Theme")
            .setSingleChoiceItems(arrayOf("System", "Light", "Dark"), current) { d, which ->
                look.edit().putInt("night", modes[which]).apply()
                d.dismiss()
                AppCompatDelegate.setDefaultNightMode(modes[which])
            }.show()
    }

    private fun start(i: Intent) { runCatching { startActivity(i) } }
    private fun view(url: String?) { if (url != null) start(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
