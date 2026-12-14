package servidor;

import modelo.Usuario;
import utiles.ValidadorCampos;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;

class GestorUsuarios {
    private final HashMap<String, TuplaUsuario> usuarios = new HashMap<>();

    public static class TuplaUsuario {
        String nombre;
        String email;
        byte[] hashContrasena;
        byte[] salt;

        public TuplaUsuario(String nombre, String email, byte[] contrasena, byte[] salt) {
            this.nombre = nombre;
            this.email = email;
            this.hashContrasena = contrasena;
            this.salt = salt;
        }
    }

    public GestorUsuarios() throws GeneralSecurityException {
        // Datos de prueba
        registrar(new Usuario("cliente", "email@email.email", "12345Abcde"));
    }

    public synchronized boolean registrar(Usuario usuario) throws GeneralSecurityException {
        // Validar datos
        if (!ValidadorCampos.validarObjetoUsuario(usuario)) {
            ServerLog.info("Intento de registro con datos no válidos");
            return false;
        }

        // Comprobar disponible
        if (usuarios.containsKey(usuario.getNombre())) {
            ServerLog.info("Intento de registro con usuario inexistente: " + usuario.getNombre());
            return false;
        }

        // Evitar guardar la contraseña en texto plano
        byte[] salt = generarSalt();
        byte[] hashContrasena = hashContrasena(usuario.getContrasena(), salt);

        // Guardar
        usuarios.put(usuario.getNombre(),
                new TuplaUsuario(usuario.getNombre(), usuario.getEmail(), hashContrasena, salt));
        ServerLog.info("Registro exitoso de cliente");

        return true;
    }

    public synchronized boolean verificar(Usuario usuario) throws GeneralSecurityException {
        // Validar datos
        if (ValidadorCampos.validarObjetoUsuario(usuario)) {
            ServerLog.info("Intento de login con datos no válidos");
            return false;
        }

        // Buscar el usuario
        TuplaUsuario usuarioExistente = usuarios.get(usuario.getNombre());
        if (usuarioExistente == null) {
            ServerLog.info("Intento de login con usuario inexistente: " + usuario.getNombre());
            return false;
        }

        // Calcular hash de la contraseña mediante el salt existente
        byte[] hashContrasena = hashContrasena(usuario.getContrasena(), usuarioExistente.salt);

        // Comparar credenciales
        if (Arrays.equals(hashContrasena, usuarioExistente.hashContrasena)) {
            ServerLog.info("Credenciales confirmados para: " + usuario.getNombre());
            return true;
        } else {
            ServerLog.warn("Credenciales rechazados para: " + usuario.getNombre());
            return false;
        }
    }

    // Genera un salt aleatorio de 16 bytes
    private static byte[] generarSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        //System.out.println("salt: " + HexFormat.of().formatHex(salt));
        return salt;
    }

    // Ahora recibe también el salt para mezclarlo antes de calcular el SHA-256
    private static byte[] hashContrasena(String contrasena, byte[] salt) throws GeneralSecurityException {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(salt); // Añadimos el salt antes de la contraseña
        byte[] hashBytes = md.digest(contrasena.getBytes());
        //System.out.println("hashContrasena: " + HexFormat.of().withUpperCase().formatHex(hashBytes));
        return hashBytes;
    }
}
