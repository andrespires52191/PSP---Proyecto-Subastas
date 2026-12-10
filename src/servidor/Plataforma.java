package servidor;

import modelo.Puja;
import modelo.PujaEstado;
import modelo.Usuario;

import java.util.HashMap;

public class Plataforma {
    static HashMap<String, Usuario> usuarios = new HashMap<>();
    static HashMap<Integer, Puja> pujas = new HashMap<>();

    public Plataforma() {
        usuarios.put("asdf", new Usuario("asdf", "asdf"));
        pujas.put(1, new Puja(1, 100.0));
        pujas.put(2, new Puja(2, 200.0));
        pujas.put(3, new Puja(3, 300.0));
    }

    public HashMap<String, Usuario> getUsuarios() {
        return usuarios;
    }

    public HashMap<Integer, Puja> getPujas() {
        return pujas;
    }

    public PujaEstado realizarPuja(Puja puja) {
        if (puja == null) {
            return null;
        }

        int idArticulo = puja.getIdArticulo();
        double importe = puja.getImporte();

        Puja pujaOficial = pujas.get(idArticulo);
        if (pujaOficial == null) {
            puja.setEstado(PujaEstado.RECHAZADA);
        } else if (importe > pujaOficial.getImporte()) {
            pujaOficial.setPostor(puja.getPostor());
            pujaOficial.setImporte(importe);
            pujaOficial.setEstado(PujaEstado.ACEPTADA); // Inicialmente PENDIENTE
            puja.setEstado(PujaEstado.ACEPTADA);
        } else {
            puja.setEstado(PujaEstado.SUPERADA);
        }

        return puja.getEstado();
    }

    public boolean isUsuarioRegistrado(Usuario usuario) {
        if (usuario == null || usuario.getNombre() == null) {
            return false;
        }
        return usuarios.containsKey(usuario.getNombre());
    }

    public boolean registrarUsuario(Usuario usuario) {
        if (usuario == null || usuario.getNombre() == null || usuario.getContrasena() == null) {
            return false;
        }
        if (usuarios.containsKey(usuario.getNombre())) {
            return false; // Usuario ya registrado
        }
        usuarios.put(usuario.getNombre(), usuario);
        return usuarios.containsKey(usuario.getNombre());
    }

    public boolean iniciarSesion(Usuario usuario) {
        if (usuario == null || usuario.getNombre() == null || usuario.getContrasena() == null) {
            return false;
        }
        Usuario usuarioRegistrado = usuarios.get(usuario.getNombre());
        if (usuarioRegistrado == null || !usuarioRegistrado.getContrasena().equals(usuario.getContrasena())) {
            return false; // Usuario no registrado o contraseña incorrecta
        }
        return true; // Inicio de sesión exitoso
    }

    public int solicitarIdTransaccion() {
        return 0;
    }
}
