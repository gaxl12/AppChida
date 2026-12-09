package mx.edu.uth.appchida.dto;

import com.google.gson.annotations.SerializedName;

public class Coordenada {
    private String latitud;
    private String longitud;

    @SerializedName(value = "fecha_registro", alternate = {"fecha_reguistro"})
    private String fechaRegistro;

    public Coordenada() {
    }

    public Coordenada(String latitud, String longitud, String fechaRegistro) {
        this.latitud = latitud;
        this.longitud = longitud;
        this.fechaRegistro = fechaRegistro;
    }

    public String getLatitud() {
        return latitud;
    }

    public void setLatitud(String latitud) {
        this.latitud = latitud;
    }

    public String getLongitud() {
        return longitud;
    }

    public void setLongitud(String longitud) {
        this.longitud = longitud;
    }

    public String getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(String fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    /**
     * Alias conservado para el código anterior que usaba el nombre con typo.
     */
    public String getFecha_reguistro() {
        return fechaRegistro;
    }

    public void setFecha_reguistro(String fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}
