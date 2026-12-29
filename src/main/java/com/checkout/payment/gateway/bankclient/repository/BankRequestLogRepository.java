package com.checkout.payment.gateway.bankclient.repository;

import com.checkout.payment.gateway.bankclient.model.BankRequestLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BankRequestLogRepository extends JpaRepository<BankRequestLog, UUID> {

    List<BankRequestLog> findByPaymentId(UUID paymentId);

}
