package com.lechon.domain;

import com.lechon.common.ApiException;
import java.util.List;
import java.util.Set;
import static com.lechon.domain.OrderStatus.*;

/**
 * YES-30: single source of truth for allowed order transitions and WHO may perform them.
 * Status names are an assumption (the brief does not prescribe them).
 *
 * pending_review -> quoted            staff
 * quoted         -> quoted            staff (revise quote)
 * expired        -> quoted            staff (re-quote)
 * quoted         -> accepted/declined customer
 * quoted         -> expired           system
 * accepted       -> paid              customer (simulated) or staff (cash / bank transfer)
 * paid           -> out_for_delivery  staff
 * out_for_delivery -> delivered       staff
 * delivered      -> completed         customer (receipt confirmation)
 */
public final class OrderLifecycle {
    public enum Actor { CUSTOMER, STAFF, SYSTEM }

    private record Rule(OrderStatus from, OrderStatus to, Set<Actor> actors) {}

    private static final List<Rule> RULES = List.of(
        new Rule(PENDING_REVIEW, QUOTED, Set.of(Actor.STAFF)),
        new Rule(QUOTED, QUOTED, Set.of(Actor.STAFF)),
        new Rule(EXPIRED, QUOTED, Set.of(Actor.STAFF)),
        new Rule(QUOTED, ACCEPTED, Set.of(Actor.CUSTOMER)),
        new Rule(QUOTED, DECLINED, Set.of(Actor.CUSTOMER)),
        new Rule(QUOTED, EXPIRED, Set.of(Actor.SYSTEM)),
        new Rule(ACCEPTED, PAID, Set.of(Actor.CUSTOMER, Actor.STAFF)),
        new Rule(PAID, OUT_FOR_DELIVERY, Set.of(Actor.STAFF)),
        new Rule(OUT_FOR_DELIVERY, DELIVERED, Set.of(Actor.STAFF)),
        new Rule(DELIVERED, COMPLETED, Set.of(Actor.CUSTOMER)));

    private OrderLifecycle() {}

    public static boolean allowed(OrderStatus from, OrderStatus to, Actor actor) {
        return RULES.stream().anyMatch(r -> r.from == from && r.to == to && r.actors.contains(actor));
    }

    public static void require(OrderStatus from, OrderStatus to, Actor actor) {
        if (allowed(from, to, actor)) return;
        boolean validForAnyone = RULES.stream().anyMatch(r -> r.from == from && r.to == to);
        if (validForAnyone) throw ApiException.forbidden("Your role cannot move an order from " + from.db() + " to " + to.db());
        throw ApiException.conflict("An order cannot move from " + from.db() + " to " + to.db());
    }
}
