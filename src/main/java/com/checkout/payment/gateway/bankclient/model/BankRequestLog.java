package com.checkout.payment.gateway.bankclient.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class BankRequestLog {

    private static final String TEXT = "text";

    @Id
    @GeneratedValue
    private UUID    id;
    private UUID    paymentId;
    @Column(columnDefinition = TEXT)
    private String  request;
    @Column(columnDefinition = TEXT)
    private String  response;
    private Integer httpStatus;
    @Column(columnDefinition = TEXT)
    private String  errorMessage;
    private Long    durationMs;
    @CreationTimestamp
    private Instant createdAt;

}
