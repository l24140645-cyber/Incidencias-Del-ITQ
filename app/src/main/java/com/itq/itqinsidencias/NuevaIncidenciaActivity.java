package com.itq.itqinsidencias;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.itq.itqinsidencias.adapter.IncidenciaAdapter;
import com.itq.itqinsidencias.databinding.ActivityNuevaIncidenciaBinding;
import com.itq.itqinsidencias.model.Incidencia;
import com.itq.itqinsidencias.util.CampusGeoUtils;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class NuevaIncidenciaActivity extends AppCompatActivity {

    private ActivityNuevaIncidenciaBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FusedLocationProviderClient fusedLocationClient;

    private final List<Uri> fotoUris = new ArrayList<>();
    private Uri cameraImageUri;
    private Location ultimaUbicacion;

    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> getContentLauncher;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNuevaIncidenciaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        setupToolbarsAndListeners();
        registerActivityResults();
        verificarYObtenerUbicacion();
    }

    private void setupToolbarsAndListeners() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        binding.btnTomarFoto.setOnClickListener(v -> abrirCamara());
        binding.btnElegirGaleria.setOnClickListener(v -> abrirGaleria());
        binding.btnObtenerUbicacion.setOnClickListener(v -> verificarYObtenerUbicacion());
        binding.btnGuardarIncidencia.setOnClickListener(v -> validarYGuardarIncidencia());
    }

    private void registerActivityResults() {
        // Launcher para tomar foto con cámara
        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && cameraImageUri != null) {
                        fotoUris.add(cameraImageUri);
                        actualizarVistaFotos();
                        Toast.makeText(this, "Foto capturada con éxito", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Captura de foto cancelada", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // Launcher para permisos de cámara
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        lanzarIntentCamara();
                    } else {
                        Toast.makeText(this, "El permiso de cámara es requerido para tomar fotos", Toast.LENGTH_LONG).show();
                    }
                }
        );

        // Launcher para elegir foto de galería
        getContentLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        fotoUris.add(uri);
                        actualizarVistaFotos();
                        Toast.makeText(this, "Imagen seleccionada de galería", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // Launcher para permisos de ubicación
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    Boolean fineGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                    Boolean coarseGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                    if ((fineGranted != null && fineGranted) || (coarseGranted != null && coarseGranted)) {
                        obtenerUbicacionActual();
                    } else {
                        Toast.makeText(this, "Permiso de ubicación denegado. Es necesario para validar el campus.", Toast.LENGTH_LONG).show();
                        binding.tvUbicacionEstado.setText("Permiso de ubicación denegado");
                        binding.tvUbicacionEstado.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                    }
                }
        );
    }

    private void abrirCamara() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            lanzarIntentCamara();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void lanzarIntentCamara() {
        try {
            File photoFile = createImageFile();
            cameraImageUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    photoFile
            );
            takePictureLauncher.launch(cameraImageUri);
        } catch (IOException e) {
            Toast.makeText(this, "Error al crear archivo para la foto: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String imageFileName = "INC_" + System.currentTimeMillis() + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private void abrirGaleria() {
        getContentLauncher.launch("image/*");
    }

    private void actualizarVistaFotos() {
        binding.layoutFotosContainer.removeAllViews();
        for (int i = 0; i < fotoUris.size(); i++) {
            Uri uri = fotoUris.get(i);
            ImageView imageView = new ImageView(this);
            int sizeInPx = (int) (80 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizeInPx, sizeInPx);
            params.setMargins(0, 0, 16, 0);
            imageView.setLayoutParams(params);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

            Glide.with(this)
                    .load(uri)
                    .centerCrop()
                    .into(imageView);

            int finalI = i;
            imageView.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Eliminar foto")
                        .setMessage("¿Deseas eliminar esta foto?")
                        .setPositiveButton("Eliminar", (dialog, which) -> {
                            fotoUris.remove(finalI);
                            actualizarVistaFotos();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
                return true;
            });

            binding.layoutFotosContainer.addView(imageView);
        }
    }

    private void verificarYObtenerUbicacion() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            obtenerUbicacionActual();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void obtenerUbicacionActual() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        binding.tvUbicacionEstado.setText("Obteniendo ubicación GPS...");
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        ultimaUbicacion = location;
                        validarUbicacionConCampus(location);
                    } else {
                        Toast.makeText(this, "No se pudo obtener la última ubicación. Intente actualizar.", Toast.LENGTH_SHORT).show();
                        binding.tvUbicacionEstado.setText("Ubicación no disponible");
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al obtener ubicación: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    binding.tvUbicacionEstado.setText("Error al obtener ubicación");
                });
    }

    private void validarUbicacionConCampus(Location location) {
        boolean dentroCampus = CampusGeoUtils.isWithinCampus(location);
        float distancia = CampusGeoUtils.getDistanceInMeters(
                location.getLatitude(), location.getLongitude(),
                CampusGeoUtils.ITQ_CAMPUS_LAT, CampusGeoUtils.ITQ_CAMPUS_LNG
        );

        if (dentroCampus) {
            binding.tvUbicacionEstado.setText(String.format("Ubicación: Dentro del campus ITQ\nLat: %.4f, Lng: %.4f (A %.0f m)",
                    location.getLatitude(), location.getLongitude(), distancia));
            binding.tvUbicacionEstado.setTextColor(getResources().getColor(R.color.status_resuelto));
        } else {
            binding.tvUbicacionEstado.setText(String.format("Advertencia: Fuera del campus ITQ\nLat: %.4f, Lng: %.4f (A %.0f m del centro)",
                    location.getLatitude(), location.getLongitude(), distancia));
            binding.tvUbicacionEstado.setTextColor(getResources().getColor(R.color.status_pendiente));
            Toast.makeText(this, "Aviso: Te encuentras fuera del campus ITQ (" + (int) distancia + "m)", Toast.LENGTH_LONG).show();
        }
    }

    private void validarYGuardarIncidencia() {
        String titulo = binding.etTitulo.getText() != null ? binding.etTitulo.getText().toString().trim() : "";
        String edificio = binding.etEdificio.getText() != null ? binding.etEdificio.getText().toString().trim() : "";
        String descripcion = binding.etDescripcion.getText() != null ? binding.etDescripcion.getText().toString().trim() : "";

        binding.tilTitulo.setError(null);
        binding.tilEdificio.setError(null);
        binding.tilDescripcion.setError(null);

        if (TextUtils.isEmpty(titulo)) {
            binding.tilTitulo.setError(getString(R.string.error_campo_requerido));
            binding.etTitulo.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(edificio)) {
            binding.tilEdificio.setError(getString(R.string.error_campo_requerido));
            binding.etEdificio.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(descripcion)) {
            binding.tilDescripcion.setError(getString(R.string.error_campo_requerido));
            binding.etDescripcion.requestFocus();
            return;
        }

        if (ultimaUbicacion == null) {
            Toast.makeText(this, "Debe obtener la ubicación GPS para continuar", Toast.LENGTH_SHORT).show();
            verificarYObtenerUbicacion();
            return;
        }

        // Validar con CampusGeoUtils si está dentro del campus
        boolean dentroCampus = CampusGeoUtils.isWithinCampus(ultimaUbicacion);
        if (!dentroCampus) {
            new AlertDialog.Builder(this)
                    .setTitle("Ubicación fuera del Campus ITQ")
                    .setMessage("Te encuentras fuera del perímetro del campus ITQ. ¿Estás seguro de que deseas registrar esta incidencia?")
                    .setPositiveButton("Sí, reportar", (dialog, which) -> procesarFotosYGuardar(titulo, edificio, descripcion))
                    .setNegativeButton("Cancelar", null)
                    .show();
            return;
        }

        procesarFotosYGuardar(titulo, edificio, descripcion);
    }

    private void procesarFotosYGuardar(String titulo, String edificio, String descripcion) {
        mostrarCargando(true);

        if (fotoUris.isEmpty()) {
            guardarIncidenciaEnFirestore(titulo, edificio, descripcion, new ArrayList<>());
            return;
        }

        // Convertir fotos locales a Base64 comprimido (sin requerir Firebase Storage ni cuenta de pago)
        new Thread(() -> {
            List<String> fotosBase64 = new ArrayList<>();
            for (Uri uri : fotoUris) {
                String base64Str = convertirUriABase64(uri);
                if (base64Str != null) {
                    fotosBase64.add(base64Str);
                }
            }
            runOnUiThread(() -> guardarIncidenciaEnFirestore(titulo, edificio, descripcion, fotosBase64));
        }).start();
    }

    private String convertirUriABase64(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) inputStream.close();

            if (bitmap == null) return null;

            // Redimensionar imagen a máximo 600px de ancho/alto para optimizar tamaño en Firestore
            int maxWidth = 600;
            int maxHeight = 600;
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();

            if (width > maxWidth || height > maxHeight) {
                float ratio = Math.min((float) maxWidth / width, (float) maxHeight / height);
                width = Math.round(ratio * width);
                height = Math.round(ratio * height);
                bitmap = Bitmap.createScaledBitmap(bitmap, width, height, true);
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos); // Compresión 60%
            byte[] bytes = baos.toByteArray();
            return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void guardarIncidenciaEnFirestore(String titulo, String edificio, String descripcion, List<String> fotosList) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        String usuarioId = currentUser != null ? currentUser.getUid() : "desconocido";

        GeoPoint geoPoint = new GeoPoint(ultimaUbicacion.getLatitude(), ultimaUbicacion.getLongitude());
        long timestamp = System.currentTimeMillis();
        String incidenciaId = db.collection("incidencias").document().getId();

        Incidencia incidencia = new Incidencia(
                incidenciaId,
                titulo,
                descripcion,
                edificio,
                geoPoint,
                fotosList,
                "Pendiente",
                "Media",
                usuarioId,
                timestamp
        );

        db.collection("incidencias").document(incidenciaId)
                .set(incidencia)
                .addOnSuccessListener(aVoid -> {
                    mostrarCargando(false);
                    Toast.makeText(this, "Incidencia guardada exitosamente", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    mostrarCargando(false);
                    Toast.makeText(this, "Error al guardar en Firestore: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void mostrarCargando(boolean cargando) {
        binding.progressBar.setVisibility(cargando ? View.VISIBLE : View.GONE);
        binding.btnGuardarIncidencia.setEnabled(!cargando);
        binding.btnTomarFoto.setEnabled(!cargando);
        binding.btnElegirGaleria.setEnabled(!cargando);
        binding.btnObtenerUbicacion.setEnabled(!cargando);
    }
}
