package com.example.apppruebacuatro

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.sql.Date
import java.text.SimpleDateFormat
import java.util.Locale

class Record : AppCompatActivity() {
    private lateinit var dbHelper: HistoryDbHelper
    private lateinit var adapter: HistoryAdapter
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        setContentView(R.layout.activity_record)

        dbHelper = HistoryDbHelper(this)
        emptyView = findViewById(R.id.emptyView)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)

        findViewById<View>(R.id.backButton).setOnClickListener {
            navigateToMainActivity()
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        loadHistoryItems()
    }

    private fun navigateToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }

    private fun loadHistoryItems() {
        val historyItems = dbHelper.getAllHistoryItems()

        if (historyItems.isEmpty()) {
            showEmptyView()
        } else {
            showHistoryList(historyItems)
        }
    }

    private fun showEmptyView() {
        findViewById<RecyclerView>(R.id.recyclerView).visibility = View.GONE
        emptyView.visibility = View.VISIBLE
    }

    private fun showHistoryList(items: List<HistoryItem>) {
        emptyView.visibility = View.GONE
        adapter = HistoryAdapter(items) { item ->
            openHistoryItemDetails(item)
        }
        findViewById<RecyclerView>(R.id.recyclerView).apply {
            visibility = View.VISIBLE
            adapter = this@Record.adapter
        }
    }

    private fun openHistoryItemDetails(item: HistoryItem) {
        Intent(this, HistoryDetailActivity::class.java).apply {
            putExtra("IMAGE_URI", item.imagePath)
            putExtra("DISTANCE", item.distance)
            putExtra("REAL_WIDTH", item.realWidth)
            putExtra("REAL_HEIGHT", item.realHeight)
            putExtra("AREA", item.area)
            putExtra("IS_CIRCLE", item.isCircle)
            putExtra("IS_PERFECT_CIRCLE", item.isPerfectCircle)
            putExtra("DIAMETER", item.diameter)
            putExtra("RADIUS", item.radius)
            putExtra("TIMESTAMP", SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(Date(item.timestamp)))
        }.also { startActivity(it) }
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}