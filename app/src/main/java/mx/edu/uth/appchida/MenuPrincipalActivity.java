package mx.edu.uth.appchida;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import mx.edu.uth.appchida.dto.Usuario;

public class MenuPrincipalActivity extends AppCompatActivity {

    private Usuario usuario;
    private ListView listaDeTrayecto;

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

        ((TextView) findViewById(R.id.textoUsuario)).setText(getString(R.string.username, usuario.getUsername()));
        ((TextView) findViewById(R.id.textoNombre)).setText(getString(R.string.nombre, usuario.getNombre()));
        ((TextView) findViewById(R.id.textoApellido)).setText(getString(R.string.apellido, usuario.getApellidoPaterno()));
        ((TextView) findViewById(R.id.textoCorreo)).setText(getString(R.string.correo, usuario.getCorreo()));
        ((TextView) findViewById(R.id.textoPerfil)).setText(getString(R.string.perfil, usuario.getIdPerfil()));

        String[] elementos = new String[]{
                getString(R.string.registrar_coordenadas),
                getString(R.string.ver_trayectos)
        };
        listaDeTrayecto = findViewById(R.id.lista_menu);
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, elementos);
        listaDeTrayecto.setAdapter(adaptador);
        listaDeTrayecto.setOnItemClickListener((adapterView, view, position, id) -> {
            if (position == 0) {
                abrirCoordenadas(view);
            } else if (position == 1) {
                abrirTrayectos(view);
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
}
