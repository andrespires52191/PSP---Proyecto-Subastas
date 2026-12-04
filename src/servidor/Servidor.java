package servidor;

import javax.crypto.*;
import javax.net.ssl.*;
import java.io.File;

public class Servidor {
    static int PUERTO = 7654;

    public static void main(String[] args) {
        System.out.println(new File("certificados/AlmacenSSL.jks").exists());
        System.setProperty("javax.net.ssl.keyStore", "certificados/AlmacenSSL.jks");
        System.setProperty("javax.net.ssl.keyStorePassword", "1234567");

        try {
            // Inicialización de la clave y cifrador
            KeyGenerator keygen = KeyGenerator.getInstance("AES");
            SecretKey pubKey = keygen.generateKey();

            Cipher descifradorConexion = Cipher.getInstance("AES");
            descifradorConexion.init(Cipher.DECRYPT_MODE, pubKey);

            // Inicialización del servidor SSL
            SSLServerSocketFactory fac = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
            SSLServerSocket servidor = (SSLServerSocket) fac.createServerSocket(PUERTO);

            boolean terminar = false;
            while (!terminar) {
                System.out.println("Esperando conexión cliente" );

                // Esperar a un nuevo cliente
                SSLSocket cliente = (SSLSocket) servidor.accept();

                // Arrancar un hilo para manejar el cliente
                Thread plataforma = new Thread(new Plataforma(cliente, pubKey, descifradorConexion));
                plataforma.start();
            }

            servidor.close();
            System.out.println("Fin de la conexión.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
