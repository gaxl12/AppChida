package mx.edu.uth.appchida;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import mx.edu.uth.appchida.dto.CoordenadaResponse;
import mx.edu.uth.appchida.ws.CoordenadasWebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CoordenadasActivity extends AppCompatActivity {

    static final String EXTRA_USUARIO = "usuario";
    private static final long INTERVALO_MS = 10000L;
    private EditText etTrayecto;
    private Button btnCaptura;
    private TextView tvEstado;
    private TextView tvUltimaCoordenada;
    private FusedLocationProviderClient clienteUbicacion;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;
    private boolean capturando = false;
    private int puntosEnviados = 0;
    private String usuario;
    private String trayecto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_coordenadas);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainCoordenadas), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        usuario = getIntent().getStringExtra(EXTRA_USUARIO);
        if (usuario == null || usuario.trim().isEmpty()) {
            finish();
            return;
        }

        etTrayecto = findViewById(R.id.etTrayecto);
        btnCaptura = findViewById(R.id.btnCaptura);
        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);
        clienteUbicacion = LocationServices.getFusedLocationProviderClient(this);
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                Location location = locationResult.getLastLocation();
                if (location != null) {
                    enviarCoordenada(location.getLatitude(), location.getLongitude());
                }
            }
        };

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true){
            @Override
            public void handleOnBackPressed(){
                if(capturando){
                    Toast.makeText(CoordenadasActivity.this,
                            "Deten la captura antes de salir", Toast.LENGTH_SHORT).show();
                } else{
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        btnCaptura.setOnClickListener(view -> {
            if (capturando) {
                detenerCaptura();
            } else {
                validarYComenzar();
            }
        });
    }

    private final ActivityResultLauncher<String[]> permisosLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), resultado -> {
                Boolean fineAccess = resultado.get(Manifest.permission.ACCESS_FINE_LOCATION);
                Boolean coarseAccess = resultado.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                if (Boolean.TRUE.equals(fineAccess) || Boolean.TRUE.equals(coarseAccess)) {
                    iniciarCaptura();
                } else {
                    Toast.makeText(this, R.string.permiso_ubicacion_requerido, Toast.LENGTH_SHORT).show();
                }
            });

    private boolean tienePermisoUbicacion() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void iniciarCaptura() {
        int prioridad = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                ? Priority.PRIORITY_HIGH_ACCURACY
                : Priority.PRIORITY_BALANCED_POWER_ACCURACY;
        locationRequest = new LocationRequest.Builder(prioridad, INTERVALO_MS).build();
        clienteUbicacion.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        capturando = true;
        puntosEnviados = 0;
        etTrayecto.setEnabled(false);
        btnCaptura.setText(R.string.detener_captura);
        tvEstado.setText("Capturando... esperando la primera coordenada");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void detenerCaptura() {
        if (clienteUbicacion != null && locationCallback != null) {
            clienteUbicacion.removeLocationUpdates(locationCallback);
        }
        capturando = false;
        etTrayecto.setEnabled(true);
        btnCaptura.setText(R.string.iniciar_captura);
        tvEstado.setText("Captura detenida. Puntos enviados: " + puntosEnviados);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void validarYComenzar() {
        trayecto = etTrayecto.getText().toString().trim();
        if (trayecto.isEmpty()) {
            etTrayecto.setError(getString(R.string.trayecto_requerido));
            return;
        }
        if (tienePermisoUbicacion()) {
            iniciarCaptura();
        } else {
            permisosLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void enviarCoordenada(double latitud, double longitud) {
        tvUltimaCoordenada.setText(getString(R.string.ultima_coordenada_valor, latitud, longitud));

        CoordenadasWebApiAdapter.getApiService()
                .guardarCoordenada(usuario, trayecto, latitud, longitud)
                .enqueue(new Callback<CoordenadaResponse>() {
                    @Override
                    public void onResponse(Call<CoordenadaResponse> call, Response<CoordenadaResponse> response) {
                        CoordenadaResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isGuardado()) {
                            puntosEnviados++;
                            tvEstado.setText(getString(R.string.capturando_puntos, puntosEnviados));
                        } else {
                            tvEstado.setText("El servidor respondió con error (" + response.code() + ")");
                        }
                    }

                    @Override
                    public void onFailure(Call<CoordenadaResponse> call, Throwable throwable) {
                        tvEstado.setText("Sin conexión, se reintentará con la siguiente coordenada");
                    }
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (capturando) {
            detenerCaptura();
        }
    }
}
