package mx.edu.uth.appchida;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import mx.edu.uth.appchida.adapter.TrayectoAdapter;
import mx.edu.uth.appchida.dto.EliminarTrayectoResponse;
import mx.edu.uth.appchida.dto.RenombrarTrayectoResponse;
import mx.edu.uth.appchida.dto.Trayecto;
import mx.edu.uth.appchida.dto.TrayectoResponse;
import mx.edu.uth.appchida.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MisTrayectosActivity extends AppCompatActivity {

    static final String EXTRA_USUARIO = "usuario";

    private RecyclerView rvTrayectos;
    private ProgressBar progress;
    private TextView tvMensaje;
    private EditText etBuscar;
    private ImageButton btnOrdenar;
    private TrayectoAdapter adapter;
    private final List<Trayecto> listaOriginal = new ArrayList<>();
    private final List<Trayecto> listaFiltrada = new ArrayList<>();
    private String usuario;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.lista_trayectos_activity);

        rvTrayectos = findViewById(R.id.rvTrayectos);
        progress = findViewById(R.id.progress);
        tvMensaje = findViewById(R.id.tvMensaje);
        etBuscar = findViewById(R.id.etBuscarTrayecto);
        btnOrdenar = findViewById(R.id.btnOrdenarTrayectos);

        usuario = getIntent().getStringExtra(EXTRA_USUARIO);
        if (usuario == null || usuario.trim().isEmpty()) {
            finish();
            return;
        }

        rvTrayectos.setLayoutManager(new LinearLayoutManager(this));
        rvTrayectos.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new TrayectoAdapter(listaFiltrada, new TrayectoAdapter.OnTrayectoActionListener() {
            @Override
            public void onSeleccionar(Trayecto trayecto) {
                abrirMapa(trayecto);
            }

            @Override
            public void onRenombrar(Trayecto trayecto) {
                mostrarDialogoRenombrar(trayecto);
            }

            @Override
            public void onEliminar(Trayecto trayecto) {
                mostrarDialogoEliminar(trayecto);
            }
        });
        rvTrayectos.setAdapter(adapter);

        configurarBuscador();
        configurarOrdenamiento();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarTrayectos();
    }

    private void cargarTrayectos() {
        tvMensaje.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);

        ApiClient.getService()
                .consultarTrayectos(usuario)
                .enqueue(new Callback<TrayectoResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<TrayectoResponse> call,
                                           @NonNull Response<TrayectoResponse> response) {
                        progress.setVisibility(View.GONE);
                        TrayectoResponse body = response.body();

                        if (!response.isSuccessful() || body == null) {
                            listaOriginal.clear();
                            listaFiltrada.clear();
                            adapter.actualizarLista(listaFiltrada);
                            mostrarMensaje(getString(R.string.error_consultar_trayectos, response.code()));
                            return;
                        }

                        List<Trayecto> trayectos = body.getTrayectos();
                        if (trayectos == null || trayectos.isEmpty()) {
                            listaOriginal.clear();
                            listaFiltrada.clear();
                            adapter.actualizarLista(listaFiltrada);
                            mostrarMensaje(getString(R.string.sin_trayectos));
                            return;
                        }

                        listaOriginal.clear();
                        listaOriginal.addAll(trayectos);
                        filtrarLista(etBuscar.getText().toString());
                    }

                    @Override
                    public void onFailure(@NonNull Call<TrayectoResponse> call,
                                          @NonNull Throwable t) {
                        progress.setVisibility(View.GONE);
                        listaOriginal.clear();
                        listaFiltrada.clear();
                        adapter.actualizarLista(listaFiltrada);
                        mostrarMensaje(getString(R.string.error_conexion));
                    }
                });
    }

    private void configurarBuscador() {
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarLista(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void filtrarLista(String texto) {
        listaFiltrada.clear();
        if (texto == null || texto.trim().isEmpty()) {
            listaFiltrada.addAll(listaOriginal);
        } else {
            String busqueda = texto.toLowerCase().trim();
            for (Trayecto trayecto : listaOriginal) {
                if (trayecto.getNombre() != null
                        && trayecto.getNombre().toLowerCase().contains(busqueda)) {
                    listaFiltrada.add(trayecto);
                }
            }
        }

        adapter.actualizarLista(listaFiltrada);

        if (listaOriginal.isEmpty()) {
            return;
        }
        if (listaFiltrada.isEmpty()) {
            mostrarMensaje(getString(R.string.sin_resultados_busqueda));
        } else {
            tvMensaje.setVisibility(View.GONE);
        }
    }

    private void configurarOrdenamiento() {
        btnOrdenar.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, btnOrdenar);
            popup.getMenu().add(0, 1, 0, R.string.mas_recientes);
            popup.getMenu().add(0, 2, 1, R.string.mas_antiguos);
            popup.getMenu().add(0, 3, 2, R.string.nombre_az);
            popup.setOnMenuItemClickListener(item -> {
                switch (item.getItemId()) {
                    case 1:
                        Collections.sort(listaFiltrada, (a, b) -> {
                            String f1 = a.getFechaCreacion() != null ? a.getFechaCreacion() : "";
                            String f2 = b.getFechaCreacion() != null ? b.getFechaCreacion() : "";
                            return f2.compareTo(f1);
                        });
                        break;
                    case 2:
                        Collections.sort(listaFiltrada, (a, b) -> {
                            String f1 = a.getFechaCreacion() != null ? a.getFechaCreacion() : "";
                            String f2 = b.getFechaCreacion() != null ? b.getFechaCreacion() : "";
                            return f1.compareTo(f2);
                        });
                        break;
                    case 3:
                        Collections.sort(listaFiltrada, (a, b) -> {
                            String n1 = a.getNombre() != null ? a.getNombre() : "";
                            String n2 = b.getNombre() != null ? b.getNombre() : "";
                            return n1.compareToIgnoreCase(n2);
                        });
                        break;
                    default:
                        return true;
                }
                adapter.actualizarLista(listaFiltrada);
                return true;
            });
            popup.show();
        });
    }

    private void mostrarDialogoRenombrar(Trayecto trayecto) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(trayecto.getNombre());
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle(R.string.renombrar_trayecto)
                .setMessage(R.string.renombrar_trayecto_mensaje)
                .setView(input)
                .setPositiveButton(R.string.guardar, (dialog, which) -> {
                    String nuevoNombre = input.getText().toString().trim();
                    if (!nuevoNombre.isEmpty() && !nuevoNombre.equals(trayecto.getNombre())) {
                        renombrarTrayectoEnServidor(trayecto, nuevoNombre);
                    }
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void renombrarTrayectoEnServidor(Trayecto trayecto, String nuevoNombre) {
        ApiClient.getService()
                .renombrarTrayecto(usuario, trayecto.getNombre(), nuevoNombre)
                .enqueue(new Callback<RenombrarTrayectoResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<RenombrarTrayectoResponse> call,
                                           @NonNull Response<RenombrarTrayectoResponse> response) {
                        RenombrarTrayectoResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isRenombrado()) {
                            String mensaje = body.getMensaje() != null
                                    ? body.getMensaje() : getString(R.string.trayecto_renombrado);
                            Toast.makeText(MisTrayectosActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                            cargarTrayectos();
                        } else {
                            String mensaje = body != null && body.getMensaje() != null
                                    ? body.getMensaje() : getString(R.string.error_renombrar_trayecto);
                            Toast.makeText(MisTrayectosActivity.this, mensaje, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<RenombrarTrayectoResponse> call,
                                          @NonNull Throwable t) {
                        Toast.makeText(MisTrayectosActivity.this,
                                R.string.error_conexion, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void mostrarDialogoEliminar(Trayecto trayecto) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.eliminar_trayecto)
                .setMessage(getString(R.string.confirmar_eliminar_trayecto, trayecto.getNombre()))
                .setPositiveButton(R.string.eliminar, (dialog, which) ->
                        eliminarTrayectoEnServidor(trayecto))
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void eliminarTrayectoEnServidor(Trayecto trayecto) {
        ApiClient.getService()
                .eliminarTrayecto(usuario, trayecto.getNombre())
                .enqueue(new Callback<EliminarTrayectoResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<EliminarTrayectoResponse> call,
                                           @NonNull Response<EliminarTrayectoResponse> response) {
                        EliminarTrayectoResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isEliminado()) {
                            String mensaje = body.getMensaje() != null
                                    ? body.getMensaje() : getString(R.string.trayecto_eliminado);
                            Toast.makeText(MisTrayectosActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                            cargarTrayectos();
                        } else {
                            String mensaje = body != null && body.getMensaje() != null
                                    ? body.getMensaje() : getString(R.string.error_eliminar_trayecto, response.code());
                            Toast.makeText(MisTrayectosActivity.this, mensaje, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<EliminarTrayectoResponse> call,
                                          @NonNull Throwable t) {
                        Toast.makeText(MisTrayectosActivity.this,
                                R.string.error_conexion, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void abrirMapa(Trayecto trayecto) {
        Intent intent = new Intent(this, MapaTrayectoActivity.class);
        intent.putExtra(MapaTrayectoActivity.EXTRA_USUARIO, usuario);
        intent.putExtra(MapaTrayectoActivity.EXTRA_TRAYECTO, trayecto.getNombre());
        startActivity(intent);
    }

    private void mostrarMensaje(String texto) {
        tvMensaje.setText(texto);
        tvMensaje.setVisibility(View.VISIBLE);
    }
}
