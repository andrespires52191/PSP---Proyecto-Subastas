package modelo;

import java.io.Serializable;

public class Puja implements Serializable {
    int idArticulo;
    double importe;
    PujaEstado estado;

    public Puja(int idArticulo, double importe) {
        this.idArticulo = idArticulo;
        this.importe = importe;
        this.estado = PujaEstado.PENDIENTE;
    }

    @Override
    public String toString() {
        return "Puja{" +
                "idArticulo=" + idArticulo +
                ", importe=" + importe +
                '}';
    }

    public int getIdArticulo() {
        return idArticulo;
    }

    public void setIdArticulo(int idArticulo) {
        this.idArticulo = idArticulo;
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
}
