package mx.edu.uth.appchida;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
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

import java.util.ArrayList;
import java.util.List;

import mx.edu.uth.appchida.dto.Coordenada;
import mx.edu.uth.appchida.dto.DetalleTrayectoResponse;
import mx.edu.uth.appchida.dto.EliminarTrayectoResponse;
import mx.edu.uth.appchida.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapaTrayectoActivity extends AppCompatActivity {

    static final String EXTRA_USUARIO = "usuario";
    static final String EXTRA_TRAYECTO = "trayecto";

    private String usuario;
    private String trayecto;
    private TextView tvResumen;
    private MapView mapa;
    private Button btnEliminar;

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

        mapa = findViewById(R.id.map);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(15.0);

        btnEliminar = findViewById(R.id.btnEliminar);
        btnEliminar.setOnClickListener(v -> eliminarTrayecto());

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
        WebApiAdapter.getApiService().getCoordenadas(usuario, trayecto)
            .enqueue(new Callback<DetalleTrayectoResponse>() {
                @Override
                public void onResponse(Call<DetalleTrayectoResponse> call,
                                       Response<DetalleTrayectoResponse> response) {
                    DetalleTrayectoResponse body = response.body();
                    if (response.isSuccessful() && body != null && body.isEncontrado()) {
                        dibujarTrayecto(body.getCoordenadas());
                    } else {
                        tvResumen.setText("Este trayecto no tiene coordenadas o no existe el trayecto");
                    }
                }

                @Override
                public void onFailure(Call<DetalleTrayectoResponse> call, Throwable t) {
                    tvResumen.setText("Error: " + t.getMessage());
                }
            });
    }

    private void dibujarTrayecto(List<Coordenada> coord){
        if (coord == null || coord.isEmpty()) {
            return;
        }
        List<GeoPoint> puntos = new ArrayList<>();
        for(Coordenada c : coord){
            puntos.add(new GeoPoint(Double.parseDouble(c.getLatitud()), Double.parseDouble(c.getLongitud())));
        }
        Polyline linea = new Polyline(mapa);
        linea.setPoints(puntos);
        linea.getOutlinePaint().setColor(Color.parseColor("#1565C0"));
        linea.getOutlinePaint().setStrokeWidth(10f);
        mapa.zoomToBoundingBox(BoundingBox.fromGeoPoints(puntos), true, 100);
        mapa.getOverlays().add(linea);

        Marker marcador = new Marker(mapa);
        marcador.setPosition(puntos.get(0));
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marcador.setTitle(getString(R.string.mapa_inicio));
        marcador.setSnippet("Punto inicial del mapa");
        mapa.getOverlays().add(marcador);

        Marker marcadorFin = new Marker(mapa);
        marcadorFin.setPosition(puntos.get(puntos.size() - 1));
        marcadorFin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marcadorFin.setTitle(getString(R.string.mapa_fin));
        marcadorFin.setSnippet("Último punto del trayecto");
        mapa.getOverlays().add(marcadorFin);

        mapa.invalidate();
    }

    private void eliminarTrayecto() {
        btnEliminar.setEnabled(false);

        WebApiAdapter.getApiService().eliminarTrayecto(usuario, trayecto)
                .enqueue(new Callback<EliminarTrayectoResponse>() {
                    @Override
                    public void onResponse(Call<EliminarTrayectoResponse> call,
                                           Response<EliminarTrayectoResponse> response) {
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

                        Toast.makeText(MapaTrayectoActivity.this,
                                mensaje, Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onFailure(Call<EliminarTrayectoResponse> call, Throwable t) {
                        btnEliminar.setEnabled(true);
                        Toast.makeText(MapaTrayectoActivity.this,
                                R.string.sin_conexion_servidor, Toast.LENGTH_LONG).show();
                    }
                });
    }

}
