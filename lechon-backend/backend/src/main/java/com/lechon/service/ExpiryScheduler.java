package com.lechon.service;

import com.lechon.repo.OrderRepo;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Expires stale quotes every minute. Reads also expire lazily, so correctness never depends on this job. */
@Component
public class ExpiryScheduler {
    private final OrderRepo orders;

    public ExpiryScheduler(OrderRepo orders) { this.orders = orders; }

    @Scheduled(fixedDelay = 60_000)
    public void run() { orders.expireStale(); }
}
