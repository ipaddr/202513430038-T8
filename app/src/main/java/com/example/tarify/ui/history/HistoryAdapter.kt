package com.example.tarify.ui.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tarify.R
import com.example.tarify.database.RideHistory

class HistoryAdapter(private val list: List<RideHistory>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val date: TextView = view.findViewById(R.id.text_date)
        val route: TextView = view.findViewById(R.id.text_route)
        val info: TextView = view.findViewById(R.id.text_info)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.history_item, parent, false)
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]

        holder.date.text = item.date
        holder.route.text = "${item.origin} → ${item.destination}"
        holder.info.text = "${item.vehicleType} · ${item.distanceKm} km · Rp ${item.price}"
    }

    override fun getItemCount() = list.size
}
