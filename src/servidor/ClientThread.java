package servidor;

import modelo.Peticion;
import modelo.Puja;
import modelo.PujaEstado;
import modelo.Usuario;
import utiles.EscritorCifrado;
import utiles.LectorCifrado;

import javax.crypto.*;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.*;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;

class ClientThread implements Runnable {
    private final Plataforma plataforma;
    private String usuarioAutenticado;

    private final SSLSocket clientSock;
    private final SecretKey aesKey;
    private final Cipher cifrador;
    private final Cipher descifrador;
    private final KeyPair rsaKeyPair;
    private LectorCifrado lector;
    private EscritorCifrado escritor;

    public ClientThread(Plataforma plataforma, SSLSocket clientSock) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException {
        // Crear par de claves
        KeyPairGenerator rsaKeyGen = KeyPairGenerator.getInstance("RSA");
        KeyPair rsaKeyPair = rsaKeyGen.generateKeyPair();

        // Iniciar la clave para el cifrado
        KeyGenerator aesKeyGen = KeyGenerator.getInstance("AES");
        SecretKey aesKey = aesKeyGen.generateKey();

        // Iniciar el cifrador
        Cipher cifrador = Cipher.getInstance("AES");
        cifrador.init(Cipher.ENCRYPT_MODE, aesKey);

        // Iniciar el descifrador
        Cipher descifrador = Cipher.getInstance("AES");
        descifrador.init(Cipher.DECRYPT_MODE, aesKey);

        this.plataforma = plataforma;
        this.clientSock = clientSock;
        this.rsaKeyPair = rsaKeyPair;
        this.aesKey = aesKey;
        this.cifrador = cifrador;
        this.descifrador = descifrador;
    }

    @Override
    public void run() {
        try {
            // Flujos de entrada y salida
            ObjectOutputStream oos = new ObjectOutputStream(clientSock.getOutputStream());
            ObjectInputStream ois = new ObjectInputStream(clientSock.getInputStream());

            // Enviar la clave de encriptación del servidor
            oos.writeObject(aesKey);
            oos.flush();

            // Enviar clave de verificación de firma del servidor
            byte[] bytesPubSignKeyServidor = cifrador.doFinal(rsaKeyPair.getPublic().getEncoded());
            oos.writeObject(bytesPubSignKeyServidor);
            oos.flush();

            // Recibir clave de verificación de firma del cliente
            byte[] bytesPubSignKeyCliente = descifrador.doFinal((byte[]) ois.readObject());
            PublicKey pubSignKeyCliente = KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(bytesPubSignKeyCliente));

            // Preparar utiles para la comunicación cifrada
            lector = new LectorCifrado(ois, pubSignKeyCliente, descifrador);
            escritor = new EscritorCifrado(oos, rsaKeyPair.getPrivate(), cifrador);

            comunicaciones();

            oos.close();
            ois.close();
            clientSock.close();
        } catch (IOException | IllegalBlockSizeException | BadPaddingException | ClassNotFoundException |
                 InvalidKeyException | NoSuchAlgorithmException | SignatureException | InvalidKeySpecException e) {
            //throw new RuntimeException(e);
            //e.printStackTrace();
            System.out.println(e.getMessage());
        }
    }

    private void comunicaciones() throws IllegalBlockSizeException, IOException, BadPaddingException, ClassNotFoundException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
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

    private void realizarPuja(Peticion peticion) throws IllegalBlockSizeException, BadPaddingException, IOException, ClassNotFoundException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        // Comprobar que el usuario esta autentificado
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
            System.out.println("Cliente sin puja ha intentado realizar puja " + Thread.currentThread().getName());
            escritor.escribir(null);
            return;
        }

        // Asignar el usuario a la puja
        puja.setPostor(usuarioAutenticado);

        // Intentar pujar
        PujaEstado nuevoEstado = plataforma.realizarPuja(puja);

        // Devolver el estado al cliente
        peticion.getPuja().setEstado(nuevoEstado);
        escritor.escribir(peticion);
    }
}
