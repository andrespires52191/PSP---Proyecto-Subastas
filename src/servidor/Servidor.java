package servidor;

import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;

class Servidor {
    static int PUERTO = 7654;
    static boolean CERRANDO = false;

    public static void main(String[] args) {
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
