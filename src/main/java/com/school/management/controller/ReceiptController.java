package com.school.management.controller;

import com.school.management.dto.ReceiptResponse;
import com.school.management.service.ReceiptService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Receipt retrieval. One per payment; unique number. */
@RestController
@RequestMapping("/api/receipts")
public class ReceiptController {

    private final ReceiptService receiptService;

    public ReceiptController(ReceiptService receiptService) {
        this.receiptService = receiptService;
    }

    @GetMapping("/payment/{paymentId}")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isPaymentOwner(authentication.principal, #paymentId)")
    public ReceiptResponse byPayment(@PathVariable Long paymentId) {
        return receiptService.findByPayment(paymentId);
    }

    @GetMapping("/number/{receiptNumber}")
    @PreAuthorize("hasRole('ADMIN')")
    public ReceiptResponse byNumber(@PathVariable String receiptNumber) {
        return receiptService.findByNumber(receiptNumber);
    }
}
