package mx.edu.uth.appchida;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import mx.edu.uth.appchida.dto.AccesoResponse;
import mx.edu.uth.appchida.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity implements Callback<AccesoResponse> {

    private EditText variableCampoUser;
    private EditText variableCampoPassword;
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
    }

    public void ingresar(View v) {
        String usuario = variableCampoUser.getText().toString();
        String password = variableCampoPassword.getText().toString();

        if (usuario.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.campos_obligatorios, Toast.LENGTH_LONG).show();
            return;
        }

        Call<AccesoResponse> call = WebApiAdapter.getApiService()
                .validaAcceso(usuario, password);
        call.enqueue(this);
    }

    @Override
    public void onResponse(Call<AccesoResponse> call, Response<AccesoResponse> response) {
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
            Toast.makeText(this, "Error al consultar el servidor", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onFailure(Call<AccesoResponse> call, Throwable t) {
        Toast.makeText(this, "Error de conexión", Toast.LENGTH_LONG).show();
    }
}
