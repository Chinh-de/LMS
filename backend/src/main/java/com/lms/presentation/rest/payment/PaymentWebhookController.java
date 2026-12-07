package com.lms.presentation.rest.payment;

import com.lms.application.usecase.payment.ProcessPaymentWebhook;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Cổng thanh toán gọi vào, không có token; chữ ký được kiểm trong use case. */
@RestController
@RequestMapping("/api/v1/payments/webhooks")
class PaymentWebhookController {

    private final ProcessPaymentWebhook processWebhook;

    PaymentWebhookController(ProcessPaymentWebhook processWebhook) {
        this.processWebhook = processWebhook;
    }

    // Thân phải giữ nguyên từng byte vì chữ ký tính trên nó, nên nhận String thô
    @PostMapping("/{gateway}")
    void receive(@PathVariable String gateway, @RequestBody String body, @RequestHeader HttpHeaders headers) {
        var lowerCased = new HashMap<String, String>();
        headers.forEach((name, values) -> {
            if (!values.isEmpty()) {
                lowerCased.put(name.toLowerCase(Locale.ROOT), values.get(0));
            }
        });
        processWebhook.execute(new ProcessPaymentWebhook.Command(gateway, body, Map.copyOf(lowerCased)));
    }
}
