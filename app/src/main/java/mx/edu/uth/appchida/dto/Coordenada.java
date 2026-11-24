package mx.edu.uth.appchida.dto;

import com.google.gson.annotations.SerializedName;

public class Coordenada {
    private String latitud;
    private String longitud;
    @SerializedName(value = "fecha_registro", alternate = {"fecha_reguistro"})
    private String fecha_reguistro;

    public Coordenada(){

    }
    public Coordenada(String latitud, String longitud, String fecha_reguistro){
        this.latitud = latitud;
        this.longitud = longitud;
        this.fecha_reguistro = fecha_reguistro;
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
    public String getFecha_reguistro() {
        return fecha_reguistro;
    }
    public void setFecha_reguistro(String fecha_reguistro) {
        this.fecha_reguistro = fecha_reguistro;
    }
}
