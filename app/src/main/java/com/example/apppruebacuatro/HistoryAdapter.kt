package com.example.apppruebacuatro

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.text.SimpleDateFormat
import java.util.*

class HistoryAdapter(
    private val items: List<HistoryItem>,
    private val onClick: (HistoryItem) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imageView: ImageView = view.findViewById(R.id.historyImage)
        val distanceText: TextView = view.findViewById(R.id.distanceText)
        val dateText: TextView = view.findViewById(R.id.dateText)
        val sizeText: TextView = view.findViewById(R.id.sizeText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        // Cargar imagen
        Glide.with(context)
            .load(item.imagePath)
            .placeholder(R.drawable.ic_placeholder)
            .error(R.drawable.ic_error)
            .into(holder.imageView)

        // Configurar textos
        holder.distanceText.text = context.getString(R.string.distance_format, item.distance)

        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        holder.dateText.text = dateFormat.format(Date(item.timestamp))

        item.realWidth?.let { width ->
            item.realHeight?.let { height ->
                holder.sizeText.text = context.getString(
                    R.string.size_format,
                    "%.2f".format(width),
                    "%.2f".format(height)
                )
            }
        }

        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = items.size
}