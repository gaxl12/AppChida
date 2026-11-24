package mx.edu.uth.appchida.dto;

public class AccesoResponse {
    private boolean acceso;
    private String mensaje;
    private String username;
    private String nombre;
    private String apellidoPaterno;
    private String correoElectronico;
    private int idPerfil;
    public AccesoResponse() {
    }

    public boolean isAcceso() {
        return acceso;
    }

    public void setAcceso(boolean acceso) {
        this.acceso = acceso;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public Usuario getUsuario() {
        if (username == null) {
            return null;
        }
        return new Usuario(username, nombre, apellidoPaterno, correoElectronico,
                String.valueOf(idPerfil));
    }
}
