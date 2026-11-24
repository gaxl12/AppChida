package mx.edu.uth.appchida;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import mx.edu.uth.appchida.dto.Trayecto;
import mx.edu.uth.appchida.dto.TrayectoResponse;
import mx.edu.uth.appchida.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ListaTrayectoActivity extends AppCompatActivity {

    static final String EXTRA_USUARIO = "usuario";
    private TextView tvEstadoTrayectos;
    private LinearLayout contenedorTrayectos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_trayecto);

        String usuario = getIntent().getStringExtra(EXTRA_USUARIO);
        if (usuario == null || usuario.trim().isEmpty()) {
            finish();
            return;
        }

        tvEstadoTrayectos = findViewById(R.id.tvEstadoTrayectos);
        contenedorTrayectos = findViewById(R.id.contenedorTrayectos);
        consultarTrayectos(usuario);
    }

    private void consultarTrayectos(String usuario) {
        WebApiAdapter.getApiService().consultarTrayectos(usuario)
                .enqueue(new Callback<TrayectoResponse>() {
                    @Override
                    public void onResponse(Call<TrayectoResponse> call,
                                           Response<TrayectoResponse> response) {
                        TrayectoResponse body = response.body();
                        List<Trayecto> trayectos = body != null ? body.getTrayectos() : null;
                        if (!response.isSuccessful() || trayectos == null) {
                            tvEstadoTrayectos.setText(getString(
                                    R.string.error_consultar_trayectos, response.code()));
                            return;
                        }
                        if (trayectos.isEmpty()) {
                            tvEstadoTrayectos.setText(R.string.sin_trayectos);
                            return;
                        }

                        tvEstadoTrayectos.setText(getString(R.string.total_trayectos, trayectos.size()));
                        for (Trayecto trayecto : trayectos) {
                            TextView item = new TextView(ListaTrayectoActivity.this);
                            item.setText(getString(R.string.datos_trayecto,
                                    trayecto.getNombre(), trayecto.getPuntos(),
                                    trayecto.getFechaCreacion()));
                            item.setTextSize(17);
                            item.setPadding(0, 20, 0, 20);
                            contenedorTrayectos.addView(item);
                        }
                    }

                    @Override
                    public void onFailure(Call<TrayectoResponse> call, Throwable throwable) {
                        tvEstadoTrayectos.setText(R.string.error_conexion);
                    }
                });
    }
}
