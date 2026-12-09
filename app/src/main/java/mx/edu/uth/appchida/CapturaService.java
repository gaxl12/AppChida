package mx.edu.uth.appchida;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import mx.edu.uth.appchida.dto.CoordenadaResponse;
import mx.edu.uth.appchida.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Servicio en primer plano que mantiene la captura GPS activa aunque la
 * aplicación esté minimizada o la pantalla esté bloqueada.
 */
public class CapturaService extends Service {

    private static final String TAG = "CapturaService";

    public static final String ACCION_INICIAR = "mx.edu.uth.appchida.captura.INICIAR";
    public static final String ACCION_DETENER = "mx.edu.uth.appchida.captura.DETENER";
    public static final String ACCION_PAUSAR = "mx.edu.uth.appchida.captura.PAUSAR";
    public static final String ACCION_REANUDAR = "mx.edu.uth.appchida.captura.REANUDAR";
    public static final String ACCION_ESTADO = "mx.edu.uth.appchida.captura.ESTADO";

    public static final String EXTRA_USUARIO = "usuario";
    public static final String EXTRA_TRAYECTO = "trayecto";
    public static final String EXTRA_ACTIVO = "activo";
    public static final String EXTRA_PAUSADO = "pausado";
    public static final String EXTRA_PUNTOS_CAPTURADOS = "puntos_capturados";
    public static final String EXTRA_PUNTOS_ENVIADOS = "puntos_enviados";
    public static final String EXTRA_DISTANCIA = "distancia";
    public static final String EXTRA_TIEMPO_MS = "tiempo_ms";
    public static final String EXTRA_LATITUD = "latitud";
    public static final String EXTRA_LONGITUD = "longitud";
    public static final String EXTRA_MENSAJE = "mensaje";

    private static final String CANAL_ID = "canal_captura_gps";
    private static final int NOTIFICACION_ID = 1;
    private static final long INTERVALO_MS = 1000L;
    private static final float PRECISION_MAX_M = 30f;
    private static final float DISTANCIA_MIN_M = 3f;

    private static final String PREFS = "captura_gps";
    private static final String PREF_USUARIO = "usuario";
    private static final String PREF_TRAYECTO = "trayecto";
    private static final String PREF_ACTIVO = "activo";

    private static volatile boolean activo = false;
    private static volatile boolean pausado = false;
    private static volatile int puntosCapturados = 0;
    private static volatile int puntosEnviados = 0;
    private static volatile float distanciaMetros = 0f;
    private static volatile long inicioMs = 0L;
    private static volatile long pausaInicioMs = 0L;
    private static volatile long pausaAcumuladaMs = 0L;
    private static volatile double ultimaLatitud = 0d;
    private static volatile double ultimaLongitud = 0d;
    private static volatile String ultimoMensaje = "";

    private NotificationManager manager;
    private SharedPreferences preferencias;
    private FusedLocationProviderClient clienteUbicacion;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;
    private Location ultimaUbicacion;
    private String usuario;
    private String trayecto;

    public static boolean estaActivo() {
        return activo;
    }

    public static boolean estaPausado() {
        return pausado;
    }

    public static int getPuntosCapturados() {
        return puntosCapturados;
    }

    public static int getPuntosEnviados() {
        return puntosEnviados;
    }

    public static float getDistanciaMetros() {
        return distanciaMetros;
    }

    public static double getUltimaLatitud() {
        return ultimaLatitud;
    }

    public static double getUltimaLongitud() {
        return ultimaLongitud;
    }

    public static String getUltimoMensaje() {
        return ultimoMensaje;
    }

    public static long getTiempoTranscurridoMs() {
        if (!activo || inicioMs <= 0L) {
            return 0L;
        }
        long ahora = SystemClock.elapsedRealtime();
        long transcurrido = ahora - inicioMs - pausaAcumuladaMs;
        if (pausado && pausaInicioMs > 0L) {
            transcurrido -= (ahora - pausaInicioMs);
        }
        return Math.max(0L, transcurrido);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        preferencias = getSharedPreferences(PREFS, MODE_PRIVATE);
        crearCanal();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String accion = intent != null ? intent.getAction() : null;

        if (ACCION_DETENER.equals(accion)) {
            detenerServicio();
            return START_NOT_STICKY;
        }

        if (ACCION_PAUSAR.equals(accion)) {
            if (activo && !pausado) {
                pausarCaptura();
            }
            return START_STICKY;
        }

        if (ACCION_REANUDAR.equals(accion)) {
            if (activo && pausado) {
                reanudarCaptura();
            }
            return START_STICKY;
        }

        boolean arranqueDelUsuario = ACCION_INICIAR.equals(accion);

        if (arranqueDelUsuario) {
            String usuarioIntent = intent.getStringExtra(EXTRA_USUARIO);
            String trayectoIntent = intent.getStringExtra(EXTRA_TRAYECTO);
            if (usuarioIntent != null && !usuarioIntent.trim().isEmpty()) {
                usuario = usuarioIntent.trim();
            }
            if (trayectoIntent != null && !trayectoIntent.trim().isEmpty()) {
                trayecto = trayectoIntent.trim();
            }
        } else if (usuario == null || usuario.trim().isEmpty()
                || trayecto == null || trayecto.trim().isEmpty()) {
            usuario = preferencias.getString(PREF_USUARIO, null);
            trayecto = preferencias.getString(PREF_TRAYECTO, null);
        }

        if (usuario == null || usuario.trim().isEmpty()
                || trayecto == null || trayecto.trim().isEmpty()) {
            Log.w(TAG, "No se recibió usuario o trayecto; no se puede iniciar la captura.");
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!tienePermisoUbicacion()) {
            Log.w(TAG, "Sin permiso de ubicación; se detiene el servicio.");
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!activo) {
            iniciarContadores();
        }

        guardarPreferencias();
        startForeground(NOTIFICACION_ID, crearNotificacion(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);

        if (!pausado) {
            iniciarUbicacion();
        }

        enviarEstado(ultimoMensaje);
        return START_STICKY;
    }

    private void iniciarContadores() {
        activo = true;
        pausado = false;
        puntosCapturados = 0;
        puntosEnviados = 0;
        distanciaMetros = 0f;
        ultimaUbicacion = null;
        ultimaLatitud = 0d;
        ultimaLongitud = 0d;
        inicioMs = SystemClock.elapsedRealtime();
        pausaInicioMs = 0L;
        pausaAcumuladaMs = 0L;
        ultimoMensaje = getString(R.string.capturando_esperando);
    }

    @SuppressLint("MissingPermission")
    private void iniciarUbicacion() {
        if (clienteUbicacion == null) {
            clienteUbicacion = LocationServices.getFusedLocationProviderClient(this);
        }

        if (locationCallback == null) {
            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult locationResult) {
                    Location ubicacion = locationResult.getLastLocation();
                    if (ubicacion == null) {
                        return;
                    }

                    if (ubicacion.hasAccuracy() && ubicacion.getAccuracy() > PRECISION_MAX_M) {
                        enviarEstado(getString(R.string.esperando_senal_gps));
                        return;
                    }

                    if (ultimaUbicacion == null) {
                        ultimaUbicacion = ubicacion;
                    } else {
                        float distancia = ultimaUbicacion.distanceTo(ubicacion);
                        if (distancia >= DISTANCIA_MIN_M) {
                            distanciaMetros += distancia;
                            ultimaUbicacion = ubicacion;
                        }
                    }

                    puntosCapturados++;
                    ultimaLatitud = ubicacion.getLatitude();
                    ultimaLongitud = ubicacion.getLongitude();
                    enviarCoordenada(ultimaLatitud, ultimaLongitud);
                }
            };
        }

        int prioridad = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                ? Priority.PRIORITY_HIGH_ACCURACY
                : Priority.PRIORITY_BALANCED_POWER_ACCURACY;

        locationRequest = new LocationRequest.Builder(prioridad, INTERVALO_MS)
                .setMinUpdateIntervalMillis(INTERVALO_MS / 2)
                .build();

        clienteUbicacion.removeLocationUpdates(locationCallback);
        clienteUbicacion.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper());
    }

    private void pausarCaptura() {
        detenerUbicacion();
        pausado = true;
        pausaInicioMs = SystemClock.elapsedRealtime();
        ultimoMensaje = getString(R.string.captura_en_pausa);
        actualizarNotificacion();
        enviarEstado(ultimoMensaje);
    }

    @SuppressLint("MissingPermission")
    private void reanudarCaptura() {
        if (pausado && pausaInicioMs > 0L) {
            pausaAcumuladaMs += SystemClock.elapsedRealtime() - pausaInicioMs;
            pausaInicioMs = 0L;
        }
        pausado = false;
        ultimaUbicacion = null;
        ultimoMensaje = getString(R.string.capturando);
        iniciarUbicacion();
        actualizarNotificacion();
        enviarEstado(ultimoMensaje);
    }

    private void enviarCoordenada(double latitud, double longitud) {
        ultimoMensaje = getString(R.string.enviando_coordenada);
        enviarEstado(ultimoMensaje);

        ApiClient.getService()
                .guardarCoordenada(usuario, trayecto, latitud, longitud)
                .enqueue(new Callback<CoordenadaResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<CoordenadaResponse> call,
                                           @NonNull Response<CoordenadaResponse> response) {
                        if (!activo) {
                            return;
                        }
                        CoordenadaResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isGuardado()) {
                            puntosEnviados++;
                            ultimoMensaje = getString(R.string.capturando_puntos, puntosEnviados);
                            actualizarNotificacion();
                        } else {
                            ultimoMensaje = getString(R.string.servidor_error, response.code());
                        }
                        enviarEstado(ultimoMensaje);
                    }

                    @Override
                    public void onFailure(@NonNull Call<CoordenadaResponse> call,
                                          @NonNull Throwable throwable) {
                        if (!activo) {
                            return;
                        }
                        ultimoMensaje = getString(R.string.sin_conexion_reintento);
                        enviarEstado(ultimoMensaje);
                    }
                });
    }

    private void enviarEstado(String mensaje) {
        Intent intent = new Intent(ACCION_ESTADO)
                .setPackage(getPackageName())
                .putExtra(EXTRA_ACTIVO, activo)
                .putExtra(EXTRA_PAUSADO, pausado)
                .putExtra(EXTRA_PUNTOS_CAPTURADOS, puntosCapturados)
                .putExtra(EXTRA_PUNTOS_ENVIADOS, puntosEnviados)
                .putExtra(EXTRA_DISTANCIA, distanciaMetros)
                .putExtra(EXTRA_TIEMPO_MS, getTiempoTranscurridoMs())
                .putExtra(EXTRA_LATITUD, ultimaLatitud)
                .putExtra(EXTRA_LONGITUD, ultimaLongitud)
                .putExtra(EXTRA_MENSAJE, mensaje != null ? mensaje : "");
        sendBroadcast(intent);
    }

    private void detenerServicio() {
        detenerUbicacion();
        activo = false;
        pausado = false;
        limpiarPreferencias();

        if (manager != null) {
            manager.cancel(NOTIFICACION_ID);
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void detenerUbicacion() {
        if (clienteUbicacion != null && locationCallback != null) {
            clienteUbicacion.removeLocationUpdates(locationCallback);
        }
    }

    private void actualizarNotificacion() {
        if (manager != null && activo) {
            manager.notify(NOTIFICACION_ID, crearNotificacion());
        }
    }

    private Notification crearNotificacion() {
        Intent abrir = new Intent(this, CoordenadasActivity.class)
                .putExtra(CoordenadasActivity.EXTRA_USUARIO, usuario)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendienteAbrir = PendingIntent.getActivity(
                this,
                0,
                abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent detener = new Intent(this, DetenerReceiver.class)
                .setAction(ACCION_DETENER);
        PendingIntent pendienteDetener = PendingIntent.getBroadcast(
                this,
                1,
                detener,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String texto = pausado
                ? getString(R.string.notif_texto_pausa, trayecto, puntosEnviados)
                : getString(R.string.notif_texto, trayecto, puntosEnviados);

        return new NotificationCompat.Builder(this, CANAL_ID)
                .setSmallIcon(R.drawable.ic_stat_captura)
                .setContentTitle(getString(R.string.notif_titulo))
                .setContentText(texto)
                .setSubText(getString(R.string.notif_subtexto))
                .setColor(ContextCompat.getColor(this, R.color.color_ruta))
                .setContentIntent(pendienteAbrir)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .addAction(
                        R.drawable.ic_stat_captura,
                        getString(R.string.notif_accion_detener),
                        pendienteDetener)
                .build();
    }

    private void crearCanal() {
        NotificationChannel canal = new NotificationChannel(
                CANAL_ID,
                getString(R.string.notif_canal_nombre),
                NotificationManager.IMPORTANCE_LOW);
        canal.setDescription(getString(R.string.notif_canal_desc));
        canal.setShowBadge(false);
        canal.enableVibration(false);
        canal.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(canal);
    }

    private boolean tienePermisoUbicacion() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void guardarPreferencias() {
        preferencias.edit()
                .putString(PREF_USUARIO, usuario)
                .putString(PREF_TRAYECTO, trayecto)
                .putBoolean(PREF_ACTIVO, true)
                .apply();
    }

    private void limpiarPreferencias() {
        preferencias.edit()
                .remove(PREF_USUARIO)
                .remove(PREF_TRAYECTO)
                .remove(PREF_ACTIVO)
                .apply();
    }

    @Override
    public void onDestroy() {
        boolean estabaActivo = activo;
        detenerUbicacion();
        activo = false;
        pausado = false;
        limpiarPreferencias();

        if (estabaActivo) {
            enviarEstado(getString(R.string.captura_detenida_puntos, puntosEnviados));
        }

        if (manager != null) {
            manager.cancel(NOTIFICACION_ID);
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
