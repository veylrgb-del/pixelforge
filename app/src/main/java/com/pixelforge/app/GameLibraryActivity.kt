package com.pixelforge.app

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.pixelforge.app.games.GameEntry
import com.pixelforge.app.games.GameRepository

class GameLibraryActivity : AppCompatActivity() {

    private lateinit var listGames: ListView
    private var games: List<GameEntry> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game_library)
        listGames = findViewById(R.id.listGames)
        findViewById<Button>(R.id.btnDetect).setOnClickListener { showInstalledPicker() }
        findViewById<Button>(R.id.btnManual).setOnClickListener { showManualAdd() }
        listGames.setOnItemClickListener { _, _, position, _ -> showActions(games[position]) }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        games = GameRepository.loadAll(this)
        val labels = games.map { g ->
            val star = if (g.favorite) "★ " else ""
            val src = if (g.manual) " | manual" else ""
            "$star${g.label}\n${g.packageName} | profil: ${g.profile}$src"
        }
        listGames.adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(0xFF39FF14.toInt())
                return v
            }
        }
    }

    private fun showActions(g: GameEntry) {
        val options = arrayOf(
            "Launch",
            if (g.favorite) "Hapus dari favorit" else "Jadikan favorit",
            "Ganti profil",
            "Hapus dari daftar"
        )
        AlertDialog.Builder(this)
            .setTitle(g.label)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> if (!GameRepository.launch(this, g.packageName)) toast("Game tidak bisa dibuka")
                    1 -> {
                        GameRepository.update(this, g.packageName) { it.copy(favorite = !it.favorite) }
                        refresh()
                    }
                    2 -> showProfilePicker(g)
                    3 -> {
                        GameRepository.remove(this, g.packageName)
                        refresh()
                    }
                }
            }
            .show()
    }

    private fun showProfilePicker(g: GameEntry) {
        val profiles = GameRepository.PROFILES.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Pilih profil")
            .setItems(profiles) { _, which ->
                GameRepository.update(this, g.packageName) { it.copy(profile = profiles[which]) }
                refresh()
            }
            .show()
    }

    private fun showInstalledPicker() {
        val apps = GameRepository.installedLaunchable(this)
        if (apps.isEmpty()) {
            toast("Tidak ada aplikasi terpasang yang terbaca")
            return
        }
        val labels = apps.map { it.second }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Tambah dari terpasang")
            .setItems(labels) { _, which ->
                val (pkg, label) = apps[which]
                if (GameRepository.add(this, pkg, label, manual = false)) {
                    toast("Ditambahkan: $label")
                    refresh()
                } else {
                    toast("Sudah ada di daftar")
                }
            }
            .show()
    }

    private fun showManualAdd() {
        val input = EditText(this).apply {
            hint = "contoh: com.mojang.minecraftpe"
            inputType = InputType.TYPE_CLASS_TEXT
        }
        AlertDialog.Builder(this)
            .setTitle("Tambah manual (nama paket)")
            .setView(input)
            .setPositiveButton("Tambah") { _, _ ->
                val pkg = input.text.toString().trim()
                val label = if (pkg.isEmpty()) null else GameRepository.labelOf(this, pkg)
                when {
                    pkg.isEmpty() -> toast("Nama paket kosong")
                    label == null -> toast("Paket tidak terpasang")
                    GameRepository.add(this, pkg, label, manual = true) -> {
                        toast("Ditambahkan: $label")
                        refresh()
                    }
                    else -> toast("Sudah ada di daftar")
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
