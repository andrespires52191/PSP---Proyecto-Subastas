package modelo;

import java.io.Serializable;

public class PaqueteFirmado implements Serializable {
    byte[] datos;
    byte[] firma;

    public PaqueteFirmado(byte[] datos, byte[] firma) {
        this.datos = datos;
        this.firma = firma;
    }

    public byte[] getDatos() {
        return datos;
    }

    public byte[] getFirma() {
        return firma;
    }
}
