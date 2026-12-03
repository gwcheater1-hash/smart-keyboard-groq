package com.smartkeyboard.groq.clipboard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.smartkeyboard.groq.R

class ClipboardHistoryAdapter(
    private val items: MutableList<String>,
    private val onPaste: (String) -> Unit,
    private val onCopy: (String) -> Unit,
    private val onDelete: (String) -> Unit
) : RecyclerView.Adapter<ClipboardHistoryAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val text: TextView = itemView.findViewById(R.id.itemClipText)
        val paste: Button = itemView.findViewById(R.id.itemBtnPaste)
        val copy: Button = itemView.findViewById(R.id.itemBtnCopy)
        val delete: Button = itemView.findViewById(R.id.itemBtnDelete)
    }

    fun submit(list: List<String>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_clipboard, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val value = items[position]
        holder.text.text = value
        holder.itemView.setOnClickListener { onPaste(value) }
        holder.paste.setOnClickListener { onPaste(value) }
        holder.copy.setOnClickListener { onCopy(value) }
        holder.delete.setOnClickListener { onDelete(value) }
    }

    override fun getItemCount(): Int = items.size
}
