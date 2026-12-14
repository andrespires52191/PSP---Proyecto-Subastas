package servidor;

import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

class ServerLog {
    static Logger logger;

    public static void iniciar(String rutaArchivoLog) throws IOException {
        // Iniciar variable estática
        logger = Logger.getLogger("MyLog");

        // Nivel para mostrar en consola independientemente del FileHandler
        logger.setLevel(Level.ALL);
        // No mostrar logs en el terminal
        //logger.setUseParentHandlers(false);

        // Definir el manejador del archivo
        FileHandler fh = new FileHandler(rutaArchivoLog, true);
        // Establecer el formato de los logs
        fh.setFormatter(new SimpleFormatter());
        // Mínimo nivel para guardar
        fh.setLevel(Level.WARNING);
        // Pasar el manejador al logger
        logger.addHandler(fh);
    }

    public static void log(Level level, String mensaje) {
        logger.log(level, Thread.currentThread().getName() + ": " + mensaje);
    }

    public static void info(String mensaje) {
        log(Level.INFO, mensaje);
    }

    public static void warn(String mensaje) {
        log(Level.WARNING, mensaje);
    }

    public static void error(String mensaje) {
        log(Level.SEVERE, mensaje);
    }
}
