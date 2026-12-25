package me.tuhin47.paymentservice.aggregate;

import lombok.extern.slf4j.Slf4j;
import me.tuhin47.saga.commands.CancelPaymentCommand;
import me.tuhin47.saga.commands.CreatePaymentCommand;
import me.tuhin47.saga.events.PaymentCancelledEvent;
import me.tuhin47.saga.events.PaymentProcessedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.springframework.beans.BeanUtils;

@Aggregate
@Slf4j
public class PaymentAggregate {

    @AggregateIdentifier
    private String paymentId;

    public PaymentAggregate() {
    }

    @CommandHandler
    public PaymentAggregate(CreatePaymentCommand createPaymentCommand) {

        PaymentProcessedEvent paymentProcessedEvent = new PaymentProcessedEvent();

        BeanUtils.copyProperties(createPaymentCommand, paymentProcessedEvent);

        AggregateLifecycle.apply(paymentProcessedEvent);

        log.info("PaymentProcessedEvent Applied. validatePaymentCommand {}", createPaymentCommand);
    }

    @EventSourcingHandler
    public void on(PaymentProcessedEvent event) {
        this.paymentId = event.getPaymentId();
    }

    @CommandHandler
    public void handle(CancelPaymentCommand cancelPaymentCommand) {
        log.info("handle() called with: cancelPaymentCommand = [" + cancelPaymentCommand + "]");
        PaymentCancelledEvent paymentCancelledEvent = new PaymentCancelledEvent();

        BeanUtils.copyProperties(cancelPaymentCommand, paymentCancelledEvent);

        AggregateLifecycle.apply(paymentCancelledEvent);
    }
}
