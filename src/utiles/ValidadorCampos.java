package utiles;

import modelo.Usuario;

public class ValidadorCampos {
    public static boolean validarNombre(String nombre) {
        return nombre.matches("[0-9a-z][0-9a-z_-]{4,14}");
    }

    public static boolean validarEmail(String email) {
        return email != null
                && email.matches("[\\w-]+@[\\w-]+[.]\\w+");
    }

    public static boolean validarContrasena(String contrasena) {
        return contrasena != null
                && contrasena.length() >= 8
                && contrasena.matches(".*[A-Z].*")
                && contrasena.matches(".*[a-z].*")
                && contrasena.matches(".*\\d.*");
    }

    public static boolean validarObjetoUsuario(Usuario usuario) {
        return usuario != null
                && validarNombre(usuario.getNombre())
                && validarEmail(usuario.getEmail())
                && validarContrasena(usuario.getContrasena());
    }
}
