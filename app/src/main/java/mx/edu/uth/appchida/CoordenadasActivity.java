package mx.edu.uth.appchida;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class CoordenadasActivity extends AppCompatActivity {

    static final String EXTRA_USUARIO = "usuario";

    private EditText etTrayecto;
    private Button btnCaptura;
    private Button btnPausa;
    private Chronometer cronometro;
    private TextView tvEstado;
    private TextView tvUltimaCoordenada;
    private TextView tvDistancia;
    private TextView tvPuntos;
    private String usuario;
    private String trayecto;
    private boolean receptorRegistrado = false;

    private final BroadcastReceiver receptorEstado = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            boolean activo = intent.getBooleanExtra(CapturaService.EXTRA_ACTIVO, false);
            boolean pausado = intent.getBooleanExtra(CapturaService.EXTRA_PAUSADO, false);
            int capturados = intent.getIntExtra(CapturaService.EXTRA_PUNTOS_CAPTURADOS, 0);
            int enviados = intent.getIntExtra(CapturaService.EXTRA_PUNTOS_ENVIADOS, 0);
            float distancia = intent.getFloatExtra(CapturaService.EXTRA_DISTANCIA, 0f);
            double latitud = intent.getDoubleExtra(CapturaService.EXTRA_LATITUD, 0d);
            double longitud = intent.getDoubleExtra(CapturaService.EXTRA_LONGITUD, 0d);
            String mensaje = intent.getStringExtra(CapturaService.EXTRA_MENSAJE);

            actualizarContadores(capturados, enviados, distancia);
            actualizarUltimaCoordenada(latitud, longitud);
            actualizarBotonPausa(activo, pausado);
            actualizarCronometro(activo, pausado);

            if (activo) {
                etTrayecto.setEnabled(false);
                btnCaptura.setText(R.string.detener_captura);
            } else {
                restaurarControles();
            }

            if (mensaje != null && !mensaje.trim().isEmpty()) {
                tvEstado.setText(mensaje);
            } else if (pausado) {
                tvEstado.setText(R.string.captura_en_pausa);
            } else if (!activo) {
                tvEstado.setText(R.string.captura_detenida);
            }
        }
    };

    private final ActivityResultLauncher<String[]> permisosUbicacionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), resultado -> {
                Boolean fine = resultado.get(Manifest.permission.ACCESS_FINE_LOCATION);
                Boolean coarse = resultado.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                    pedirNotificacionesEIniciar();
                } else {
                    Toast.makeText(this, R.string.permiso_ubicacion_requerido, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<String> permisoNotificacionesLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                if (!concedido) {
                    Toast.makeText(this, R.string.permiso_notificaciones_requerido, Toast.LENGTH_LONG).show();
                }
                iniciarServicio();
            });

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
        btnPausa = findViewById(R.id.btnPausa);
        cronometro = findViewById(R.id.cronometro);
        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);
        tvDistancia = findViewById(R.id.tvDistancia);
        tvPuntos = findViewById(R.id.tvPuntos);

        btnCaptura.setOnClickListener(view -> {
            if (CapturaService.estaActivo()) {
                detenerServicio();
            } else {
                validarYComenzar();
            }
        });

        btnPausa.setOnClickListener(view -> {
            if (!CapturaService.estaActivo()) {
                return;
            }
            boolean estaPausado = CapturaService.estaPausado();
            Intent intent = new Intent(this, CapturaService.class)
                    .setAction(estaPausado
                            ? CapturaService.ACCION_REANUDAR
                            : CapturaService.ACCION_PAUSAR);
            try {
                startService(intent);
            } catch (RuntimeException e) {
                Toast.makeText(this, R.string.error_control_servicio, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String usuarioNuevo = intent.getStringExtra(EXTRA_USUARIO);
        if (usuarioNuevo != null && !usuarioNuevo.trim().isEmpty()) {
            usuario = usuarioNuevo;
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        registrarReceptor();
        sincronizarUi();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (receptorRegistrado) {
            unregisterReceiver(receptorEstado);
            receptorRegistrado = false;
        }
    }

    private void registrarReceptor() {
        if (!receptorRegistrado) {
            ContextCompat.registerReceiver(
                    this,
                    receptorEstado,
                    new IntentFilter(CapturaService.ACCION_ESTADO),
                    ContextCompat.RECEIVER_NOT_EXPORTED);
            receptorRegistrado = true;
        }
    }

    private void validarYComenzar() {
        trayecto = etTrayecto.getText().toString().trim();
        if (trayecto.isEmpty()) {
            etTrayecto.setError(getString(R.string.trayecto_requerido));
            return;
        }

        if (tienePermisoUbicacion()) {
            pedirNotificacionesEIniciar();
        } else {
            permisosUbicacionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private boolean tienePermisoUbicacion() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void pedirNotificacionesEIniciar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            permisoNotificacionesLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        iniciarServicio();
    }

    private void iniciarServicio() {
        Intent intent = new Intent(this, CapturaService.class)
                .setAction(CapturaService.ACCION_INICIAR)
                .putExtra(CapturaService.EXTRA_USUARIO, usuario)
                .putExtra(CapturaService.EXTRA_TRAYECTO, trayecto);
        try {
            ContextCompat.startForegroundService(this, intent);
        } catch (RuntimeException e) {
            Toast.makeText(this, R.string.error_iniciar_servicio, Toast.LENGTH_LONG).show();
            return;
        }

        etTrayecto.setEnabled(false);
        btnCaptura.setText(R.string.detener_captura);
        btnPausa.setEnabled(true);
        btnPausa.setText(R.string.boton_pausar);
        tvEstado.setText(R.string.capturando_segundo_plano);
        cronometro.setBase(SystemClock.elapsedRealtime());
        cronometro.start();
    }

    private void detenerServicio() {
        int enviados = CapturaService.getPuntosEnviados();
        stopService(new Intent(this, CapturaService.class));
        restaurarUi();
        tvEstado.setText(getString(R.string.captura_detenida_puntos, enviados));
    }

    private void sincronizarUi() {
        boolean activo = CapturaService.estaActivo();
        boolean pausado = CapturaService.estaPausado();

        actualizarContadores(
                CapturaService.getPuntosCapturados(),
                CapturaService.getPuntosEnviados(),
                CapturaService.getDistanciaMetros());
        actualizarUltimaCoordenada(
                CapturaService.getUltimaLatitud(),
                CapturaService.getUltimaLongitud());
        actualizarBotonPausa(activo, pausado);
        actualizarCronometro(activo, pausado);

        if (activo) {
            etTrayecto.setEnabled(false);
            btnCaptura.setText(R.string.detener_captura);
            String mensaje = CapturaService.getUltimoMensaje();
            if (mensaje != null && !mensaje.trim().isEmpty()) {
                tvEstado.setText(mensaje);
            } else if (pausado) {
                tvEstado.setText(R.string.captura_en_pausa);
            } else {
                tvEstado.setText(R.string.capturando_segundo_plano);
            }
        } else {
            restaurarUi();
        }
    }

    private void restaurarControles() {
        etTrayecto.setEnabled(true);
        btnCaptura.setText(R.string.iniciar_captura);
        btnPausa.setEnabled(false);
        btnPausa.setText(R.string.boton_pausar);
        cronometro.stop();
        cronometro.setBase(SystemClock.elapsedRealtime());
    }

    private void restaurarUi() {
        restaurarControles();
        tvEstado.setText(R.string.captura_detenida);
        tvDistancia.setText(R.string.distancia_inicial);
        tvPuntos.setText(R.string.puntos_inicial);
    }

    private void actualizarBotonPausa(boolean activo, boolean pausado) {
        btnPausa.setEnabled(activo);
        btnPausa.setText(pausado ? R.string.boton_reanudar : R.string.boton_pausar);
    }

    private void actualizarCronometro(boolean activo, boolean pausado) {
        if (activo) {
            long transcurrido = CapturaService.getTiempoTranscurridoMs();
            cronometro.setBase(SystemClock.elapsedRealtime() - transcurrido);
            if (pausado) {
                cronometro.stop();
            } else {
                cronometro.start();
            }
        } else {
            cronometro.stop();
        }
    }

    private void actualizarContadores(int capturados, int enviados, float distancia) {
        String distanciaTexto = distancia >= 1000f
                ? String.format(Locale.getDefault(), "%.2f km", distancia / 1000f)
                : String.format(Locale.getDefault(), "%.0f m", distancia);
        tvDistancia.setText(getString(R.string.distancia_valor, distanciaTexto));
        tvPuntos.setText(getString(R.string.puntos_valor, capturados, enviados));
    }

    private void actualizarUltimaCoordenada(double latitud, double longitud) {
        if (latitud == 0d && longitud == 0d) {
            tvUltimaCoordenada.setText(R.string.ultima_coordenada);
            return;
        }
        tvUltimaCoordenada.setText(getString(
                R.string.ultima_coordenada_valor, latitud, longitud));
    }
}
