package com.school.management.repository;

import com.school.management.entity.PaymentReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentReceiptRepository extends JpaRepository<PaymentReceipt, Long> {

    Optional<PaymentReceipt> findByReceiptNumber(String receiptNumber);

    boolean existsByReceiptNumber(String receiptNumber);

    /** One receipt per payment unless explicit reissue policy added. */
    Optional<PaymentReceipt> findByPayment_Id(Long paymentId);

    boolean existsByPayment_Id(Long paymentId);
}
