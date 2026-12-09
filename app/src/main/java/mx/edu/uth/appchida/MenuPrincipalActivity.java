package mx.edu.uth.appchida;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

import mx.edu.uth.appchida.dto.Trayecto;
import mx.edu.uth.appchida.dto.TrayectoResponse;
import mx.edu.uth.appchida.dto.Usuario;
import mx.edu.uth.appchida.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MenuPrincipalActivity extends AppCompatActivity {

    private Usuario usuario;
    private boolean consultandoMapa = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_menu_principal);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        usuario = (Usuario) getIntent().getSerializableExtra("usuario");
        if (usuario == null) {
            finish();
            return;
        }

        ((TextView) findViewById(R.id.textoUsuario)).setText(
                getString(R.string.username, usuario.getUsername()));
        ((TextView) findViewById(R.id.textoNombre)).setText(
                getString(R.string.nombre, usuario.getNombre()));
        ((TextView) findViewById(R.id.textoApellido)).setText(
                getString(R.string.apellido, usuario.getApellidoPaterno()));
        ((TextView) findViewById(R.id.textoCorreo)).setText(
                getString(R.string.correo, usuario.getCorreo()));
        ((TextView) findViewById(R.id.textoPerfil)).setText(
                getString(R.string.perfil, usuario.getIdPerfil()));

        String[] elementos = new String[]{
                getString(R.string.registrar_coordenadas),
                getString(R.string.ver_trayectos),
                getString(R.string.ver_mapa),
                getString(R.string.cerrar_sesion)
        };

        ListView listaDeTrayecto = findViewById(R.id.lista_menu);
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, elementos);
        listaDeTrayecto.setAdapter(adaptador);
        listaDeTrayecto.setOnItemClickListener((adapterView, view, position, id) -> {
            if (position == 0) {
                abrirCoordenadas(view);
            } else if (position == 1) {
                abrirTrayectos(view);
            } else if (position == 2) {
                if (!consultandoMapa) {
                    consultandoMapa = true;
                    abrirMapaUltimoTrayecto();
                }
            } else if (position == 3) {
                finish();
            }
        });
    }

    public void abrirCoordenadas(View view) {
        Intent intent = new Intent(this, CoordenadasActivity.class);
        intent.putExtra(CoordenadasActivity.EXTRA_USUARIO, usuario.getUsername());
        startActivity(intent);
    }

    public void abrirTrayectos(View view) {
        Intent intent = new Intent(this, MisTrayectosActivity.class);
        intent.putExtra(MisTrayectosActivity.EXTRA_USUARIO, usuario.getUsername());
        startActivity(intent);
    }

    private void abrirMapaUltimoTrayecto() {
        Toast.makeText(this, R.string.buscando_ultimo_trayecto, Toast.LENGTH_SHORT).show();

        ApiClient.getService()
                .consultarTrayectos(usuario.getUsername())
                .enqueue(new Callback<TrayectoResponse>() {
                    @Override
                    public void onResponse(Call<TrayectoResponse> call,
                                           Response<TrayectoResponse> response) {
                        consultandoMapa = false;
                        TrayectoResponse datos = response.body();
                        if (response.isSuccessful() && datos != null
                                && datos.getTrayectos() != null
                                && !datos.getTrayectos().isEmpty()) {
                            Trayecto ultimo = buscarUltimoTrayecto(datos.getTrayectos());
                            if (ultimo != null) {
                                Intent intent = new Intent(
                                        MenuPrincipalActivity.this, MapaTrayectoActivity.class);
                                intent.putExtra(MapaTrayectoActivity.EXTRA_USUARIO,
                                        usuario.getUsername());
                                intent.putExtra(MapaTrayectoActivity.EXTRA_TRAYECTO,
                                        ultimo.getNombre());
                                startActivity(intent);
                                return;
                            }
                        }
                        Toast.makeText(MenuPrincipalActivity.this,
                                R.string.sin_trayectos, Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onFailure(Call<TrayectoResponse> call, Throwable t) {
                        consultandoMapa = false;
                        Toast.makeText(MenuPrincipalActivity.this,
                                R.string.error_conexion, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private Trayecto buscarUltimoTrayecto(List<Trayecto> trayectos) {
        Trayecto ultimo = null;
        for (Trayecto trayecto : trayectos) {
            if (trayecto == null || trayecto.getNombre() == null
                    || trayecto.getNombre().trim().isEmpty()) {
                continue;
            }
            if (ultimo == null) {
                ultimo = trayecto;
                continue;
            }
            String fecha = trayecto.getFechaCreacion() != null ? trayecto.getFechaCreacion() : "";
            String fechaUltimo = ultimo.getFechaCreacion() != null ? ultimo.getFechaCreacion() : "";
            int comparacion = fecha.compareTo(fechaUltimo);
            if (comparacion > 0 || (comparacion == 0 && trayecto.getId() > ultimo.getId())) {
                ultimo = trayecto;
            }
        }
        return ultimo;
    }
}
