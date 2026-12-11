package com.itq.itqinsidencias;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.itq.itqinsidencias.adapter.IncidenciaAdapter;
import com.itq.itqinsidencias.databinding.ActivityMainBinding;
import com.itq.itqinsidencias.model.Incidencia;
import com.itq.itqinsidencias.model.Usuario;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private IncidenciaAdapter adapter;
    private final List<Incidencia> incidenciaList = new ArrayList<>();
    private final List<Incidencia> incidenciaListFull = new ArrayList<>(); // Lista completa global
    private String rolUsuario = "alumno";
    private String currentUid = "";
    private ListenerRegistration incendiasListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            irALogin();
            return;
        }
        currentUid = currentUser.getUid();

        setupToolbarAndListeners();
        setupRecyclerView();

        cargarPerfilYIncidencias(currentUser);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (mAuth.getCurrentUser() != null) {
            escucharIncidenciasEnTiempoReal();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        detenerEscuchadorTiempoReal();
    }

    private void setupToolbarAndListeners() {
        setSupportActionBar(binding.toolbar);

        binding.fabNuevaIncidencia.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, NuevaIncidenciaActivity.class);
            startActivity(intent);
        });

        binding.btnAbrirMapa.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, MapaIncidenciasActivity.class);
            startActivity(intent);
        });

        // Filtros dinámicos
        binding.chipGroupFiltros.setOnCheckedChangeListener((group, checkedId) -> aplicarFiltroActual());
    }

    private void setupRecyclerView() {
        binding.recyclerViewIncidencias.setLayoutManager(new LinearLayoutManager(this));
        adapter = new IncidenciaAdapter(this, incidenciaList, incidencia -> {
            Intent intent = new Intent(MainActivity.this, DetalleIncidenciaActivity.class);
            intent.putExtra("EXTRA_INCIDENCIA_ID", incidencia.getId());
            startActivity(intent);
        });
        binding.recyclerViewIncidencias.setAdapter(adapter);
    }

    private void cargarPerfilYIncidencias(FirebaseUser currentUser) {
        db.collection("usuarios").document(currentUser.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Usuario usuario = documentSnapshot.toObject(Usuario.class);
                        if (usuario != null) {
                            String nombre = usuario.getNombre() != null ? usuario.getNombre() : "Usuario";
                            rolUsuario = usuario.getRol() != null ? usuario.getRol() : "alumno";
                            mostrarDatosUsuario(nombre, rolUsuario);
                        }
                    }
                    escucharIncidenciasEnTiempoReal();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al cargar perfil: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    escucharIncidenciasEnTiempoReal();
                });
    }

    private void mostrarDatosUsuario(String nombre, String rol) {
        binding.tvNombreUsuario.setText("Bienvenido: " + nombre);
        binding.chipRol.setText("Rol: " + rol.toUpperCase());

        if ("admin".equalsIgnoreCase(rol)) {
            // El administrador solo puede ver/gestionar/borrar incidencias, NO crear nuevas
            binding.fabNuevaIncidencia.setVisibility(View.GONE);
        } else {
            // El alumno SÍ puede crear incidencias
            binding.fabNuevaIncidencia.setVisibility(View.VISIBLE);
        }
    }

    private void escucharIncidenciasEnTiempoReal() {
        detenerEscuchadorTiempoReal();

        // Escucha TODAS las incidencias globales del campus en tiempo real
        com.google.firebase.firestore.Query query = db.collection("incidencias");

        incendiasListener = query.addSnapshotListener((value, error) -> {
            if (error != null) {
                Toast.makeText(this, "Error en tiempo real: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }

            if (value != null) {
                incidenciaListFull.clear();
                for (QueryDocumentSnapshot doc : value) {
                    Incidencia inc = doc.toObject(Incidencia.class);
                    inc.setId(doc.getId());
                    incidenciaListFull.add(inc);
                }
                aplicarFiltroActual();
            }
        });
    }

    private void detenerEscuchadorTiempoReal() {
        if (incendiasListener != null) {
            incendiasListener.remove();
            incendiasListener = null;
        }
    }

    private void aplicarFiltroActual() {
        int checkedId = binding.chipGroupFiltros.getCheckedChipId();
        incidenciaList.clear();

        if (checkedId == R.id.chipMisReportes) {
            // Filtrar solo las incidencias del usuario actual
            for (Incidencia inc : incidenciaListFull) {
                if (currentUid.equals(inc.getUsuario_id())) {
                    incidenciaList.add(inc);
                }
            }
        } else if (checkedId == R.id.chipPendiente) {
            for (Incidencia inc : incidenciaListFull) {
                if ("Pendiente".equalsIgnoreCase(inc.getEstatus())) {
                    incidenciaList.add(inc);
                }
            }
        } else if (checkedId == R.id.chipEnProceso) {
            for (Incidencia inc : incidenciaListFull) {
                if ("En proceso".equalsIgnoreCase(inc.getEstatus())) {
                    incidenciaList.add(inc);
                }
            }
        } else if (checkedId == R.id.chipResuelto) {
            for (Incidencia inc : incidenciaListFull) {
                if ("Resuelto".equalsIgnoreCase(inc.getEstatus())) {
                    incidenciaList.add(inc);
                }
            }
        } else {
            // Chip "Todas": muestra todas las incidencias de todos los teléfonos/usuarios
            incidenciaList.addAll(incidenciaListFull);
        }

        adapter.notifyDataSetChanged();
    }

    private void cerrarSesion() {
        mAuth.signOut();
        Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show();
        irALogin();
    }

    private void irALogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_cerrar_sesion) {
            cerrarSesion();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
