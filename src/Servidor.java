import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import java.io.IOException;

public class Servidor {
    static int puerto = 6000;

    public static void main(String[] args) throws IOException {
        SSLServerSocketFactory sfact = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
        SSLServerSocket servidorSSL = (SSLServerSocket) sfact.createServerSocket(puerto);

        servidorSSL.close();
    }
}

class Plataforma implements Runnable {
    @Override
    public void run() {

    }
}
