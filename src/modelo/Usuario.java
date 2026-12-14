package modelo;

import java.io.Serializable;

public class Usuario implements Serializable {
    String nombre;
    String email;
    String contrasena;
    boolean registrado; // Para accion de registrar
    boolean verificado; // Para accion de iniciar sesión

    public Usuario(String nombre, String email, String contrasena) {
        // Constructor de Registro
        this.nombre = nombre;
        this.email = email;
        this.contrasena = contrasena;
    }

    public Usuario(String nombre, String contrasena) {
        // Constructor de Inicio Sesión
        this.nombre = nombre;
        this.contrasena = contrasena;
    }

    public String getNombre() {
        return nombre;
    }

    public String getEmail() {
        return email;
    }

    public String getContrasena() {
        return contrasena;
    }

    public boolean isRegistrado() {
        return registrado;
    }

    public void setRegistrado(boolean registrado) {
        this.registrado = registrado;
    }

    public boolean isVerificado() {
        return verificado;
    }

    public void setVerificado(boolean verificado) {
        this.verificado = verificado;
    }
}
