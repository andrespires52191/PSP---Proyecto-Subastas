package servidor;

import modelo.Peticion;
import modelo.Puja;
import modelo.PujaEstado;
import modelo.Usuario;
import utiles.EscritorCifrado;
import utiles.LectorCifrado;

import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.*;
import java.util.HashMap;

class ClientThread implements Runnable {
    private final Plataforma plataforma;
    private final SSLSocket clientSock;
    private String usuarioAutenticado;
    private LectorCifrado lector;
    private EscritorCifrado escritor;

    public ClientThread(Plataforma plataforma, SSLSocket clientSock) {
        this.plataforma = plataforma;
        this.clientSock = clientSock;
    }

    @Override
    public void run() {
        // Empezar por los flujos de entrada y salida
        try (ObjectOutputStream oos = new ObjectOutputStream(clientSock.getOutputStream());
             ObjectInputStream ois = new ObjectInputStream(clientSock.getInputStream())) {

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

            comunicaciones();
        } catch (IOException | IllegalBlockSizeException | BadPaddingException | ClassNotFoundException |
                 InvalidKeyException | NoSuchAlgorithmException | SignatureException |
                 InterruptedException | NoSuchPaddingException e) {
            System.out.println(e.getMessage());
        }

        // Cerrar el socket cuando el cliente termina
        try {
            clientSock.close();
        } catch (IOException ex) {
            System.out.println("Error al cerrar el socket de " + Thread.currentThread().getName());
        }
    }

    private void comunicaciones() throws IllegalBlockSizeException, IOException, BadPaddingException, ClassNotFoundException, NoSuchAlgorithmException, SignatureException, InvalidKeyException, InterruptedException {
        int accion = -1;
        while (!Servidor.CERRANDO && accion != 0) {
            // Leer la petición del cliente
            System.out.println("Esperando petición de " + Thread.currentThread().getName());
            Peticion peticion = lector.leer();

            // Asignar id de transacción
            peticion.setIdTransaccion(plataforma.solicitarIdTransaccion());

            // Gestionar accion
            accion = peticion.getAccion();
            switch (peticion.getAccion()) {
                case 0:
                    System.out.println("Finalizando conexión con " + Thread.currentThread().getName());
                    break;
                case 1:
                    System.out.println("Registrando usuario de " + Thread.currentThread().getName());
                    registrarUsuario(peticion);
                    break;
                case 2:
                    System.out.println("Iniciando sesión de " + Thread.currentThread().getName());
                    iniciarSesion(peticion);
                    break;
                case 3:
                    System.out.println("Mostrando pujas a " + Thread.currentThread().getName());
                    verPujas(peticion);
                    break;
                case 4:
                    System.out.println("Gestionando puja de " + Thread.currentThread().getName());
                    realizarPuja(peticion);
                    break;
                default:
                    System.out.println("Acción no válida (" + accion + ") de " + Thread.currentThread().getName());
                    break;
            }

            System.out.println();
        }
    }

    private void registrarUsuario(Peticion peticion) throws IllegalBlockSizeException, BadPaddingException, IOException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        // Intentar registrar el usuario
        boolean registrado = plataforma.registrarUsuario(peticion.getUsuario());

        // Devolver el estado al cliente
        peticion.getUsuario().setRegistrado(registrado);
        escritor.escribir(peticion);
    }

    private void iniciarSesion(Peticion peticion) throws IllegalBlockSizeException, BadPaddingException, IOException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        // Intentar iniciar sesión
        Usuario usuario = peticion.getUsuario();
        boolean iniciado = plataforma.iniciarSesion(usuario);

        // Guardar como información del hilo en caso afirmativo
        if (iniciado) {
            usuarioAutenticado = usuario.getNombre();
        }

        // Devolver el estado al cliente
        usuario.setIniciado(iniciado);
        escritor.escribir(peticion);
    }

    private void verPujas(Peticion peticion) throws IllegalBlockSizeException, BadPaddingException, IOException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        // Obtener las pujas y enviarlas al cliente
        HashMap<Integer, Puja> pujas = plataforma.getPujas();

        // Devolver las pujas al cliente
        peticion.setPujas(pujas);
        escritor.escribir(peticion);
    }

    private void realizarPuja(Peticion peticion) throws IllegalBlockSizeException, BadPaddingException, IOException, ClassNotFoundException, NoSuchAlgorithmException, SignatureException, InvalidKeyException, InterruptedException {
        // Comprobar que el usuario está autentificado
        if (usuarioAutenticado == null) {
            escritor.escribir(null);
            return;
        }

        // Obtener las pujas y enviarlas al cliente
        HashMap<Integer, Puja> pujas = plataforma.getPujas();

        // Devolver las pujas al cliente
        peticion.setPujas(pujas);
        escritor.escribir(peticion);

        // Esperar la nueva puja del cliente
        peticion = lector.leer();
        if (peticion == null) {
            System.out.println("Cliente ha cancelado la acción" + Thread.currentThread().getName());
            return;
        }

        Puja puja = peticion.getPuja();
        if (puja == null) {
            System.out.println("Cliente ha intentado realizar puja sin datos " + Thread.currentThread().getName());
            escritor.escribir(null);
            return;
        }

        // Completar la puja con los datos del usuario
        puja.setPostor(usuarioAutenticado);

        // Intentar pujar
        PujaEstado nuevoEstado = plataforma.realizarPuja(puja);

        // Devolver el estado al cliente
        peticion.getPuja().setEstado(nuevoEstado);
        escritor.escribir(peticion);
    }
}
