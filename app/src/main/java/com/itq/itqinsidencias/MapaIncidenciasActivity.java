package com.itq.itqinsidencias;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.itq.itqinsidencias.databinding.ActivityMapaIncidenciasBinding;
import com.itq.itqinsidencias.model.Incidencia;
import com.itq.itqinsidencias.util.CampusGeoUtils;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

public class MapaIncidenciasActivity extends AppCompatActivity {

    // Fuente Satelital de ArcGIS World Imagery formateada correctamente para OSMDroid
    public static final OnlineTileSourceBase ARCGIS_SATELLITE = new OnlineTileSourceBase(
            "ArcGIS_World_Imagery",
            0, 19, 256, ".jpg",
            new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"}
    ) {
        @Override
        public String getTileURLString(long pMapTileIndex) {
            return getBaseUrl() + MapTileIndex.getZoom(pMapTileIndex) + "/"
                    + MapTileIndex.getY(pMapTileIndex) + "/"
                    + MapTileIndex.getX(pMapTileIndex);
        }
    };

    private ActivityMapaIncidenciasBinding binding;
    private FirebaseFirestore db;
    private MapView mapView;
    private ListenerRegistration mapaListener;
    private boolean esModoSatelital = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Inicialización obligatoria de OSMDroid
        Configuration.getInstance().load(getApplicationContext(), PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        binding = ActivityMapaIncidenciasBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        mapView = binding.mapView;
        mapView.setMultiTouchControls(true);

        // 2. Establecer fuente de mapa OpenStreetMap (MAPNIK) por defecto
        mapView.setTileSource(TileSourceFactory.MAPNIK);

        // 3. Centrar mapa en Campus ITQ Centro (TecNM)
        IMapController mapController = mapView.getController();
        mapController.setZoom(17.5);
        org.osmdroid.util.GeoPoint itqCenter = new org.osmdroid.util.GeoPoint(CampusGeoUtils.ITQ_CAMPUS_LAT, CampusGeoUtils.ITQ_CAMPUS_LNG);
        mapController.setCenter(itqCenter);

        // Botón para cambiar entre modo Mapa y modo Satelital
        binding.btnCambiarTipoMapa.setOnClickListener(v -> alternarTipoMapa());

        binding.progressBar.setVisibility(View.VISIBLE);
    }

    private void alternarTipoMapa() {
        esModoSatelital = !esModoSatelital;
        if (esModoSatelital) {
            mapView.setTileSource(ARCGIS_SATELLITE);
            binding.btnCambiarTipoMapa.setText("Modo Mapa");
        } else {
            mapView.setTileSource(TileSourceFactory.MAPNIK);
            binding.btnCambiarTipoMapa.setText("Satelital");
        }
        mapView.invalidate();
    }

    @Override
    protected void onStart() {
        super.onStart();
        escucharMarcadoresEnTiempoReal();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mapaListener != null) {
            mapaListener.remove();
            mapaListener = null;
        }
    }

    private void escucharMarcadoresEnTiempoReal() {
        if (mapaListener != null) {
            mapaListener.remove();
        }

        mapaListener = db.collection("incidencias").addSnapshotListener((value, error) -> {
            if (error != null) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Error al escuchar mapa: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }

            if (value != null && mapView != null) {
                mapView.getOverlays().clear();

                // 1. Dibujar la zona perimetral del campus TecNM / ITQ (Radio 200m)
                dibujarZonaCampusTecNM();

                // 2. Cargar los marcadores de incidencias sobre la zona
                for (QueryDocumentSnapshot doc : value) {
                    Incidencia inc = doc.toObject(Incidencia.class);
                    inc.setId(doc.getId());

                    com.google.firebase.firestore.GeoPoint gp = inc.getUbicacion();
                    if (gp != null) {
                        org.osmdroid.util.GeoPoint point = new org.osmdroid.util.GeoPoint(gp.getLatitude(), gp.getLongitude());
                        Marker marker = new Marker(mapView);
                        marker.setPosition(point);
                        String titulo = inc.getTitulo() != null ? inc.getTitulo() : "Incidencia";
                        String edificio = inc.getEdificio() != null ? inc.getEdificio() : "Edificio N/D";
                        String estatus = inc.getEstatus() != null ? inc.getEstatus() : "Pendiente";

                        marker.setTitle(titulo);
                        marker.setSnippet(edificio + " | Estatus: " + estatus);
                        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

                        // Asignar icono de pin personalizado según el estatus de la incidencia
                        Drawable pinIcon;
                        if ("En proceso".equalsIgnoreCase(estatus)) {
                            pinIcon = ContextCompat.getDrawable(this, R.drawable.ic_pin_en_proceso);
                        } else if ("Resuelto".equalsIgnoreCase(estatus)) {
                            pinIcon = ContextCompat.getDrawable(this, R.drawable.ic_pin_resuelto);
                        } else {
                            pinIcon = ContextCompat.getDrawable(this, R.drawable.ic_pin_pendiente);
                        }

                        if (pinIcon != null) {
                            marker.setIcon(pinIcon);
                        }

                        marker.setOnMarkerClickListener((m, mapView1) -> {
                            m.showInfoWindow();
                            Intent intent = new Intent(MapaIncidenciasActivity.this, DetalleIncidenciaActivity.class);
                            intent.putExtra("EXTRA_INCIDENCIA_ID", inc.getId());
                            startActivity(intent);
                            return true;
                        });

                        mapView.getOverlays().add(marker);
                    }
                }
                mapView.invalidate();
                binding.progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void dibujarZonaCampusTecNM() {
        if (mapView == null) return;

        Polygon zonaCampus = new Polygon(mapView);
        zonaCampus.setPoints(Polygon.pointsAsCircle(
                new org.osmdroid.util.GeoPoint(CampusGeoUtils.ITQ_CAMPUS_LAT, CampusGeoUtils.ITQ_CAMPUS_LNG),
                CampusGeoUtils.DEFAULT_RADIUS_METERS // 200 metros
        ));

        // Estilo guinda con transparencia institucional TecNM/ITQ
        zonaCampus.setFillColor(Color.parseColor("#337A1C29")); // Relleno guinda transparente (20%)
        zonaCampus.setStrokeColor(Color.parseColor("#7A1C29")); // Borde guinda ITQ sólido
        zonaCampus.setStrokeWidth(4.0f);
        zonaCampus.setTitle("Zona Campus TecNM ITQ Centro (Radio 200m)");

        mapView.getOverlays().add(zonaCampus);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }
}
