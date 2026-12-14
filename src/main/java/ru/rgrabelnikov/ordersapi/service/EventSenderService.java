package ru.rgrabelnikov.ordersapi.service;

import ru.rgrabelnikov.ordersapi.dto.OrderCreatedEvent;

public interface EventSenderService {

    void send(final OrderCreatedEvent payload);
}
