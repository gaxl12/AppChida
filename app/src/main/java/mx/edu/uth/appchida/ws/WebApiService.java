package mx.edu.uth.appchida.ws;

import mx.edu.uth.appchida.dto.AccesoResponse;
import mx.edu.uth.appchida.dto.DetalleTrayectoResponse;
import mx.edu.uth.appchida.dto.EliminarTrayectoResponse;
import mx.edu.uth.appchida.dto.TrayectoResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface WebApiService {

    @GET("login.php")
    Call<AccesoResponse> validaAcceso(
            @Query("user") String username,
            @Query("pass") String password
    );

    @GET("listar_trayectos.php")
    Call<TrayectoResponse> consultarTrayectos(
            @Query("usuario") String usuario
    );

    @GET("obtener_coordenadas.php")
    Call<DetalleTrayectoResponse> getCoordenadas(
            @Query("usuario") String usuario,
            @Query("trayecto") String trayecto
    );

    @GET("eliminar_trayecto.php")
    Call<EliminarTrayectoResponse> eliminarTrayecto(
            @Query("usuario") String usuario,
            @Query("trayecto") String trayecto
    );

}
