package modelo;

import java.io.Serializable;
import java.util.HashMap;

public class Peticion implements Serializable {
    int idTransaccion;
    int accion;
    Usuario usuario;
    Puja puja; // Para accion de pujar
    HashMap<Integer, Puja> pujas; // Para accion de listar

    public Peticion(int accion) {
        this.accion = accion;
    }

    public int getIdTransaccion() {
        return idTransaccion;
    }

    public void setIdTransaccion(int idTransaccion) {
        this.idTransaccion = idTransaccion;
    }

    public int getAccion() {
        return accion;
    }

    public void setAccion(int accion) {
        this.accion = accion;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Puja getPuja() {
        return puja;
    }

    public void setPuja(Puja puja) {
        this.puja = puja;
    }

    public HashMap<Integer, Puja> getPujas() {
        return pujas;
    }

    public void setPujas(HashMap<Integer, Puja> pujas) {
        this.pujas = pujas;
    }
}
