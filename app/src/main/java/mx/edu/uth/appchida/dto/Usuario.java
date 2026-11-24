package mx.edu.uth.appchida.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class Usuario implements Serializable {

    @SerializedName(value = "username", alternate = {"user", "usuario"})
    private String username;
    private String nombre;

    @SerializedName(value = "apellidoPaterno", alternate = {"apellido", "paterno", "apellido_paterno"})
    private String apellidoPaterno;

    @SerializedName(value = "correo", alternate = {"email", "correoElectronico"})
    private String correo;

    @SerializedName(value = "idPerfil", alternate = {"id_perfil", "perfilId", "idperfil"})
    private String idPerfil;

    public Usuario(String username, String nombre, String apellidoPaterno,
                   String correo, String idPerfil) {
        this.username = username;
        this.nombre = nombre;
        this.apellidoPaterno = apellidoPaterno;
        this.correo = correo;
        this.idPerfil = idPerfil;
    }

    public String getUsername() {
        return username;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellidoPaterno() {
        return apellidoPaterno;
    }

    public String getCorreo() {
        return correo;
    }

    public String getIdPerfil() {
        return idPerfil;
    }
}
