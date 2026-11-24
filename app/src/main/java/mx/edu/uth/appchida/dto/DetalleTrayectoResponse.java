package mx.edu.uth.appchida.dto;

import java.util.List;

public class DetalleTrayectoResponse {
    private boolean encontrado;
    private String mensaje;

    private List<Coordenada> coordenadas;

    public DetalleTrayectoResponse (){

    }
    public DetalleTrayectoResponse(boolean encontrado, String mensaje, List<Coordenada> coordenadaList){
        this.encontrado = encontrado;
        this.mensaje = mensaje;
        this.coordenadas = coordenadaList;
    }


    public boolean isEncontrado() {
        return encontrado;
    }

    public void setEncontrado(boolean encontrado) {
        this.encontrado = encontrado;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public List<Coordenada> getCoordenadas() {
        return coordenadas;
    }

    public void setCoordenadas(List<Coordenada> coordenadaList) {
        this.coordenadas = coordenadaList;
    }
}
