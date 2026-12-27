package me.tuhin47.orderservice.saga;

import me.tuhin47.orderservice.events.OrderCreatedEvent;
import me.tuhin47.core.enums.PaymentMode;
import me.tuhin47.saga.commands.CancelOrderCommand;
import me.tuhin47.saga.commands.CreatePaymentCommand;
import me.tuhin47.saga.events.PaymentCancelledEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OrderProcessingSagaTest {

    private CommandGateway commandGateway;
    private OrderProcessingSaga saga;

    @BeforeEach
    void setUp() {
        commandGateway = mock(CommandGateway.class);
        saga = new OrderProcessingSaga();
        ReflectionTestUtils.setField(saga, "commandGateway", commandGateway);
    }

    @Test
    void orderCreationPassesServerCalculatedAmountToPaymentCommand() {
        OrderCreatedEvent event = new OrderCreatedEvent();
        event.setOrderId("order-1");
        event.setAmount(42.75);
        event.setPaymentMode(PaymentMode.DEBIT_CARD);

        saga.handle(event);

        ArgumentCaptor<CreatePaymentCommand> commandCaptor = ArgumentCaptor.forClass(CreatePaymentCommand.class);
        verify(commandGateway).sendAndWait(commandCaptor.capture());
        assertEquals("order-1", commandCaptor.getValue().getOrderId());
        assertEquals(42.75, commandCaptor.getValue().getAmount());
        assertEquals(PaymentMode.DEBIT_CARD, commandCaptor.getValue().getPaymentMode());
    }

    @Test
    void paymentCancellationSendsOrderCompensationCommand() {
        PaymentCancelledEvent event = new PaymentCancelledEvent();
        event.setOrderId("order-1");

        saga.handle(event);

        ArgumentCaptor<CancelOrderCommand> commandCaptor = ArgumentCaptor.forClass(CancelOrderCommand.class);
        verify(commandGateway).send(commandCaptor.capture());
        assertEquals("order-1", commandCaptor.getValue().getOrderId());
        assertEquals("CANCELLED", commandCaptor.getValue().getOrderStatus());
    }
}