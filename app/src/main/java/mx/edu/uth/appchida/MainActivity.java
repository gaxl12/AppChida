package mx.edu.uth.appchida;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import mx.edu.uth.appchida.dto.AccesoResponse;
import mx.edu.uth.appchida.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity implements Callback<AccesoResponse> {

    private EditText variableCampoUser;
    private EditText variableCampoPassword;
    private Button variableBotonEntrar;
    private ProgressBar variableCargando;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        variableCampoUser = findViewById(R.id.campoUser);
        variableCampoPassword = findViewById(R.id.campoPassword);
        variableBotonEntrar = findViewById(R.id.button);
        variableCargando = findViewById(R.id.cargando);
    }

    public void ingresar(View v) {
        String usuario = variableCampoUser.getText().toString().trim();
        String password = variableCampoPassword.getText().toString();

        if (usuario.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.campos_obligatorios, Toast.LENGTH_LONG).show();
            return;
        }

        Call<AccesoResponse> call = ApiClient.getService()
                .validaAcceso(usuario, password);
        mostrarCargando();
        call.enqueue(this);
    }

    private void mostrarCargando() {
        variableBotonEntrar.setEnabled(false);
        variableBotonEntrar.setText(R.string.validando);
        variableCargando.setVisibility(View.VISIBLE);
    }

    private void ocultarCargando() {
        variableBotonEntrar.setEnabled(true);
        variableBotonEntrar.setText(R.string.entrar);
        variableCargando.setVisibility(View.GONE);
    }

    @Override
    public void onResponse(Call<AccesoResponse> call, Response<AccesoResponse> response) {
        ocultarCargando();
        if (response.isSuccessful()) {
            AccesoResponse datos = response.body();

            if (datos != null && datos.isAcceso() && datos.getUsuario() != null) {
                Intent i = new Intent(this, MenuPrincipalActivity.class);
                i.putExtra("usuario", datos.getUsuario());
                startActivity(i);
                finish();
            } else {
                String mensaje = datos != null ? datos.getMensaje() : getString(R.string.datos_incorrectos);
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, R.string.error_servidor, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onFailure(Call<AccesoResponse> call, Throwable t) {
        ocultarCargando();
        Toast.makeText(this, R.string.error_conexion, Toast.LENGTH_LONG).show();
    }
}
