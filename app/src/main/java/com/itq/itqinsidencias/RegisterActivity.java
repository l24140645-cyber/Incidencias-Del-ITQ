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
import com.itq.itqinsidencias.databinding.ActivityRegisterBinding;
import com.itq.itqinsidencias.model.Usuario;

public class RegisterActivity extends AppCompatActivity {

    public static final String CLAVE_SECRETA_ADMIN = "ITQ2025"; // Clave secreta para alta de administradores

    private ActivityRegisterBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        setupTipoUsuarioSelector();

        binding.btnRegister.setOnClickListener(v -> registrarUsuario());
        binding.tvLogin.setOnClickListener(v -> finish());
    }

    private void setupTipoUsuarioSelector() {
        binding.rgTipoUsuario.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbAdmin) {
                binding.tilClaveAdmin.setVisibility(View.VISIBLE);
                binding.btnRegister.setText("Registrar Administrador");
            } else {
                binding.tilClaveAdmin.setVisibility(View.GONE);
                binding.btnRegister.setText("Registrar Alumno");
            }
        });
    }

    private void registrarUsuario() {
        String nombre = binding.etNombre.getText() != null ? binding.etNombre.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null ? binding.etConfirmPassword.getText().toString().trim() : "";
        String claveAdmin = binding.etClaveAdmin.getText() != null ? binding.etClaveAdmin.getText().toString().trim() : "";

        boolean esAdmin = binding.rbAdmin.isChecked();
        String rolFinal = esAdmin ? "admin" : "alumno";

        binding.tilNombre.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
        binding.tilClaveAdmin.setError(null);

        if (TextUtils.isEmpty(nombre)) {
            binding.tilNombre.setError(getString(R.string.error_campo_requerido));
            binding.etNombre.requestFocus();
            return;
        }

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

        if (password.length() < 6) {
            binding.tilPassword.setError("La contraseña debe tener al menos 6 caracteres");
            binding.etPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError("Las contraseñas no coinciden");
            binding.etConfirmPassword.requestFocus();
            return;
        }

        // Validación de Clave de Administrador
        if (esAdmin) {
            if (TextUtils.isEmpty(claveAdmin)) {
                binding.tilClaveAdmin.setError("Ingrese la clave secreta de administración");
                binding.etClaveAdmin.requestFocus();
                return;
            }
            if (!CLAVE_SECRETA_ADMIN.equals(claveAdmin)) {
                binding.tilClaveAdmin.setError("Clave de administración incorrecta");
                binding.etClaveAdmin.requestFocus();
                return;
            }
        }

        mostrarCargando(true);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                        guardarUsuarioEnFirestore(firebaseUser.getUid(), nombre, email, rolFinal);
                    } else {
                        mostrarCargando(false);
                        String errorMsg = task.getException() != null ? task.getException().getMessage() : "Error en el registro";
                        Toast.makeText(RegisterActivity.this, "Error: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void guardarUsuarioEnFirestore(String uid, String nombre, String correo, String rol) {
        Usuario usuario = new Usuario(uid, nombre, correo, rol, System.currentTimeMillis());

        db.collection("usuarios").document(uid)
                .set(usuario)
                .addOnSuccessListener(aVoid -> {
                    mostrarCargando(false);
                    Toast.makeText(RegisterActivity.this, "Registro exitoso como " + rol.toUpperCase(), Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                    intent.putExtra("EXTRA_NOMBRE", nombre);
                    intent.putExtra("EXTRA_CORREO", correo);
                    intent.putExtra("EXTRA_ROL", rol);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    mostrarCargando(false);
                    Toast.makeText(RegisterActivity.this, "Error al guardar perfil: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void mostrarCargando(boolean cargando) {
        binding.progressBar.setVisibility(cargando ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!cargando);
        binding.tvLogin.setEnabled(!cargando);
    }
}
