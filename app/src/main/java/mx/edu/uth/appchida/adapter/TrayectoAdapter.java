package mx.edu.uth.appchida.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import mx.edu.uth.appchida.R;
import mx.edu.uth.appchida.dto.Trayecto;

public class TrayectoAdapter extends RecyclerView.Adapter<TrayectoAdapter.TrayectoViewHolder> {

    public interface OnTrayectoClickListener {
        void onTrayectoClick(Trayecto trayecto);
    }

    private final List<Trayecto> trayectos;
    private final OnTrayectoClickListener listener;

    public TrayectoAdapter(List<Trayecto> trayectos, OnTrayectoClickListener listener) {
        this.trayectos = trayectos;
        this.listener = listener;
    }

    static class TrayectoViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre;
        TextView tvDetalle;

        TrayectoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombreTrayecto);
            tvDetalle = itemView.findViewById(R.id.tvDetalleTrayecto);
        }
    }

    @NonNull
    @Override
    public TrayectoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trayecto, parent, false);
        return new TrayectoViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull TrayectoViewHolder holder, int position) {
        Trayecto trayecto = trayectos.get(position);
        holder.tvNombre.setText(trayecto.getNombre());

        String fecha = trayecto.getFechaCreacion() != null ? trayecto.getFechaCreacion() : "";
        holder.tvDetalle.setText(holder.itemView.getContext().getString(
                R.string.detalle_trayecto, trayecto.getPuntos(), fecha));

        holder.itemView.setOnClickListener(view -> listener.onTrayectoClick(trayecto));
    }

    @Override
    public int getItemCount() {
        return trayectos.size();
    }
}
