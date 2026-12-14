package cliente;

import modelo.Peticion;
import modelo.Puja;
import modelo.Usuario;
import utiles.EscritorCifrado;
import utiles.LectorCifrado;
import utiles.ValidadorCampos;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.security.*;
import java.util.HashMap;
import java.util.Scanner;

class Cliente {
    private static final Scanner sc = new Scanner(System.in);

    private static final int PUERTO = 7654;
    private static Usuario usuarioActual; // almacenar inicio de sesión
    private static LectorCifrado lector;
    private static EscritorCifrado escritor;

    public static void main(String[] args) {
        // Configurar logs
        try {
            ClientLog.iniciar("cliente.log");
        } catch (IOException e) {
            // Este error no se podrá guardar
            System.out.println("Error al iniciar la aplicación.");
            return;
        }

        // Inicialización del cliente SSL
        System.setProperty("javax.net.ssl.trustStore", "certificados/UsuarioAlmacenSSL");
        System.setProperty("javax.net.ssl.trustStorePassword", "890123");
        SSLSocketFactory fac = (SSLSocketFactory) SSLSocketFactory.getDefault();
        try (SSLSocket conexion = (SSLSocket) fac.createSocket()) {
            // Conexión al servidor
            conexion.connect(new InetSocketAddress("localhost", PUERTO));

            // Flujos de entrada y salida
            try (ObjectOutputStream oos = new ObjectOutputStream(conexion.getOutputStream());
                 ObjectInputStream ois = new ObjectInputStream(conexion.getInputStream())) {

                // Generar claves de firmado
                KeyPairGenerator signKeyGen = KeyPairGenerator.getInstance("RSA");
                KeyPair signKeyPair = signKeyGen.generateKeyPair();
                PrivateKey privSignKey = signKeyPair.getPrivate();
                PublicKey pubSignKey = signKeyPair.getPublic();

                // Generar clave AES
                KeyGenerator keyGenAES = KeyGenerator.getInstance("AES");
                keyGenAES.init(128);
                SecretKey aesKey = keyGenAES.generateKey();

                // Recibir clave de cifrado del RSA servidor
                PublicKey pubCiphKeyServidor = (PublicKey) ois.readObject();

                // Recibir clave de verificación de firma del servidor
                PublicKey pubSignKeyServidor = (PublicKey) ois.readObject();

                // Enviar clave de verificación de firma del cliente
                oos.writeObject(pubSignKey);
                oos.flush();

                // Enviar la clave de encriptación al servidor
                Cipher rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
                rsaCipher.init(Cipher.ENCRYPT_MODE, pubCiphKeyServidor);
                byte[] claveAESCifrada = rsaCipher.doFinal(aesKey.getEncoded());
                oos.writeObject(claveAESCifrada);
                oos.flush();

                // Preparar utiles para la comunicación cifrada
                escritor = new EscritorCifrado(oos, privSignKey, aesKey);
                lector = new LectorCifrado(ois, pubSignKeyServidor, aesKey);

                comunicaciones();
            }

            System.out.println("Finalizando cliente");
        } catch (IOException e) {
            ClientLog.error("Error de conexión, cerrando aplicación:\n" + e.getMessage());
            System.out.println("Error de conexión, cerrando aplicación");
        } catch (GeneralSecurityException e) {
            ClientLog.error("Error de seguridad, cerrando aplicación:\n" + e.getMessage());
            System.out.println("Error de seguridad, cerrando aplicación");
        } catch (Exception e) {
            ClientLog.error("Error inesperado, cerrando aplicación:\n" + e.getMessage());
            System.out.println("Error inesperado, cerrando aplicación");
        }
    }

    private static void comunicaciones() throws IOException, GeneralSecurityException {
        final String MENU = "--- NUEVA ACCION ---\n" +
                "0. Salir\n" +
                "1. Registrar usuario\n" +
                "2. Iniciar sesión\n" +
                "3. Ver pujas\n" +
                "4. Realizar puja";

        int accion = -1;
        while (accion != 0) {
            // Pedir accion al usuario
            System.out.print(MENU + "\n\nAcción: ");
            accion = sc.hasNextInt() ? sc.nextInt() : -1;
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
                    System.out.println("Acción no válida. Intenta de nuevo");
                    break;
            }
            System.out.println();
        }
    }

    private static void avisarCierre(Peticion peticion) throws IOException, GeneralSecurityException {
        escritor.escribir(peticion);
        System.out.println("Finalizando la conexión con el servidor");
    }

    private static void registrarUsuario(Peticion peticion) throws IOException, GeneralSecurityException {
        // Pedir datos del usuario
        System.out.print("Nombre de usuario (5-15 caracteres): ");
        String nombre = sc.nextLine();
        if (!ValidadorCampos.validarNombre(nombre)) {
            System.out.println("El nombre debe tener entre 5 y 15 caracteres, que comience con una letra o número y luego puede continuar con \"_\" or \"-\".");
            return;
        }

        System.out.print("Email (obligatorio): ");
        String email = sc.nextLine();
        if (!ValidadorCampos.validarEmail(email)) {
            System.out.println("Email con formato no válido.");
            return;
        }

        System.out.print("Contraseña (8 o más caracteres, mayúsculas, minúsculas y números): ");
        String contrasena = sc.nextLine();
        if (!ValidadorCampos.validarContrasena(contrasena)) {
            System.out.println("La contraseña no cumple con los requisitos.");
            return;
        }

        // Actualizar la petición con los datos del usuario y enviarla al servidor
        Usuario usuario = new Usuario(nombre, email, contrasena);
        peticion.setUsuario(usuario);
        escritor.escribir(peticion);

        // Esperar la respuesta del servidor sobre el registro
        peticion = lector.leer();
        if (peticion.getUsuario().isRegistrado()) {
            System.out.println("Usuario registrado exitosamente");
        } else {
            System.out.println("Error al registrar usuario");
        }
    }

    private static void iniciarSesion(Peticion peticion) throws IOException, GeneralSecurityException {
        // Pedir nombre y contraseña al usuario
        System.out.print("Nombre de usuario: ");
        String nombre = sc.nextLine();
        System.out.print("Contraseña: ");
        String contrasena = sc.nextLine();

        // Actualizar la petición con los datos del usuario y enviarla al servidor
        Usuario usuario = new Usuario(nombre, contrasena);
        peticion.setUsuario(usuario);
        escritor.escribir(peticion);

        // Esperar la respuesta del servidor sobre el inicio de sesión
        peticion = lector.leer();
        if (peticion.getUsuario().isVerificado()) {
            usuarioActual = peticion.getUsuario();
            System.out.println("Inicio de sesión exitoso");
            ClientLog.info("Inicio de sesión exitoso");
        } else {
            System.out.println("Error al iniciar sesión");
        }
    }

    private static void verPujas(Peticion peticion) throws IOException, GeneralSecurityException {
        // Pedir accion de ver pujas
        escritor.escribir(peticion);

        // Recibir la respuesta con las pujas actualizadas
        peticion = lector.leer();

        // Mostrar en pantalla las pujas
        System.out.println("Pujas actuales:");
        mostrarPujas(peticion.getPujas());
    }

    private static void realizarPuja(Peticion peticion) throws IOException, GeneralSecurityException {
        // Rellenar la petición con el usuario actual
        if (usuarioActual == null) {
            System.out.println("Debes iniciar sesión para poder pujar");
            return;
        }

        // Informar al servidor que se desea realizar una puja
        escritor.escribir(peticion);

        // Recibir la respuesta con la lista de pujas actualizada
        peticion = lector.leer();
        if (peticion == null) {
            System.out.println("Error al intentar iniciar la puja");
            return;
        }

        // Mostrar las pujas actuales al usuario
        System.out.println("--- PUJAS ACTIVAS ---");
        mostrarPujas(peticion.getPujas());
        System.out.println();

        // Pedir datos de la nueva puja al usuario
        Puja puja = pedirDatosPuja(peticion);
        if (puja == null) {
            System.out.println("Datos de puja no válidos. Acción cancelada");
            escritor.escribir(null);
            return;
        }

        // Enviar la nueva puja al servidor
        peticion.setPuja(puja);
        escritor.escribir(peticion);

        // Esperar la resolución del servidor
        peticion = lector.leer();
        Puja pujaActualizada = (peticion == null) ? null : peticion.getPuja();
        if (pujaActualizada == null) {
            System.out.println("No se recibió información sobre la resolución de la puja");
            return;
        }

        System.out.println("La resolución de la puja (idTransaccion " + pujaActualizada.getIdTransaccion() +
                ") ha sido: " + pujaActualizada.getEstado());
    }

    private static void mostrarPujas(HashMap<Integer, Puja> pujas) {
        if (pujas == null || pujas.isEmpty()) {
            System.out.println("No hay pujas disponibles");
        } else {
            pujas.forEach((id, puja) -> {
                System.out.println("ID Articulo: " + id + ", Importe: " + puja.getImporte() + ", Mejor Postor: " + puja.getPostor());
            });
        }
    }

    private static Puja pedirDatosPuja(Peticion peticion) {
        Puja mejorPuja = null;

        // Pedir idArticulo
        while (mejorPuja == null) {
            System.out.print("Seleccione el ID del artículo: ");
            if (sc.hasNextInt()) {
                int idArticulo = sc.nextInt();
                sc.nextLine(); // Limpiar buffer

                mejorPuja = peticion.getPujas().get(idArticulo);
                if (mejorPuja != null) {
                    continue;
                }

                System.out.println("No hay pujas con ese ID");
            } else {
                sc.nextLine(); // Limpiar buffer

                System.out.println("ID no válido");
            }

            System.out.print("Reintentar? (S/n): ");
            if (sc.nextLine().equalsIgnoreCase("n")) {
                System.out.println("Accion cancelada por el usuario");
                return null;
            }
            System.out.println();
        }

        // Pedir importe
        double importe = -1;
        while (importe <= mejorPuja.getImporte()) {
            System.out.print("Ingrese el importe de la puja: ");
            if (sc.hasNextDouble()) {
                importe = sc.nextDouble();
                sc.nextLine(); // Limpiar buffer

                if (importe > mejorPuja.getImporte()) {
                    continue;
                }

                System.out.println("El importe de la puja debe ser mayor que la mejor puja.");
            } else {
                sc.nextLine(); // Limpiar buffer
                System.out.println("Importe no válido");
            }

            System.out.print("Reintentar? (S/n): ");
            if (sc.nextLine().equalsIgnoreCase("n")) {
                System.out.println("Accion cancelada por el usuario");
                return null;
            }
            System.out.println();
        }

        int idArticulo = mejorPuja.getIdArticulo();
        return new Puja(idArticulo, importe);
    }
}
