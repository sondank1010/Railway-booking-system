package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.payment.PaymentResponse;
import dev.sondank.projectbackend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService paymentService;

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable UUID id){
        return ResponseEntity.ok(paymentService.findByPaymentId(id));
    }

    @PostMapping("/{paymentId}/mock-success")
    public ResponseEntity<PaymentResponse> completeMockPayment(
            @PathVariable("paymentId") UUID paymentId,
            @RequestHeader("X-User-Id") UUID actorUserId
    ) {
        return ResponseEntity.ok(
                paymentService.completeMockPayment(
                        paymentId,
                        actorUserId
                )
        );
    }

    @PostMapping("/{paymentId}/cancel")
    public ResponseEntity<PaymentResponse> cancelPayment(
            @PathVariable("paymentId") UUID paymentId,
            @RequestHeader("X-User-Id") UUID actorUserId
    ) {
        return ResponseEntity.ok(
                paymentService.cancelPayment(paymentId, actorUserId)
        );
    }
}
