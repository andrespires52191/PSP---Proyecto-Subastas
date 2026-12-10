package cliente;

import modelo.Peticion;
import modelo.Puja;
import modelo.PujaEstado;
import modelo.Usuario;
import utiles.EscritorCifrado;
import utiles.LectorCifrado;

import javax.crypto.*;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.security.*;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Scanner;

public class Cliente {
    static final int PUERTO = 7654;

    private static Usuario usuarioActual; // almacenar inicio de sesión

    private static PrivateKey privSignKey;
    private static PublicKey pubSignKey;
    private static LectorCifrado lector;
    private static EscritorCifrado escritor;

    private static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) throws NoSuchAlgorithmException {
        System.setProperty("javax.net.ssl.trustStore", "certificados/UsuarioAlmacenSSL");
        System.setProperty("javax.net.ssl.trustStorePassword", "890123");

        KeyPairGenerator signKeyGen = KeyPairGenerator.getInstance("RSA");
        KeyPair signKeyPair = signKeyGen.generateKeyPair();
        privSignKey = signKeyPair.getPrivate();
        pubSignKey = signKeyPair.getPublic();

        try {
            // Inicialización del cliente SSL
            SSLSocketFactory fac = (SSLSocketFactory) SSLSocketFactory.getDefault();
            SSLSocket cliente = (SSLSocket) fac.createSocket();

            // Conexión al servidor
            cliente.connect(new InetSocketAddress("localhost", PUERTO));

            // Flujos de entrada y salida
            ObjectOutputStream oos = new ObjectOutputStream(cliente.getOutputStream());
            ObjectInputStream ois = new ObjectInputStream(cliente.getInputStream());

            // Recibir la clave de encriptación del servidor
            SecretKey aesKeyServidor = (SecretKey)
                    ois.readObject();

            // Inicialización del cifrador
            Cipher cifrador = Cipher.getInstance("AES");
            cifrador.init(Cipher.ENCRYPT_MODE, aesKeyServidor);

            // Inicialización del descifrador
            Cipher descifrador = Cipher.getInstance("AES");
            descifrador.init(Cipher.DECRYPT_MODE, aesKeyServidor);

            // Recibir clave de verificación de firma del servidor
            byte[] bytesPubSignKeyServidor = descifrador.doFinal((byte[]) ois.readObject());
            PublicKey pubSignKeyServidor = KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(bytesPubSignKeyServidor));

            // Enviar clave de verificación de firma del cliente
            byte[] bytesPubSignKey = cifrador.doFinal(pubSignKey.getEncoded());
            oos.writeObject(bytesPubSignKey);
            oos.flush();

            // Preparar utiles para la comunicación cifrada
            escritor = new EscritorCifrado(oos, privSignKey, cifrador);
            lector = new LectorCifrado(ois, pubSignKeyServidor, descifrador);

            comunicaciones();

            // Cierre de flujos y socket
            oos.close();
            ois.close();
            cliente.close();
        } catch (NoSuchPaddingException | IOException | NoSuchAlgorithmException | InvalidKeyException |
                 ClassNotFoundException | IllegalBlockSizeException | BadPaddingException | InvalidKeySpecException |
                 SignatureException e) {
            //throw new RuntimeException(e);
            e.printStackTrace();
        }
    }

    private static void comunicaciones() throws IllegalBlockSizeException, BadPaddingException, IOException, ClassNotFoundException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        final String MENU = "--- NUEVA ACCION ---\n" +
                "0. Salir\n" +
                "1. Registrar usuario\n" +
                "2. Iniciar sesión\n" +
                "3. Ver pujas\n" +
                "4. Realizar puja";

        int accion = -1;
        while (accion != 0) {
            System.out.println("Esperando acción del usuario");

            // Pedir accion al usuario
            System.out.print(MENU + "\n\nAcción: ");
            if (sc.hasNextInt()) {
                accion = sc.nextInt();
            } else {
                accion = -1; // Reiniciar acción en caso de error
            }
            sc.nextLine(); // Limpiar buffer

            // Manejar la continuación de la acción
            Peticion peticion = new Peticion(accion);
            switch (accion) {
                case 0:
                    avisarCierre(peticion);
                    break;
                case 1:
                    registrarUsuario(peticion);
                    break;
                case 2:
                    iniciarSesion(peticion);
                    break;
                case 3:
                    verPujas(peticion);
                    break;
                case 4:
                    realizarPuja(peticion);
                    break;
                default:
                    System.out.println("Acción no válida. Intenta de nuevo.");
                    break;
            }
        }
    }

    private static void avisarCierre(Peticion peticion) throws IllegalBlockSizeException, BadPaddingException, IOException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        escritor.escribir(peticion);
        System.out.println("Finalizando la conexión con el servidor.");
    }

    private static void registrarUsuario(Peticion peticion) {
        try {
            // Pedir datos del usuario
            System.out.println("Ingrese nombre de usuario:");
            String nombre = sc.nextLine();
            System.out.println("Ingrese contraseña:");
            String contrasena = sc.nextLine();

            // Actualizar la petición con los datos del usuario y enviarla al servidor
            Usuario usuario = new Usuario(nombre, contrasena);
            peticion.setUsuario(usuario);
            escritor.escribir(peticion);

            // Esperar la respuesta del servidor sobre el registro
            peticion = lector.leer();
            if (peticion.getUsuario().isRegistrado()) {
                System.out.println("Usuario registrado exitosamente.");
            } else {
                System.out.println("Error al registrar usuario.");
            }
        } catch (IOException | ClassNotFoundException | IllegalBlockSizeException | BadPaddingException |
                 NoSuchAlgorithmException | SignatureException | InvalidKeyException e) {
            //throw new RuntimeException(e);
            e.printStackTrace();
        }
    }

    private static void iniciarSesion(Peticion peticion) {
        try {
            // Pedir nombre y contraseña al usuario
            System.out.println("Ingrese nombre de usuario:");
            String nombre = sc.nextLine();
            System.out.println("Ingrese contraseña:");
            String contrasena = sc.nextLine();

            // Actualizar la petición con los datos del usuario y enviarla al servidor
            Usuario usuario = new Usuario(nombre, contrasena);
            peticion.setUsuario(usuario);
            escritor.escribir(peticion);

            // Esperar la respuesta del servidor sobre el inicio de sesión
            peticion = lector.leer();
            if (peticion.getUsuario().isIniciado()) {
                usuarioActual = peticion.getUsuario();
                System.out.println("Inicio de sesión exitoso.");
            } else {
                System.out.println("Error al iniciar sesión.");
            }
        } catch (IOException | ClassNotFoundException | IllegalBlockSizeException | BadPaddingException |
                 NoSuchAlgorithmException | SignatureException | InvalidKeyException e) {
            //throw new RuntimeException(e);
            e.printStackTrace();
        }
    }

    private static void verPujas(Peticion peticion) throws IllegalBlockSizeException, IOException, BadPaddingException, ClassNotFoundException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        // Pedir accion de ver pujas
        escritor.escribir(peticion);

        // Recibir la respuesta con las pujas actualizadas
        peticion = lector.leer();

        // Mostrar en pantalla las pujas
        System.out.println("Pujas actuales:");
        mostrarPujas(peticion.getPujas());
    }

    private static void realizarPuja(Peticion peticion) throws NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        // Rellenar la petición con el usuario actual
        if (usuarioActual == null) {
            System.out.println("Debes iniciar sesión para ver las pujas.");
            return;
        }

        try {
            // Informar al servidor que se desea realizar una puja
            escritor.escribir(peticion);

            // Recibir la respuesta con la lista de pujas actualizada
            peticion = lector.leer();
            if (peticion == null) {
                System.out.println("Error al intentar al iniciar la puja");
                return;
            }

            // Mostrar las pujas actuales al usuario
            System.out.println("--- PUJAS ACTIVAS ---");
            mostrarPujas(peticion.getPujas());

            // Pedir datos de la nueva puja al usuario
            Puja puja = pedirDatosPuja(peticion);

            if (puja == null) {
                System.out.println("Datos de puja no válidos. Acción cancelada.");
                escritor.escribir(null);
                return;
            }

            // Enviar la nueva puja al servidor
            peticion.setPuja(puja);
            escritor.escribir(peticion);

            // Esperar la resolución del servidor
            peticion = lector.leer();
            if (peticion == null) {
                System.out.println("No se recibió respuesta del servidor sobre la resolución de la puja.");
                return;
            }

            Puja pujaActualizada = peticion.getPuja();
            if (pujaActualizada == null) {
                System.out.println("No se recibió información sobre la resolución de la puja.");
                return;
            }

            PujaEstado estado = pujaActualizada.getEstado();
            System.out.println("La resolución de la puja ha sido: " + estado);
        } catch (IOException | ClassNotFoundException | IllegalBlockSizeException | BadPaddingException e) {
            //throw new RuntimeException(e);
            e.printStackTrace();
        }
    }

    private static void mostrarPujas(HashMap<Integer, Puja> pujas) {
        if (pujas == null || pujas.isEmpty()) {
            System.out.println("No hay pujas disponibles.");
        } else {
            pujas.forEach((id, puja) -> {
                System.out.println("ID Articulo: " + id + ", Importe: " + puja.getImporte() + ", Mejor Postor: " + puja.getPostor());
            });
        }
    }

    private static Puja pedirDatosPuja(Peticion peticion) {
        // Pedir idArticulo
        System.out.println("Seleccione el ID del artículo para pujar:");
        int idArticulo;
        if (!sc.hasNextInt()) {
            System.out.println("ID no válido. Acción cancelada.");
            sc.nextLine(); // Limpiar buffer
            return null;
        }
        idArticulo = sc.nextInt();
        sc.nextLine(); // Limpiar buffer

        // Pedir importe
        System.out.print("Ingrese el importe de la puja: ");
        double importe;
        if (!sc.hasNextDouble()) {
            System.out.println("Importe no válido. Acción cancelada.");
            sc.nextLine(); // Limpiar buffer
            return null;
        }
        importe = sc.nextDouble();
        sc.nextLine(); // Limpiar buffer

        return new Puja(idArticulo, importe);
    }
}
