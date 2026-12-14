package servidor;

import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.security.GeneralSecurityException;

class Servidor {
    static int PUERTO = 7654;
    static boolean CERRANDO = false;

    public static void main(String[] args) {
        // Configurar logs
        try {
            ServerLog.iniciar("servidor.log");
        } catch (IOException e) {
            // Este mensaje se mostrará, pero no se guardará porque el FileHandler ha fallado
            ServerLog.error("Error al iniciar la aplicación");
            return;
        }

        // Iniciar plataforma compartida
        GestorUsuarios gestorUsuarios;
        GestorPujas gestorPujas;
        try {
            gestorUsuarios = new GestorUsuarios();
            gestorPujas = new GestorPujas();
        } catch (GeneralSecurityException e) {
            ServerLog.error("Error al iniciar la plataforma:\n" + e.getMessage());
            return;
        }

        // Configurar los sockets SSL
        //System.out.println(new File("certificados/AlmacenSSL.jks").exists());
        System.setProperty("javax.net.ssl.keyStore", "certificados/AlmacenSSL.jks");
        System.setProperty("javax.net.ssl.keyStorePassword", "1234567");
        SSLServerSocketFactory fac = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
        SSLServerSocket serverSock;
        try {
            serverSock = (SSLServerSocket) fac.createServerSocket(PUERTO);
        } catch (IOException e) {
            ServerLog.error("Error al crear SSLServerSocket:\n" + e.getMessage());
            return;
        }

        ServerLog.warn("Servidor escuchando en el puerto " + PUERTO);
        int idCliente = 0;
        while (!CERRANDO) {
            // Esperar a un nuevo cliente
            SSLSocket clientSock;
            try {
                clientSock = (SSLSocket) serverSock.accept();
            } catch (IOException e) {
                ServerLog.info("Error al crear conexión con cliente:\n" + e.getMessage());
                continue;
            }

            // Arrancar un hilo para manejar el cliente
            ServerLog.info("Atendiendo a nuevo cliente");
            Thread clientThread = new Thread(new ClientThread(clientSock, gestorUsuarios, gestorPujas), "Cliente-" + (++idCliente));
            clientThread.start();
        }

        ServerLog.warn("Servidor cerrando");
    }
}
