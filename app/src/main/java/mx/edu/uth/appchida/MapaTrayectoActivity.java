package mx.edu.uth.appchida;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import mx.edu.uth.appchida.dto.Coordenada;
import mx.edu.uth.appchida.dto.DetalleTrayectoResponse;
import mx.edu.uth.appchida.dto.EliminarTrayectoResponse;
import mx.edu.uth.appchida.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapaTrayectoActivity extends AppCompatActivity {

    static final String EXTRA_USUARIO = "usuario";
    static final String EXTRA_TRAYECTO = "trayecto";

    private static class PuntoValido {
        final GeoPoint geoPoint;
        final String fechaOriginal;
        final Date fechaParsed;

        PuntoValido(GeoPoint geoPoint, String fechaOriginal, Date fechaParsed) {
            this.geoPoint = geoPoint;
            this.fechaOriginal = fechaOriginal;
            this.fechaParsed = fechaParsed;
        }
    }

    private String usuario;
    private String trayecto;
    private TextView tvResumen;
    private TextView tvDistancia;
    private TextView tvDuracion;
    private TextView tvPuntos;
    private TextView tvEstadoMapa;
    private MapView mapa;
    private Button btnEliminar;
    private Button btnCentrar;
    private ProgressBar progressMapa;
    private final List<GeoPoint> puntosGeo = new ArrayList<>();
    private BoundingBox boundingBoxRuta;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setOsmdroidBasePath(getCacheDir());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_mapa_trayecto);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        usuario = getIntent().getStringExtra(EXTRA_USUARIO);
        trayecto = getIntent().getStringExtra(EXTRA_TRAYECTO);

        if (usuario == null || usuario.trim().isEmpty()
                || trayecto == null || trayecto.trim().isEmpty()) {
            finish();
            return;
        }

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvTitulo.setText(trayecto);

        tvResumen = findViewById(R.id.tvResumen);
        tvResumen.setText(getString(R.string.mapa_datos_prueba, usuario, trayecto));

        tvDistancia = findViewById(R.id.tvDistancia);
        tvDuracion = findViewById(R.id.tvDuracion);
        tvPuntos = findViewById(R.id.tvPuntos);
        tvEstadoMapa = findViewById(R.id.tvEstadoMapa);
        progressMapa = findViewById(R.id.progressMapa);

        mapa = findViewById(R.id.map);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(15.0);
        mapa.getController().setCenter(new GeoPoint(19.2832420, -98.4360510));

        btnEliminar = findViewById(R.id.btnEliminar);
        btnEliminar.setOnClickListener(v -> eliminarTrayecto());

        btnCentrar = findViewById(R.id.btnCentrar);
        btnCentrar.setOnClickListener(v -> centrarRecorrido());

        cargarCoordenadas();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapa.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapa.onPause();
    }

    private void cargarCoordenadas() {
        progressMapa.setVisibility(View.VISIBLE);
        tvEstadoMapa.setVisibility(View.GONE);

        ApiClient.getService().getCoordenadas(usuario, trayecto)
                .enqueue(new Callback<DetalleTrayectoResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<DetalleTrayectoResponse> call,
                                           @NonNull Response<DetalleTrayectoResponse> response) {
                        progressMapa.setVisibility(View.GONE);
                        if (response.isSuccessful() && response.body() != null) {
                            DetalleTrayectoResponse body = response.body();
                            if (body.isEncontrado() && body.getCoordenadas() != null
                                    && !body.getCoordenadas().isEmpty()) {
                                procesarCoordenadas(body.getCoordenadas());
                            } else {
                                String mensaje = body.getMensaje() != null
                                        ? body.getMensaje() : getString(R.string.mapa_sin_coordenadas);
                                mostrarErrorEstado(mensaje);
                            }
                        } else {
                            mostrarErrorEstado(getString(R.string.mapa_error_servidor, response.code()));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<DetalleTrayectoResponse> call,
                                          @NonNull Throwable t) {
                        progressMapa.setVisibility(View.GONE);
                        mostrarErrorEstado(getString(R.string.mapa_error_conexion));
                    }
                });
    }

    private void procesarCoordenadas(List<Coordenada> listaCoordenadas) {
        puntosGeo.clear();
        mapa.getOverlays().clear();

        List<PuntoValido> puntosValidos = new ArrayList<>();

        for (Coordenada c : listaCoordenadas) {
            if (c != null && c.getLatitud() != null && c.getLongitud() != null) {
                try {
                    double lat = Double.parseDouble(c.getLatitud().trim());
                    double lon = Double.parseDouble(c.getLongitud().trim());

                    if (Double.isFinite(lat) && Double.isFinite(lon)
                            && lat >= -90.0 && lat <= 90.0
                            && lon >= -180.0 && lon <= 180.0) {
                        Date fechaParsed = parseFecha(c.getFechaRegistro());
                        GeoPoint punto = new GeoPoint(lat, lon);
                        puntosValidos.add(new PuntoValido(punto, c.getFechaRegistro(), fechaParsed));
                    }
                } catch (NumberFormatException ignored) {
                    // Se ignora la coordenada con formato inválido.
                }
            }
        }

        if (puntosValidos.isEmpty()) {
            mostrarErrorEstado(getString(R.string.mapa_sin_coordenadas));
            return;
        }

        boolean todasTienenFecha = true;
        for (PuntoValido punto : puntosValidos) {
            if (punto.fechaParsed == null) {
                todasTienenFecha = false;
                break;
            }
        }

        if (todasTienenFecha) {
            Collections.sort(puntosValidos, (p1, p2) -> p1.fechaParsed.compareTo(p2.fechaParsed));
        }

        for (PuntoValido punto : puntosValidos) {
            puntosGeo.add(punto.geoPoint);
        }

        tvEstadoMapa.setVisibility(View.GONE);

        Polyline linea = new Polyline(mapa);
        linea.setPoints(puntosGeo);
        linea.getOutlinePaint().setColor(ContextCompat.getColor(this, R.color.color_ruta));
        linea.getOutlinePaint().setStrokeWidth(10f);
        linea.setTitle("Recorrido: " + trayecto);
        mapa.getOverlays().add(linea);

        PuntoValido inicioValido = puntosValidos.get(0);
        Marker marcadorInicio = new Marker(mapa);
        marcadorInicio.setPosition(inicioValido.geoPoint);
        marcadorInicio.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marcadorInicio.setTitle(getString(R.string.mapa_inicio));
        if (inicioValido.fechaOriginal != null && !inicioValido.fechaOriginal.trim().isEmpty()) {
            marcadorInicio.setSnippet(getString(R.string.mapa_fecha, inicioValido.fechaOriginal));
        }
        marcadorInicio.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_marker_start));
        mapa.getOverlays().add(marcadorInicio);

        if (puntosValidos.size() > 1) {
            PuntoValido finValido = puntosValidos.get(puntosValidos.size() - 1);
            Marker marcadorFin = new Marker(mapa);
            marcadorFin.setPosition(finValido.geoPoint);
            marcadorFin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcadorFin.setTitle(getString(R.string.mapa_fin));
            if (finValido.fechaOriginal != null && !finValido.fechaOriginal.trim().isEmpty()) {
                marcadorFin.setSnippet(getString(R.string.mapa_fecha, finValido.fechaOriginal));
            }
            marcadorFin.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_marker_end));
            mapa.getOverlays().add(marcadorFin);
        }

        double distancia = puntosValidos.size() < 2 ? 0.0 : calcularDistanciaTotal(puntosGeo);
        tvDistancia.setText(formatearDistancia(distancia));
        tvDuracion.setText(calcularDuracion(puntosValidos));
        tvPuntos.setText(getString(R.string.mapa_puntos, puntosGeo.size()));
        tvResumen.setText(getString(R.string.mapa_datos_prueba, usuario, trayecto));

        boundingBoxRuta = BoundingBox.fromGeoPoints(puntosGeo);
        centrarRecorrido();
        mapa.invalidate();
    }

    private double calcularDistanciaTotal(List<GeoPoint> puntos) {
        if (puntos.size() < 2) {
            return 0.0;
        }
        double distanciaTotal = 0.0;
        for (int i = 0; i < puntos.size() - 1; i++) {
            distanciaTotal += puntos.get(i).distanceToAsDouble(puntos.get(i + 1));
        }
        return distanciaTotal;
    }

    private String formatearDistancia(double metros) {
        if (metros >= 1000.0) {
            return String.format(Locale.getDefault(), "%.2f km", metros / 1000.0);
        }
        return String.format(Locale.getDefault(), "%.0f m", metros);
    }

    private String calcularDuracion(List<PuntoValido> puntosValidos) {
        if (puntosValidos == null || puntosValidos.size() < 2) {
            return getString(R.string.mapa_no_disponible);
        }

        PuntoValido primero = puntosValidos.get(0);
        PuntoValido ultimo = puntosValidos.get(puntosValidos.size() - 1);

        if (primero.fechaParsed == null || ultimo.fechaParsed == null) {
            return getString(R.string.mapa_no_disponible);
        }

        long diferenciaMs = ultimo.fechaParsed.getTime() - primero.fechaParsed.getTime();
        if (diferenciaMs < 0) {
            return getString(R.string.mapa_no_disponible);
        }

        long segundosTotales = diferenciaMs / 1000;
        long horas = segundosTotales / 3600;
        long minutos = (segundosTotales % 3600) / 60;
        long segundos = segundosTotales % 60;

        if (horas > 0) {
            return String.format(Locale.getDefault(), "%dh %02dm %02ds", horas, minutos, segundos);
        } else if (minutos > 0) {
            return String.format(Locale.getDefault(), "%dm %02ds", minutos, segundos);
        } else {
            return String.format(Locale.getDefault(), "%ds", segundos);
        }
    }

    private Date parseFecha(String fechaStr) {
        if (fechaStr == null || fechaStr.trim().isEmpty()) {
            return null;
        }
        String[] formatos = new String[]{
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy/MM/dd HH:mm:ss"
        };
        for (String formato : formatos) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(formato, Locale.getDefault());
                sdf.setLenient(false);
                return sdf.parse(fechaStr.trim());
            } catch (ParseException ignored) {
                // Se prueba el siguiente formato.
            }
        }
        return null;
    }

    private void centrarRecorrido() {
        if (puntosGeo.isEmpty()) {
            Toast.makeText(this, R.string.mapa_sin_coordenadas, Toast.LENGTH_SHORT).show();
            return;
        }

        if (puntosGeo.size() == 1) {
            mapa.getController().animateTo(puntosGeo.get(0));
            mapa.getController().setZoom(17.0);
        } else if (boundingBoxRuta != null) {
            mapa.post(() -> mapa.zoomToBoundingBox(boundingBoxRuta, true, 120));
        }
    }

    private void mostrarErrorEstado(String mensaje) {
        puntosGeo.clear();
        mapa.getOverlays().clear();
        boundingBoxRuta = null;
        tvDistancia.setText("--");
        tvDuracion.setText("--");
        tvPuntos.setText(getString(R.string.mapa_puntos, 0));
        tvEstadoMapa.setText(mensaje);
        tvEstadoMapa.setVisibility(View.VISIBLE);
        mapa.invalidate();
    }

    private void eliminarTrayecto() {
        btnEliminar.setEnabled(false);

        ApiClient.getService().eliminarTrayecto(usuario, trayecto)
                .enqueue(new Callback<EliminarTrayectoResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<EliminarTrayectoResponse> call,
                                           @NonNull Response<EliminarTrayectoResponse> response) {
                        EliminarTrayectoResponse body = response.body();

                        if (response.isSuccessful() && body != null && body.isEliminado()) {
                            Toast.makeText(MapaTrayectoActivity.this,
                                    R.string.trayecto_eliminado, Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }

                        btnEliminar.setEnabled(true);

                        String mensaje;
                        if (response.code() == 404) {
                            mensaje = getString(R.string.trayecto_no_existe);
                        } else if (body != null && body.getMensaje() != null) {
                            mensaje = body.getMensaje();
                        } else {
                            mensaje = getString(R.string.error_eliminar_trayecto, response.code());
                        }

                        Toast.makeText(MapaTrayectoActivity.this, mensaje, Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onFailure(@NonNull Call<EliminarTrayectoResponse> call,
                                          @NonNull Throwable t) {
                        btnEliminar.setEnabled(true);
                        Toast.makeText(MapaTrayectoActivity.this,
                                R.string.sin_conexion_servidor, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
