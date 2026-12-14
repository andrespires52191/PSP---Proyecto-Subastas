package modelo;

import java.io.Serializable;

public class Puja implements Serializable {
    int idArticulo;
    int idTransaccion;
    double importe;
    PujaEstado estado;
    String postor = "-";

    public Puja(int idArticulo, int idTransaccion, double importe, PujaEstado estado, String postor) {
        this.idArticulo = idArticulo;
        this.idTransaccion = idTransaccion;
        this.importe = importe;
        this.estado = estado;
        this.postor = postor;
    }

    public Puja(int idArticulo, double importe) {
        this.idArticulo = idArticulo;
        this.importe = importe;
        this.estado = PujaEstado.PENDIENTE;
    }

    public int getIdArticulo() {
        return idArticulo;
    }

    public void setIdArticulo(int idArticulo) {
        this.idArticulo = idArticulo;
    }

    public int getIdTransaccion() {
        return idTransaccion;
    }

    public void setIdTransaccion(int idTransaccion) {
        this.idTransaccion = idTransaccion;
    }

    public double getImporte() {
        return importe;
    }

    public void setImporte(double importe) {
        this.importe = importe;
    }

    public PujaEstado getEstado() {
        return estado;
    }

    public void setEstado(PujaEstado estado) {
        this.estado = estado;
    }

    public String getPostor() {
        return postor;
    }

    public void setPostor(String postor) {
        this.postor = postor;
    }

    @Override
    public String toString() {
        return "Puja{" +
                "idArticulo=" + idArticulo +
                ", importe=" + importe +
                '}';
    }
}
