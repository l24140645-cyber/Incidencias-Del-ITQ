package com.itq.itqinsidencias.adapter;

import android.content.Context;
import android.graphics.Color;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.itq.itqinsidencias.R;
import com.itq.itqinsidencias.databinding.ItemIncidenciaBinding;
import com.itq.itqinsidencias.model.Incidencia;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class IncidenciaAdapter extends RecyclerView.Adapter<IncidenciaAdapter.IncidenciaViewHolder> {

    private final Context context;
    private final List<Incidencia> incidenciaList;
    private final OnIncidenciaClickListener listener;

    public interface OnIncidenciaClickListener {
        void onIncidenciaClick(Incidencia incidencia);
    }

    public IncidenciaAdapter(Context context, List<Incidencia> incidenciaList, OnIncidenciaClickListener listener) {
        this.context = context;
        this.incidenciaList = incidenciaList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public IncidenciaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemIncidenciaBinding binding = ItemIncidenciaBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new IncidenciaViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull IncidenciaViewHolder holder, int position) {
        Incidencia incidencia = incidenciaList.get(position);
        holder.bind(incidencia, context, listener);
    }

    @Override
    public int getItemCount() {
        return incidenciaList.size();
    }

    public static void cargarImagen(Context context, String fotoSource, ImageView imageView) {
        if (fotoSource == null || fotoSource.isEmpty()) {
            imageView.setImageResource(R.drawable.ic_launcher_background);
            return;
        }

        if (fotoSource.startsWith("data:image") || fotoSource.length() > 500) {
            try {
                String pureBase64 = fotoSource.contains(",") ? fotoSource.substring(fotoSource.indexOf(",") + 1) : fotoSource;
                byte[] decodedBytes = Base64.decode(pureBase64, Base64.DEFAULT);
                Glide.with(context)
                        .load(decodedBytes)
                        .centerCrop()
                        .placeholder(R.drawable.ic_launcher_background)
                        .into(imageView);
            } catch (Exception e) {
                imageView.setImageResource(R.drawable.ic_launcher_background);
            }
        } else {
            Glide.with(context)
                    .load(fotoSource)
                    .centerCrop()
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(imageView);
        }
    }

    static class IncidenciaViewHolder extends RecyclerView.ViewHolder {
        private final ItemIncidenciaBinding binding;

        public IncidenciaViewHolder(@NonNull ItemIncidenciaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Incidencia incidencia, Context context, OnIncidenciaClickListener listener) {
            binding.tvTituloIncidencia.setText(incidencia.getTitulo());
            binding.tvEdificioIncidencia.setText("Edificio: " + incidencia.getEdificio());

            // Formato de fecha
            String fechaStr = "Fecha desconocida";
            if (incidencia.getTimestamp() > 0) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                fechaStr = sdf.format(new Date(incidencia.getTimestamp()));
            }
            binding.tvFechaIncidencia.setText(fechaStr);

            // Estatus
            String estatus = incidencia.getEstatus() != null ? incidencia.getEstatus() : "Pendiente";
            binding.chipEstatus.setText(estatus);

            int colorEstatus = Color.parseColor("#E65100"); // Pendiente naranja por defecto
            if ("En proceso".equalsIgnoreCase(estatus)) {
                colorEstatus = Color.parseColor("#0277BD"); // Azul
            } else if ("Resuelto".equalsIgnoreCase(estatus)) {
                colorEstatus = Color.parseColor("#2E7D32"); // Verde
            }
            binding.chipEstatus.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(colorEstatus));

            // Prioridad
            String prioridad = incidencia.getPrioridad() != null ? incidencia.getPrioridad() : "Media";
            binding.tvPrioridad.setText("Prioridad: " + prioridad);

            // Imagen miniatura
            if (incidencia.getFotos() != null && !incidencia.getFotos().isEmpty()) {
                cargarImagen(context, incidencia.getFotos().get(0), binding.ivIncidenciaMini);
            } else {
                binding.ivIncidenciaMini.setImageResource(R.drawable.ic_launcher_background);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onIncidenciaClick(incidencia);
                }
            });
        }
    }
}
