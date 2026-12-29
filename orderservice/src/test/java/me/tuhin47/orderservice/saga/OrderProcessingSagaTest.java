package me.tuhin47.orderservice.saga;

import me.tuhin47.orderservice.events.OrderCreatedEvent;
import me.tuhin47.saga.commands.CreatePaymentCommand;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OrderProcessingSagaTest {

    @Test
    void forwardsOrderAmountToPaymentCommand() {
        var commandGateway = mock(CommandGateway.class);
        var saga = new OrderProcessingSaga();
        ReflectionTestUtils.setField(saga, "commandGateway", commandGateway);

        var event = new OrderCreatedEvent();
        event.setOrderId("order-123");
        event.setAmount(42.5);

        saga.handle(event);

        var commandCaptor = ArgumentCaptor.forClass(CreatePaymentCommand.class);
        verify(commandGateway).sendAndWait(commandCaptor.capture());
        assertEquals("order-123", commandCaptor.getValue().getOrderId());
        assertEquals(42.5, commandCaptor.getValue().getAmount(), 0.0001);
    }
}