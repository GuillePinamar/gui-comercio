package comercio.ecomercio.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import comercio.ecomercio.exception.Excepciones;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public CloudinaryService(
            @Value("${cloudinary.cloud-name}") String cloudName,
            @Value("${cloudinary.api-key}") String apiKey,
            @Value("${cloudinary.api-secret}") String apiSecret) {
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true
        ));
    }

    public String subirImagenProducto(MultipartFile archivo) {
        try {
            Map<?, ?> resultado = cloudinary.uploader().upload(
                    archivo.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "gui-comercio/productos",
                            "public_id", UUID.randomUUID().toString(),
                            "resource_type", "image"
                    )
            );
            Object url = resultado.get("secure_url");
            if (url == null || url.toString().isBlank()) {
                throw new Excepciones("Cloudinary no devolvió una URL válida.");
            }
            return url.toString();
        } catch (IOException e) {
            throw new Excepciones("No se pudo subir la imagen al servicio de almacenamiento.");
        }
    }
}
