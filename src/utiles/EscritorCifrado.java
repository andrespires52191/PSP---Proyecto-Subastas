package utiles;

import modelo.PaqueteFirmado;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.security.*;

public class EscritorCifrado {

    private final Cipher cifrador;
    private final ObjectOutputStream oos;
    private final Signature sign;
    private final PrivateKey privSignKey;

    public EscritorCifrado(ObjectOutputStream oos, PrivateKey privSignKey, Cipher cifrador) throws NoSuchAlgorithmException {
        this.oos = oos;
        this.privSignKey = privSignKey;
        this.cifrador = cifrador;
        this.sign = Signature.getInstance("SHA256withRSA");
    }

    public <T> void escribir(T objeto) throws IllegalBlockSizeException, BadPaddingException, IOException, NoSuchAlgorithmException, SignatureException, InvalidKeyException {
        // Convertir el objeto a bytes
        byte[] bytesSinCifrar = objetoABytes(objeto);

        // Cifrar los datos
        byte[] bytesCifrados = cifrador.doFinal(bytesSinCifrar);

        // Calcular la firma
        sign.initSign(privSignKey);
        sign.update(bytesCifrados);
        byte[] firma = sign.sign();

        // Crear un paquete con los datos y la firma
        PaqueteFirmado paquete = new PaqueteFirmado(bytesCifrados, firma);

        // Enviar el paquete
        oos.writeObject(paquete);
        oos.flush();
    }

    private <T> byte[] objetoABytes(T objeto) throws IOException {
        // Convertir objeto a bytes
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(objeto);
        oos.flush();
        return baos.toByteArray();
    }
}
