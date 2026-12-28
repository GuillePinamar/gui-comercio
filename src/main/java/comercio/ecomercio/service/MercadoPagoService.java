package comercio.ecomercio.service;

import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;
import comercio.ecomercio.entity.Compra;
import comercio.ecomercio.exception.Excepciones;
import jakarta.annotation.PostConstruct;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class MercadoPagoService {

    public record PreferenciaCreada(String id, String initPoint, String sandboxInitPoint) {
    }

    public record DetallePagoMercadoPago(Long paymentId, String status, String statusDetail, String externalReference) {
    }

    @Value("${mercadopago.access-token:}")
    private String accessToken;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Value("${app.webhook-url:}")
    private String webhookUrl;

    @PostConstruct
    public void init() {
        if (accessToken != null && !accessToken.isBlank()) {
            MercadoPagoConfig.setAccessToken(accessToken.trim());
        }
    }

    private void asegurarTokenConfigurado() {
        if (accessToken == null || accessToken.isBlank()) {
            throw new Excepciones("No está configurado el Access Token de Mercado Pago.");
        }
        MercadoPagoConfig.setAccessToken(accessToken.trim());
    }

    public PreferenciaCreada crearPreferencia(Compra compra) {
        asegurarTokenConfigurado();

        List<PreferenceItemRequest> itemsMp = compra.getItems().stream()
                .map(det -> PreferenceItemRequest.builder()
                        .id(String.valueOf(det.getProducto().getIdProducto()))
                        .title(det.getProducto().getNombre())
                        .quantity(det.getCantidad())
                        .unitPrice(det.getPrecioUnitario())
                        .currencyId("ARS")
                        .build())
                .toList();

        String baseLimpia = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;

        PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
                .success(baseLimpia + "/?pago=exitoso&compraId=" + compra.getIdCompra())
                .failure(baseLimpia + "/?pago=fallido&compraId=" + compra.getIdCompra())
                .pending(baseLimpia + "/?pago=pendiente&compraId=" + compra.getIdCompra())
                .build();

        PreferenceRequest.PreferenceRequestBuilder builder = PreferenceRequest.builder()
                .items(itemsMp)
                .externalReference(String.valueOf(compra.getIdCompra()))
                .backUrls(backUrls)
                .autoReturn("approved");

        if (webhookUrl != null && !webhookUrl.isBlank()) {
            builder.notificationUrl(webhookUrl.trim());
        }

        try {
            PreferenceClient client = new PreferenceClient();
            Preference pref = client.create(builder.build());
            return new PreferenciaCreada(pref.getId(), pref.getInitPoint(), pref.getSandboxInitPoint());
        } catch (MPApiException ex) {
            String detalle = ex.getApiResponse() != null ? ex.getApiResponse().getContent() : ex.getMessage();
            throw new Excepciones("Error de Mercado Pago al crear preferencia: " + detalle);
        } catch (MPException ex) {
            throw new Excepciones("Error de conexión con Mercado Pago: " + ex.getMessage());
        }
    }

    public DetallePagoMercadoPago consultarDetallePago(String paymentId) {
        if (paymentId == null || paymentId.isBlank()) {
            return null;
        }
        asegurarTokenConfigurado();
        try {
            Long idNumerico = Long.valueOf(paymentId.trim());
            PaymentClient client = new PaymentClient();
            Payment payment = client.get(idNumerico);
            if (payment == null) {
                return null;
            }
            return new DetallePagoMercadoPago(
                    payment.getId(),
                    payment.getStatus(),
		    payment.getStatusDetail(),
                    payment.getExternalReference()
            );
        } catch (NumberFormatException ex) {
            return null;
        } catch (Exception ex) {
            throw new Excepciones("Error al consultar pago en Mercado Pago: " + ex.getMessage());
        }
    }
}

