package com.itq.itqinsidencias;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itq.itqinsidencias.databinding.ActivityLoginBinding;
import com.itq.itqinsidencias.model.Usuario;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Verificar si el usuario ya inició sesión previamente
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            verificarRolYRedirigir(currentUser.getUid());
            return;
        }

        binding.btnLogin.setOnClickListener(v -> intentarIniciarSesion());
        binding.tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void intentarIniciarSesion() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";

        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        if (TextUtils.isEmpty(email)) {
            binding.tilEmail.setError(getString(R.string.error_campo_requerido));
            binding.etEmail.requestFocus();
            return;
        }

        // Validación estricta del dominio @itq.edu.mx
        if (!email.toLowerCase().endsWith("@itq.edu.mx")) {
            binding.tilEmail.setError("El correo debe finalizar con @itq.edu.mx");
            binding.etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            binding.tilPassword.setError(getString(R.string.error_campo_requerido));
            binding.etPassword.requestFocus();
            return;
        }

        mostrarCargando(true);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                        verificarRolYRedirigir(mAuth.getCurrentUser().getUid());
                    } else {
                        mostrarCargando(false);
                        String errorMsg = task.getException() != null ? task.getException().getMessage() : "Error de autenticación";
                        Toast.makeText(LoginActivity.this, "Error: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void verificarRolYRedirigir(String uid) {
        mostrarCargando(true);
        db.collection("usuarios").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    mostrarCargando(false);
                    if (documentSnapshot.exists()) {
                        Usuario usuario = documentSnapshot.toObject(Usuario.class);
                        String rol = usuario != null && usuario.getRol() != null ? usuario.getRol() : "alumno";
                        String nombre = usuario != null && usuario.getNombre() != null ? usuario.getNombre() : "Usuario";

                        irAMainActivity(nombre, usuario != null ? usuario.getCorreo() : "", rol);
                    } else {
                        irAMainActivity("Usuario", mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getEmail() : "", "alumno");
                    }
                })
                .addOnFailureListener(e -> {
                    mostrarCargando(false);
                    Toast.makeText(LoginActivity.this, "Error al obtener perfil: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    irAMainActivity("Usuario", "", "alumno");
                });
    }

    private void irAMainActivity(String nombre, String correo, String rol) {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.putExtra("EXTRA_NOMBRE", nombre);
        intent.putExtra("EXTRA_CORREO", correo);
        intent.putExtra("EXTRA_ROL", rol);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void mostrarCargando(boolean cargando) {
        binding.progressBar.setVisibility(cargando ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!cargando);
        binding.tvRegister.setEnabled(!cargando);
    }
}
