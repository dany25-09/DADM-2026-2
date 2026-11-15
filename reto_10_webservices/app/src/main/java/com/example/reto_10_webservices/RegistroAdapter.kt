package com.example.reto10

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.reto10.databinding.ItemRegistroBinding

/** Pinta la lista de registros en el RecyclerView. */
class RegistroAdapter(
    private var items: List<Registro>,
    private val onClick: (Registro) -> Unit
) : RecyclerView.Adapter<RegistroAdapter.VH>() {

    inner class VH(val b: ItemRegistroBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemRegistroBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = items[position]
        holder.b.tvTitulo.text = r.titulo
        holder.b.tvSubtitulo.text = r.subtitulo
        holder.b.tvSubtitulo.visibility = if (r.subtitulo.isBlank()) View.GONE else View.VISIBLE
        holder.b.root.setOnClickListener { onClick(r) }
    }

    fun actualizar(nuevos: List<Registro>) {
        items = nuevos
        notifyDataSetChanged()
    }
}