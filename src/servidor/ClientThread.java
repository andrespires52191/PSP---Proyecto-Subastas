package servidor;

import modelo.Peticion;
import modelo.Puja;
import modelo.PujaEstado;
import modelo.Usuario;
import utiles.EscritorCifrado;
import utiles.LectorCifrado;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.*;
import java.util.HashMap;

class ClientThread implements Runnable {
    private final SSLSocket clientSock;
    private final GestorUsuarios gestorUsuarios;
    private final GestorPujas gestorPujas;
    private String usuarioAutenticado;
    private LectorCifrado lector;
    private EscritorCifrado escritor;

    public ClientThread(SSLSocket clientSock, GestorUsuarios gestorUsuarios, GestorPujas gestorPujas) {
        this.clientSock = clientSock;
        this.gestorUsuarios = gestorUsuarios;
        this.gestorPujas = gestorPujas;
    }

    @Override
    public void run() {
        // Empezar por los flujos de entrada y salida
        try (ObjectOutputStream oos = new ObjectOutputStream(clientSock.getOutputStream());
             ObjectInputStream ois = new ObjectInputStream(clientSock.getInputStream())) {

            boolean iniciadaComunicacionSegura = false;
            try {
                // Crear claves para cifrado híbrido
                KeyPairGenerator keygen = KeyPairGenerator.getInstance("RSA");
                keygen.initialize(2048);
                KeyPair parCiphServidor = keygen.generateKeyPair();
                PrivateKey privCiphKeyServidor = parCiphServidor.getPrivate();
                PublicKey pubCiphKeyServidor = parCiphServidor.getPublic();

                // Crear par de claves para firmar
                KeyPairGenerator rsaKeyGen = KeyPairGenerator.getInstance("RSA");
                keygen.initialize(2048);
                KeyPair parSignServidor = rsaKeyGen.generateKeyPair();
                PrivateKey privSignKeyServidor = parSignServidor.getPrivate();
                PublicKey pubSignKeyServidor = parSignServidor.getPublic();

                // Enviar la clave de encriptación asimétrica del servidor
                oos.writeObject(pubCiphKeyServidor);
                oos.flush();

                // Enviar clave de verificación de firma del servidor
                oos.writeObject(pubSignKeyServidor);
                oos.flush();

                // Recibir clave de verificación de firma del cliente
                PublicKey pubSignKeyCliente = (PublicKey) ois.readObject();

                // Recibir la clave AES y desencriptarla
                Cipher rsaDescipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
                rsaDescipher.init(Cipher.DECRYPT_MODE, privCiphKeyServidor);
                byte[] bytesAesKey = rsaDescipher.doFinal((byte[]) ois.readObject());
                SecretKey aesKey = new SecretKeySpec(bytesAesKey, "AES");

                // Preparar utiles para la comunicación cifrada
                lector = new LectorCifrado(ois, pubSignKeyCliente, aesKey);
                escritor = new EscritorCifrado(oos, privSignKeyServidor, aesKey);

                iniciadaComunicacionSegura = true;
            } catch (IOException | ClassNotFoundException | GeneralSecurityException e) {
                ServerLog.error("No se ha podido establecer conexión segura con el cliente:\n" + e.getMessage());
                // No retornar hasta cerrar el socket
            }

            if (iniciadaComunicacionSegura) {
                comunicaciones();
            }
        } catch (IOException e) {
            ServerLog.info("Error de conexión, cerrando socket:\n" + e.getMessage());
        } catch (GeneralSecurityException e) {
            ServerLog.error("Error de seguridad, cerrando socket:\n" + e.getMessage());
        }

        // Cerrar el socket cuando el cliente termina
        try {
            clientSock.close();
        } catch (IOException e) {
            ServerLog.error("Error al cerrar el socket:\n" + e.getMessage());
        }
    }

    private void comunicaciones() throws GeneralSecurityException, IOException {
        int accion = -1;
        while (!Servidor.CERRANDO && accion != 0) {
            // Recoger la petición del cliente
            ServerLog.info("Esperando petición");
            Peticion peticion = lector.leer();

            // El bucle depende de esta variable
            accion = peticion.getAccion();

            // Gestionar acción
            switch (accion) {
                case 0:
                    ServerLog.info("Finalizando conexión");
                    break;
                case 1:
                    ServerLog.info("Registrando usuario");
                    registrarUsuario(peticion);
                    break;
                case 2:
                    ServerLog.info("Iniciando sesión");
                    iniciarSesion(peticion);
                    break;
                case 3:
                    ServerLog.info("Mostrando pujas");
                    verPujas(peticion);
                    break;
                case 4:
                    ServerLog.info("Gestionando puja");
                    realizarPuja(peticion);
                    break;
                default:
                    ServerLog.info("Acción no válida (" + accion + ")");
                    break;
            }
        }
    }

    private void registrarUsuario(Peticion peticion) throws GeneralSecurityException, IOException {
        // Intentar registrar el usuario
        boolean registrado = gestorUsuarios.registrar(peticion.getUsuario());

        // Devolver el estado al cliente
        peticion.getUsuario().setRegistrado(registrado);
        escritor.escribir(peticion);
    }

    private void iniciarSesion(Peticion peticion) throws GeneralSecurityException, IOException {
        // Intentar iniciar sesión
        Usuario usuario = peticion.getUsuario();
        boolean verificado = gestorUsuarios.verificar(usuario);

        // Guardar como información del hilo en caso afirmativo
        if (verificado) {
            usuarioAutenticado = usuario.getNombre();
            ServerLog.info("Hilo asignado a usuario: " + usuarioAutenticado);
        }

        // Devolver el estado al cliente
        usuario.setVerificado(verificado);
        escritor.escribir(peticion);
    }

    private void verPujas(Peticion peticion) throws GeneralSecurityException, IOException {
        // Obtener las pujas y enviarlas al cliente
        HashMap<Integer, Puja> pujas = gestorPujas.getPujas();

        // Devolver las pujas al cliente
        peticion.setPujas(pujas);
        escritor.escribir(peticion);
    }

    private void realizarPuja(Peticion peticion) throws GeneralSecurityException, IOException {
        // Comprobar que el usuario está autentificado
        if (usuarioAutenticado == null) {
            escritor.escribir(null);
            return;
        }

        // Obtener las pujas y enviarlas al cliente
        HashMap<Integer, Puja> pujas = gestorPujas.getPujas();

        // Devolver las pujas al cliente
        peticion.setPujas(pujas);
        escritor.escribir(peticion);

        // Esperar la nueva puja del cliente
        peticion = lector.leer();
        if (peticion == null) {
            ServerLog.info("Cliente ha cancelado la acción  realizarPuja");
            return;
        }

        Puja puja = peticion.getPuja();
        if (puja == null) {
            ServerLog.warn("Cliente ha intentado realizar puja sin datos");
            escritor.escribir(null);
            return;
        }

        // Completar la puja con los datos del usuario
        puja.setPostor(usuarioAutenticado);

        // Intentar pujar
        PujaEstado nuevoEstado = gestorPujas.realizarPuja(puja);

        // Devolver el estado al cliente
        peticion.getPuja().setEstado(nuevoEstado);
        escritor.escribir(peticion);
    }
}
