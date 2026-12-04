package cliente;

import modelo.Peticion;
import modelo.Puja;
import modelo.PujaEstado;

import javax.crypto.*;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Scanner;

public class Cliente {
    static final int PUERTO = 7654;

    public static void main(String[] args) {
        System.setProperty("javax.net.ssl.trustStore", "certificados/UsuarioAlmacenSSL");
        System.setProperty("javax.net.ssl.trustStorePassword", "890123");

        try {
            // Inicialización del cliente SSL
            SSLSocketFactory fac = (SSLSocketFactory) SSLSocketFactory.getDefault();
            SSLSocket cliente = (SSLSocket) fac.createSocket();

            // Conexión al servidor
            cliente.connect(new InetSocketAddress("localhost", PUERTO));

            // Flujos de entrada y salida
            ObjectOutputStream oos = new ObjectOutputStream(cliente.getOutputStream());
            ObjectInputStream ois = new ObjectInputStream(cliente.getInputStream());

            // Iniciar cifrador con la clave recibida desde el servidor
            SecretKey key = (SecretKey) ois.readObject();
            Cipher descifradorConexion = Cipher.getInstance("AES");
            descifradorConexion.init(Cipher.ENCRYPT_MODE, key);

            // Intercambio de mensajes con el servidor
            comunicaciones(oos, ois, descifradorConexion);

            // Cierre de flujos y socket
            oos.close();
            ois.close();
            cliente.close();
        } catch (NoSuchPaddingException | IOException | NoSuchAlgorithmException | InvalidKeyException |
                 ClassNotFoundException | IllegalBlockSizeException | BadPaddingException e) {
            //throw new RuntimeException(e);
            e.printStackTrace();
        }
    }

    private static void comunicaciones(ObjectOutputStream oos, ObjectInputStream ois, Cipher descifradorConexion) throws IOException, IllegalBlockSizeException, BadPaddingException, ClassNotFoundException {
        // Leer mensajes del usuario
        Scanner sc = new Scanner(System.in);
        String menu = "Accion:\n0: Salir\n1: Ver pujas\n2: Realizar puja";
        int accion = -1;
        while (accion != 0) {
            System.out.println(menu);
            try {
                accion = sc.nextInt();
            } catch (Exception e) {
                accion = -1; // Reiniciar acción en caso de error
            }
            sc.nextLine(); // Limpiar buffer

            // Crear objeto Peticion con la acción seleccionada
            Peticion peticion = new Peticion(accion);

            // Enviar la petición al servidor
            oos.writeObject(peticion);
            oos.flush();

            peticion = (Peticion) ois.readObject();

            // Manejar la respuesta del servidor según la acción
            switch (accion) {
                case 0:
                    System.out.println("Finalizando la conexión.");
                    break;
                case 1:
                    mostrarPujas(peticion);
                    break;
                case 2:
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
                default:
                    System.out.println("Acción no válida. Intente nuevamente.");
            }
        }
    }

    private static void mostrarPujas(Peticion peticion) {
        List<Puja> pujas = peticion.getPujas();
        System.out.println("Pujas actuales:");
        for (Puja puja : pujas) {
            System.out.println(puja);
        }
    }
}
