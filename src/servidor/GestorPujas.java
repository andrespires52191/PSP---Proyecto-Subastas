package servidor;

import modelo.Puja;
import modelo.PujaEstado;

import java.util.HashMap;

class GestorPujas {
    private final HashMap<Integer, Puja> pujas = new HashMap<>();
    private int ultimoIdTransaccion = 0;

    public GestorPujas() {
        // Datos de ejemplo
        create(new Puja(1, 100.0));
        create(new Puja(2, 200.0));
        create(new Puja(3, 300.0));
    }

    public synchronized HashMap<Integer, Puja> getPujas() {
        // Devolver una copia, no la lista real
        HashMap<Integer, Puja> copiaPujas = new HashMap<>();
        for (Puja puja : pujas.values()) {
            Puja copia = copiar(puja);
            copiaPujas.put(copia.getIdArticulo(), copia);
        }
        return copiaPujas;
    }

    public synchronized Puja findByIdArticulo(int idArticulo) {
        Puja puja = pujas.get(idArticulo);
        return puja == null ? null : copiar(puja);
    }

    public synchronized void create(Puja puja) {
        pujas.put(puja.getIdArticulo(), copiar(puja));
    }

    public synchronized void update(Puja puja) {
        pujas.put(puja.getIdArticulo(), copiar(puja));
    }

    public synchronized PujaEstado realizarPuja(Puja puja) {
        if (puja == null) {
            return null;
        }

        // Probar pujas lentas
//        try {
//            Thread.sleep(30000);
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }

        try {
            ultimoIdTransaccion += 1;
            puja.setIdTransaccion(ultimoIdTransaccion);
            ServerLog.info("Iniciando transacción " + puja.getIdTransaccion());

            Puja mejorPuja = findByIdArticulo(puja.getIdArticulo());
            if (mejorPuja == null) {
                puja.setEstado(PujaEstado.RECHAZADA);
            } else if (puja.getImporte() > mejorPuja.getImporte()) {
                mejorPuja.setPostor(puja.getPostor());
                mejorPuja.setImporte(puja.getImporte());
                mejorPuja.setEstado(PujaEstado.ACEPTADA);
                puja.setEstado(PujaEstado.ACEPTADA);
                update(mejorPuja);
            } else {
                puja.setEstado(PujaEstado.SUPERADA);
            }

            ServerLog.info("Transacción " + puja.getIdTransaccion()
                    + ": Puja resuelta con estado " + puja.getEstado());
        } catch (Exception e) {
            ServerLog.error("Transacción " + puja.getIdTransaccion()
                    + ": Error al realizar puja:\n" + e.getMessage());
        }

        return puja.getEstado();
    }

    private static Puja copiar(Puja puja) {
        return new Puja(puja.getIdArticulo(), puja.getIdTransaccion(),
                puja.getImporte(), puja.getEstado(), puja.getPostor());
    }
}
