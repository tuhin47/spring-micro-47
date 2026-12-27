package me.tuhin47.paymentservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.tuhin47.core.enums.PaymentMode;
import me.tuhin47.payload.request.TransactionRequest;
import me.tuhin47.payload.response.PaymentResponse;
import me.tuhin47.paymentservice.model.TransactionDetails;
import me.tuhin47.paymentservice.payload.TransactionDetailsMapper;
import me.tuhin47.paymentservice.repository.TransactionDetailsRepository;
import me.tuhin47.saga.events.PaymentCancelledEvent;
import me.tuhin47.saga.events.PaymentProcessedEvent;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;

import static me.tuhin47.config.exception.common.PaymentServiceExceptions.PAYMENT_NOT_FOUND_BY_ORDERID;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final TransactionDetailsMapper transactionDetailsMapper;
    private final TransactionDetailsRepository transactionDetailsRepository;

    @Override
    public String doPayment(TransactionRequest transactionRequest) {

        TransactionDetails details = transactionDetailsMapper.toEntity(transactionRequest);

        var transactionDetails = transactionDetailsRepository.save(details);

        log.info("Transaction Completed with Id: {}", transactionDetails.getId());

        return transactionDetails.getId();
    }

    @Override
    public PaymentResponse getPaymentDetailsByOrderId(String orderId) {

        TransactionDetails transactionDetails = transactionDetailsRepository.findByOrderId(orderId)
                                                                            .orElseThrow(() -> PAYMENT_NOT_FOUND_BY_ORDERID.apply(orderId));
        return transactionDetailsMapper.toDto(transactionDetails);
    }

    @EventHandler
    public void on(PaymentProcessedEvent event) {
        TransactionDetails payment = TransactionDetails.builder()
                                                       .id(event.getPaymentId())
                                                       .orderId(event.getOrderId())
                                                       .paymentMode(event.getPaymentMode() == null ? PaymentMode.CASH : event.getPaymentMode())
                                                       .amount(event.getAmount())
                                                       .paymentDate(Instant.now())
                                                       .paymentStatus("COMPLETED")
                                                       .build();

        log.debug("payment = {} ", payment);
        transactionDetailsRepository.save(payment);
    }

    @EventHandler
    public void on(PaymentCancelledEvent event) {
        TransactionDetails payment = transactionDetailsRepository.findById(event.getPaymentId()).get();
        payment.setPaymentStatus(event.getPaymentStatus());
        transactionDetailsRepository.save(payment);
    }
}
