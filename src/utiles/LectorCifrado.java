package utiles;

import modelo.PaqueteFirmado;

import javax.crypto.*;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.security.*;

public class LectorCifrado {
    private final ObjectInputStream ois;
    private final Cipher descifrador;
    private final Signature sign;
    private final PublicKey pubSignKey;

    public LectorCifrado(ObjectInputStream ois, PublicKey pubSignKey, SecretKey aesKey) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException {
        // Iniciar el descifrador
        Cipher descifrador = Cipher.getInstance("AES");
        descifrador.init(Cipher.DECRYPT_MODE, aesKey);

        this.ois = ois;
        this.pubSignKey = pubSignKey;
        this.descifrador = descifrador;
        this.sign = Signature.getInstance("SHA256withRSA");
    }

    public <T> T leer() throws IOException, ClassNotFoundException, IllegalBlockSizeException, BadPaddingException, SecurityException, SignatureException, InvalidKeyException {
        // Leer el paquete
        PaqueteFirmado paquete = (PaqueteFirmado) ois.readObject();

        // Comprobar que los datos concuerdan con la firma
        sign.initVerify(pubSignKey);
        sign.update(paquete.getDatos());
        if (!sign.verify(paquete.getFirma())) {
            throw new SecurityException("La firma no es válida. El mensaje puede haber sido alterado.");
        }

        // Descifrar los bytes
        byte[] bytesDescifrados = descifrador.doFinal(paquete.getDatos());

        // Recomponer y devolver objeto
        return bytesAObjeto(bytesDescifrados);
    }

    private <T> T bytesAObjeto(byte[] objetoEnBytes) throws IOException, ClassNotFoundException {
        // Convertir bytes a objeto
        ByteArrayInputStream bais = new ByteArrayInputStream(objetoEnBytes);
        ObjectInputStream ois = new ObjectInputStream(bais);
        return (T) ois.readObject();
    }
}
