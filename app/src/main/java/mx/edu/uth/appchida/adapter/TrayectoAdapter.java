package mx.edu.uth.appchida.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import mx.edu.uth.appchida.R;
import mx.edu.uth.appchida.dto.Trayecto;

public class TrayectoAdapter extends RecyclerView.Adapter<TrayectoAdapter.TrayectoViewHolder> {

    public interface OnTrayectoActionListener {
        void onSeleccionar(Trayecto trayecto);
        void onRenombrar(Trayecto trayecto);
        void onEliminar(Trayecto trayecto);
    }

    private List<Trayecto> trayectos;
    private final OnTrayectoActionListener listener;

    public TrayectoAdapter(List<Trayecto> trayectos, OnTrayectoActionListener listener) {
        this.trayectos = trayectos;
        this.listener = listener;
    }

    public void actualizarLista(List<Trayecto> nuevaLista) {
        this.trayectos = nuevaLista;
        notifyDataSetChanged();
    }

    static class TrayectoViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre;
        TextView tvFecha;
        TextView tvPuntos;
        ImageButton btnOpciones;

        TrayectoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombreTrayecto);
            tvFecha = itemView.findViewById(R.id.tvFechaTrayecto);
            tvPuntos = itemView.findViewById(R.id.tvPuntosTrayecto);
            btnOpciones = itemView.findViewById(R.id.btnOpcionesTrayecto);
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
        holder.tvFecha.setText(formatearFecha(holder.itemView.getContext(), trayecto.getFechaCreacion()));
        holder.tvPuntos.setText(holder.itemView.getContext().getString(
                R.string.puntos_gps, trayecto.getPuntos()));

        holder.itemView.setOnClickListener(view -> {
            if (listener != null) {
                listener.onSeleccionar(trayecto);
            }
        });

        holder.btnOpciones.setOnClickListener(view -> {
            PopupMenu popup = new PopupMenu(view.getContext(), holder.btnOpciones);
            popup.getMenu().add(0, 1, 0, R.string.renombrar_trayecto);
            popup.getMenu().add(0, 2, 1, R.string.eliminar_trayecto);
            popup.setOnMenuItemClickListener(menuItem -> {
                if (listener != null) {
                    if (menuItem.getItemId() == 1) {
                        listener.onRenombrar(trayecto);
                    } else if (menuItem.getItemId() == 2) {
                        listener.onEliminar(trayecto);
                    }
                }
                return true;
            });
            popup.show();
        });
    }

    @Override
    public int getItemCount() {
        return trayectos != null ? trayectos.size() : 0;
    }

    private String formatearFecha(android.content.Context context, String fechaOriginal) {
        if (fechaOriginal == null || fechaOriginal.isEmpty()) {
            return context.getString(R.string.sin_fecha);
        }
        try {
            SimpleDateFormat entrada = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            SimpleDateFormat salida = new SimpleDateFormat("dd MMM yyyy • hh:mm a", new Locale("es", "MX"));
            Date fecha = entrada.parse(fechaOriginal);
            return fecha != null ? salida.format(fecha) : fechaOriginal;
        } catch (Exception e) {
            return fechaOriginal;
        }
    }
}
