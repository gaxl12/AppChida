package mx.edu.uth.appchida;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import mx.edu.uth.appchida.adapter.TrayectoAdapter;
import mx.edu.uth.appchida.dto.Trayecto;
import mx.edu.uth.appchida.dto.TrayectoResponse;
import mx.edu.uth.appchida.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MisTrayectosActivity extends AppCompatActivity {

    static final String EXTRA_USUARIO = "usuario";
    private RecyclerView rvTrayectos;
    private ProgressBar progress;
    private TextView tvMensaje;
    private String usuario;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.lista_trayectos_activity);

        rvTrayectos = findViewById(R.id.rvTrayectos);
        progress = findViewById(R.id.progress);
        tvMensaje = findViewById(R.id.tvMensaje);

        rvTrayectos.setLayoutManager(new LinearLayoutManager(this));
        rvTrayectos.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        usuario = getIntent().getStringExtra(EXTRA_USUARIO);
        if (usuario == null || usuario.trim().isEmpty()) {
            finish();
            return;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarTrayectos();
    }

    private void cargarTrayectos() {
        tvMensaje.setVisibility(View.GONE);
        rvTrayectos.setAdapter(null);
        progress.setVisibility(View.VISIBLE);
        WebApiAdapter.getApiService()
                .consultarTrayectos(usuario)
                .enqueue(new Callback<TrayectoResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<TrayectoResponse> call,
                                           @NonNull Response<TrayectoResponse> response) {
                        progress.setVisibility(View.GONE);
                        TrayectoResponse body = response.body();

                        if (!response.isSuccessful() || body == null) {
                            mostrarMensaje(getString(R.string.error_consultar_trayectos, response.code()));
                            return;
                        }

                        List<Trayecto> trayectos = body.getTrayectos();
                        if (trayectos == null || trayectos.isEmpty()) {
                            mostrarMensaje(getString(R.string.sin_trayectos));
                            return;
                        }

                        rvTrayectos.setAdapter(new TrayectoAdapter(trayectos,
                                MisTrayectosActivity.this::abrirMapa));
                    }

                    @Override
                    public void onFailure(@NonNull Call<TrayectoResponse> call, @NonNull Throwable t) {
                        progress.setVisibility(View.GONE);
                        mostrarMensaje(getString(R.string.error_conexion));
                    }
                });
    }

    private void mostrarMensaje(String texto) {
        tvMensaje.setText(texto);
        tvMensaje.setVisibility(View.VISIBLE);
    }

    private void abrirMapa(Trayecto trayecto) {
        Intent intent = new Intent(this, MapaTrayectoActivity.class);
        intent.putExtra(MapaTrayectoActivity.EXTRA_USUARIO, usuario);
        intent.putExtra(MapaTrayectoActivity.EXTRA_TRAYECTO, trayecto.getNombre());
        startActivity(intent);
    }
}
