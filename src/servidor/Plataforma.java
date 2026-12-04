package servidor;

import modelo.Peticion;
import modelo.Puja;
import modelo.PujaEstado;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.SecretKey;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

public class Plataforma implements Runnable {
    private final SSLSocket cliente;
    private final SecretKey pubKey;
    private final Cipher descifradorConexion;

    public Plataforma(SSLSocket cliente, SecretKey pubKey, Cipher descifradorConexion) {
        this.cliente = cliente;
        this.pubKey = pubKey;
        this.descifradorConexion = descifradorConexion;
    }

    @Override
    public void run() {
        try {
            // Flujos de entrada y salida
            ObjectOutputStream oos = new ObjectOutputStream(cliente.getOutputStream());
            ObjectInputStream ois = new ObjectInputStream(cliente.getInputStream());

            // Enviar la clave al cliente
            oos.writeObject(pubKey);
            oos.flush();

            comunicaciones(oos, ois);

            oos.close();
            ois.close();
            cliente.close();
        } catch (IOException | ClassNotFoundException | IllegalBlockSizeException | BadPaddingException e) {
            //throw new RuntimeException(e);
            e.printStackTrace();
        }
    }

    private void comunicaciones(ObjectOutputStream oos, ObjectInputStream ois) throws IOException, ClassNotFoundException, IllegalBlockSizeException, BadPaddingException {

        /*
        // Pedir datos de la puja al usuario
        mostrarPujas(peticion);

        System.out.println("Seleccione el ID del artículo para pujar:");
        int idArticulo = sc.nextInt();
        sc.nextLine(); // Limpiar buffer

        System.out.print("Ingrese el importe de la puja: ");
        double importe = sc.nextDouble();
        sc.nextLine(); // Limpiar buffer

        // Actualizar la petición con la nueva puja y enviarla al servidor
        peticion.setPuja(new Puja(idArticulo, importe));
        oos.writeObject(peticion);
        oos.flush();

        // Esperar la respuesta del servidor sobre la puja
        peticion = (Peticion) ois.readObject();

        // Mostrar resolución de la puja
        System.out.println(peticion.getPuja().getEstado().toString());

        break;
        */

        // Leer la petición del cliente
        Peticion peticion = (Peticion) ois.readObject();

        int accion = peticion.getAccion();
        switch (accion) {
            case 0:
                System.out.println("Cliente ha solicitado salir.");
                break;
            case 1:
                //peticion.setPujas();
                break;
            case 2:
                //peticion.setPujas();
                // Recibir la puja del cliente
                Puja puja = peticion.getPuja();

                // Procesar la puja y determinar su estado
                PujaEstado estado = pujar(puja);
                peticion.getPuja().setEstado(estado);

                // Notificar resolución al cliente
                oos.writeObject(peticion);
                oos.flush();
                break;
            default:
                // Acción no reconocida
                // Logger?
                break;
        }

        // Enviar la respuesta al cliente
        oos.writeObject(peticion);
        oos.flush();
    }

    private PujaEstado pujar(Puja puja) {
        return null;
    }

    private String leerMensaje(ObjectInputStream ois) throws IOException, ClassNotFoundException, IllegalBlockSizeException, BadPaddingException {
        byte[] mensajeRecibido = (byte[]) ois.readObject();
        return new String(descifradorConexion.doFinal(mensajeRecibido));
    }
}
