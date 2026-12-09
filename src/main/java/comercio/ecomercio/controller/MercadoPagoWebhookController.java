
package comercio.ecomercio.controller;

import comercio.ecomercio.service.CompraService;
import comercio.ecomercio.service.MercadoPagoService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/webhooks")
public class MercadoPagoWebhookController {

    private final MercadoPagoService mercadoPagoService;
    private final CompraService compraService;

    public MercadoPagoWebhookController(
            MercadoPagoService mercadoPagoService,
            CompraService compraService) {
        this.mercadoPagoService = mercadoPagoService;
        this.compraService = compraService;
    }

    @PostMapping("/mercadopago")
    public ResponseEntity<Void> recibirNotificacion(
            @RequestParam(name = "type", required = false) String typeQuery,
            @RequestParam(name = "topic", required = false) String topicQuery,
            @RequestParam(name = "data.id", required = false) String dataIdQuery,
            @RequestParam(name = "id", required = false) String idQuery,
            @RequestBody(required = false) Map<String, Object> body) {

        String tipo = resolverTipo(typeQuery, topicQuery, body);
        String paymentId = resolverPaymentId(dataIdQuery, idQuery, body);

        if (!"payment".equalsIgnoreCase(tipo) || paymentId == null || paymentId.isBlank()) {
            return ResponseEntity.ok().build();
        }

        try {
            MercadoPagoService.DetallePagoMercadoPago detalle = mercadoPagoService.consultarDetallePago(paymentId);
            if (detalle != null && detalle.externalReference() != null && detalle.status() != null) {
                Long compraId = Long.valueOf(detalle.externalReference().trim());
                compraService.sincronizarEstadoDesdeMercadoPago(
                        compraId,
                        detalle.paymentId(),
                        detalle.status()
                );
            }
            return ResponseEntity.ok().build();
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private String resolverTipo(String typeQuery, String topicQuery, Map<String, Object> body) {
        if (typeQuery != null && !typeQuery.isBlank()) {
            return typeQuery;
        }
        if (topicQuery != null && !topicQuery.isBlank()) {
            return topicQuery;
        }
        if (body != null && body.get("type") != null) {
            return body.get("type").toString();
        }
        return null;
    }

    private String resolverPaymentId(String dataIdQuery, String idQuery, Map<String, Object> body) {
        if (dataIdQuery != null && !dataIdQuery.isBlank()) {
            return dataIdQuery;
        }
        if (idQuery != null && !idQuery.isBlank()) {
            return idQuery;
        }
        if (body != null) {
            Object dataObj = body.get("data");
            if (dataObj instanceof Map<?, ?> dataMap && dataMap.get("id") != null) {
                return dataMap.get("id").toString();
            }
            if (body.get("id") != null) {
                return body.get("id").toString();
            }
        }
        return null;
    }
}