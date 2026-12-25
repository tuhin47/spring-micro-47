package me.tuhin47.saga.commands;


import lombok.Builder;
import lombok.Data;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

@Data
@Builder
public class CreatePaymentCommand {

    @TargetAggregateIdentifier
    private String paymentId;
    private String orderId;
    private double amount;
}
