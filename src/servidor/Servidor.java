package servidor;

import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

class Servidor {
    static int PUERTO = 7654;
    static boolean CERRANDO = false;

    public static void main(String[] args) {
        // Configurar logs
        Logger logger = Logger.getLogger("MyLog");
        FileHandler fh;
        try {
            // Definir el archivo
            fh = new FileHandler("servidor.log", true);
        } catch (IOException e) {
            System.out.println("Error al iniciar la aplicación");
            return;
        }
        // No mostrar logs en el terminal
        logger.setUseParentHandlers(false);
        // Establecer el formato de los logs
        fh.setFormatter(new SimpleFormatter());
        // De momento vamos a guardar todos los logs
        logger.setLevel(Level.ALL);
        // Pasar el FileHandler al logger
        logger.addHandler(fh);

        try {
            //System.out.println(new File("certificados/AlmacenSSL.jks").exists());
            System.setProperty("javax.net.ssl.keyStore", "certificados/AlmacenSSL.jks");
            System.setProperty("javax.net.ssl.keyStorePassword", "1234567");

            // Iniciar el servidor SSL
            SSLServerSocketFactory fac = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
            SSLServerSocket serverSock = (SSLServerSocket) fac.createServerSocket(PUERTO);

            // Iniciar plataforma compartida
            Plataforma plataforma = new Plataforma();

            System.out.println("Servidor escuchando en el puerto " + PUERTO);
            int idCliente = 0;
            while (!CERRANDO) {
                // Esperar a un nuevo cliente
                SSLSocket clientSock = (SSLSocket) serverSock.accept();
                System.out.println("Atendiendo a nuevo cliente");

                // Arrancar un hilo para manejar el cliente
                Thread clientThread = new Thread(
                        new ClientThread(plataforma, clientSock),
                        "Cliente-" + (++idCliente));
                clientThread.start();
            }
            System.out.println("Servidor cerrando");

            serverSock.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
