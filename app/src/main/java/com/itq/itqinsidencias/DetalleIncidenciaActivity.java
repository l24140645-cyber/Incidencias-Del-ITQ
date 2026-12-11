package com.itq.itqinsidencias;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.itq.itqinsidencias.adapter.IncidenciaAdapter;
import com.itq.itqinsidencias.databinding.ActivityDetalleIncidenciaBinding;
import com.itq.itqinsidencias.model.Incidencia;
import com.itq.itqinsidencias.model.Usuario;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DetalleIncidenciaActivity extends AppCompatActivity {

    private ActivityDetalleIncidenciaBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String incidenciaId;
    private Incidencia incidenciaActual;
    private String rolUsuario = "alumno";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetalleIncidenciaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        incidenciaId = getIntent().getStringExtra("EXTRA_INCIDENCIA_ID");
        if (incidenciaId == null || incidenciaId.isEmpty()) {
            Toast.makeText(this, "ID de incidencia inválido", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        verificarRolYCargarIncidencia();
    }

    private void verificarRolYCargarIncidencia() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            cargarIncidencia();
            return;
        }

        db.collection("usuarios").document(currentUser.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Usuario usuario = documentSnapshot.toObject(Usuario.class);
                        if (usuario != null && usuario.getRol() != null) {
                            rolUsuario = usuario.getRol();
                        }
                    }
                    cargarIncidencia();
                })
                .addOnFailureListener(e -> cargarIncidencia());
    }

    private void cargarIncidencia() {
        mostrarCargando(true);
        db.collection("incidencias").document(incidenciaId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    mostrarCargando(false);
                    if (documentSnapshot.exists()) {
                        incidenciaActual = documentSnapshot.toObject(Incidencia.class);
                        if (incidenciaActual != null) {
                            incidenciaActual.setId(documentSnapshot.getId());
                            mostrarDetallesIncidencia(incidenciaActual);
                        }
                    } else {
                        Toast.makeText(this, "La incidencia ya no existe", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    mostrarCargando(false);
                    Toast.makeText(this, "Error al cargar detalle: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void mostrarDetallesIncidencia(Incidencia inc) {
        binding.tvDetalleTitulo.setText(inc.getTitulo());
        binding.tvDetalleEdificio.setText("Edificio: " + inc.getEdificio());

        String fechaStr = "Fecha desconocida";
        if (inc.getTimestamp() > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            fechaStr = sdf.format(new Date(inc.getTimestamp()));
        }
        binding.tvDetalleFecha.setText("Fecha: " + fechaStr);
        binding.tvDetalleDescripcion.setText(inc.getDescripcion());

        // Estatus chip
        String estatus = inc.getEstatus() != null ? inc.getEstatus() : "Pendiente";
        binding.chipDetalleEstatus.setText(estatus);
        actualizarColorChipEstatus(estatus);

        // Ubicación
        GeoPoint gp = inc.getUbicacion();
        if (gp != null) {
            binding.tvDetalleUbicacion.setText(String.format(Locale.getDefault(), "Lat: %.6f, Lng: %.6f", gp.getLatitude(), gp.getLongitude()));
        } else {
            binding.tvDetalleUbicacion.setText("Ubicación no disponible");
        }

        // Fotos
        binding.layoutDetalleFotos.removeAllViews();
        if (inc.getFotos() != null) {
            for (String fotoUrl : inc.getFotos()) {
                ImageView iv = new ImageView(this);
                int sizeInPx = (int) (100 * getResources().getDisplayMetrics().density);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizeInPx, sizeInPx);
                params.setMargins(0, 0, 16, 0);
                iv.setLayoutParams(params);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);

                IncidenciaAdapter.cargarImagen(this, fotoUrl, iv);

                binding.layoutDetalleFotos.addView(iv);
            }
        }

        // Panel Admin (Cambiar Estatus y Borrar Incidencia)
        if ("admin".equalsIgnoreCase(rolUsuario)) {
            binding.layoutAdminPanel.setVisibility(View.VISIBLE);
            if ("Pendiente".equalsIgnoreCase(estatus)) {
                binding.rbPendiente.setChecked(true);
            } else if ("En proceso".equalsIgnoreCase(estatus)) {
                binding.rbEnProceso.setChecked(true);
            } else if ("Resuelto".equalsIgnoreCase(estatus)) {
                binding.rbResuelto.setChecked(true);
            }

            binding.btnActualizarEstatus.setOnClickListener(v -> guardarNuevoEstatus());
            binding.btnBorrarIncidencia.setOnClickListener(v -> confirmarYEliminarIncidencia());
        } else {
            binding.layoutAdminPanel.setVisibility(View.GONE);
        }
    }

    private void actualizarColorChipEstatus(String estatus) {
        int colorEstatus = Color.parseColor("#E65100");
        if ("En proceso".equalsIgnoreCase(estatus)) {
            colorEstatus = Color.parseColor("#0277BD");
        } else if ("Resuelto".equalsIgnoreCase(estatus)) {
            colorEstatus = Color.parseColor("#2E7D32");
        }
        binding.chipDetalleEstatus.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(colorEstatus));
    }

    private void guardarNuevoEstatus() {
        String nuevoEstatus = "Pendiente";
        int checkedId = binding.radioGroupEstatus.getCheckedRadioButtonId();
        if (checkedId == R.id.rbPendiente) {
            nuevoEstatus = "Pendiente";
        } else if (checkedId == R.id.rbEnProceso) {
            nuevoEstatus = "En proceso";
        } else if (checkedId == R.id.rbResuelto) {
            nuevoEstatus = "Resuelto";
        }

        final String finalEstatus = nuevoEstatus;

        mostrarCargando(true);
        db.collection("incidencias").document(incidenciaId)
                .update("estatus", finalEstatus)
                .addOnSuccessListener(aVoid -> {
                    mostrarCargando(false);
                    Toast.makeText(this, "Estatus actualizado correctamente", Toast.LENGTH_SHORT).show();
                    if (incidenciaActual != null) {
                        incidenciaActual.setEstatus(finalEstatus);
                    }
                    binding.chipDetalleEstatus.setText(finalEstatus);
                    actualizarColorChipEstatus(finalEstatus);
                })
                .addOnFailureListener(e -> {
                    mostrarCargando(false);
                    Toast.makeText(this, "Error al actualizar estatus: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void confirmarYEliminarIncidencia() {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar Incidencia")
                .setMessage("¿Estás seguro de que deseas borrar permanentemente esta incidencia? Esta acción no se puede deshacer.")
                .setPositiveButton("Eliminar", (dialog, which) -> eliminarIncidenciaEnFirestore())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarIncidenciaEnFirestore() {
        mostrarCargando(true);
        db.collection("incidencias").document(incidenciaId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    mostrarCargando(false);
                    Toast.makeText(this, "Incidencia eliminada correctamente", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    mostrarCargando(false);
                    Toast.makeText(this, "Error al eliminar incidencia: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void mostrarCargando(boolean cargando) {
        binding.progressBar.setVisibility(cargando ? View.VISIBLE : View.GONE);
    }
}
