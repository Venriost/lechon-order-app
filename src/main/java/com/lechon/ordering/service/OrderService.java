package com.lechon.ordering.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import com.lechon.ordering.config.AppConfig;
import com.lechon.ordering.entity.*;
import com.lechon.ordering.repository.*;
import com.lechon.ordering.request.OrderItemRequest;
import com.lechon.ordering.request.OrderRequest;
import com.lechon.ordering.response.OrderResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.util.Errors;
import com.lechon.ordering.util.FindAuthenticatedUser;
import com.lechon.ordering.util.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    /** Fixed delivery fee in PHP, charged once per order. */
    public static final BigDecimal DELIVERY_FEE = new BigDecimal("100.00");
    private static final int MIN_HOURS_BEFORE_DELIVERY = 48;
    private static final int MIN_HOURS_BEFORE_CANCELLATION = 24;
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 64;

    private final OrderRepository orders;
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final AddressRepository addresses;
    private final IdentityVerificationRepository verifications;
    private final UserRepository users;
    private final AddressService addressService;
    private final FindAuthenticatedUser currentUser;
    private final SettingsService settings;
    private final Clock clock;

    public OrderService(OrderRepository orders, ProductRepository products, ProductVariantRepository variants,
                        AddressRepository addresses, IdentityVerificationRepository verifications,
                        UserRepository users, AddressService addressService, FindAuthenticatedUser currentUser,
                        SettingsService settings, Clock clock) {
        this.orders = orders; this.products = products; this.variants = variants; this.addresses = addresses;
        this.verifications = verifications; this.users = users; this.addressService = addressService;
        this.currentUser = currentUser; this.settings = settings; this.clock = clock;
    }

    /**
     * Creates the order, items, snapshots, fee, totals, payment record and first status-history row in one
     * transaction. Any failed rule rolls everything back.
     */
    @Transactional
    public OrderResponse create(OrderRequest req, String idempotencyKey) {
        UUID userId = currentUser.getAuthenticatedUser().getId();

        // 0. Optional Idempotency-Key: a repeated request with the same key returns the order created the first
        //    time instead of creating a duplicate (double click, retry after a lost response).
        String key = idempotencyKey == null || idempotencyKey.isBlank() ? null : idempotencyKey.trim();
        if (key != null) {
            if (key.length() > MAX_IDEMPOTENCY_KEY_LENGTH)
                throw Errors.badRequest("Idempotency-Key must be at most " + MAX_IDEMPOTENCY_KEY_LENGTH + " characters");
            var existing = orders.findByUserIdAndIdempotencyKey(userId, key);
            if (existing.isPresent()) return Mappers.order(existing.get());
        }

        // 1. ID verification must be APPROVED (latest submission).
        boolean approved = verifications.findFirstByUserIdOrderBySubmittedAtDesc(userId)
                .map(v -> v.getStatus() == VerificationStatus.APPROVED).orElse(false);
        if (!approved) throw Errors.forbidden("Your ID verification must be approved before you can place an order");

        // 2. Address choice and delivery schedule.
        if ((req.addressId() == null) == (req.newAddress() == null))
            throw Errors.badRequest("Provide exactly one of addressId or newAddress");
        ZonedDateTime deliveryAt = ZonedDateTime.of(req.deliveryDate(), req.deliveryTime(), AppConfig.BUSINESS_ZONE);
        if (deliveryAt.isBefore(ZonedDateTime.now(clock).plusHours(MIN_HOURS_BEFORE_DELIVERY)))
            throw Errors.badRequest("Delivery must be scheduled at least " + MIN_HOURS_BEFORE_DELIVERY + " hours in advance");
        int maxMonths = settings.maxAdvanceMonths();
        if (deliveryAt.isAfter(ZonedDateTime.now(clock).plusMonths(maxMonths)))
            throw Errors.badRequest("Delivery can be scheduled at most " + maxMonths + (maxMonths == 1 ? " month" : " months") + " in advance");
        Address address = req.addressId() != null
                ? addresses.findByIdAndUserId(req.addressId(), userId).orElseThrow(() -> Errors.notFound("Address not found"))
                : addressService.createEntity(req.newAddress());

        // 3. Items: server-side availability checks and price snapshots.
        User user = users.getReferenceById(userId);
        Order order = new Order();
        order.setUser(user);
        BigDecimal subtotal = BigDecimal.ZERO;
        Map<UUID, ProductCategory> categoriesSeen = new HashMap<>();
        Map<UUID, Long> unitsByCategory = new HashMap<>();
        for (OrderItemRequest ir : req.items()) {
            Product product = products.findById(ir.productId())
                    .orElseThrow(() -> Errors.notFound("Product not found: " + ir.productId()));
            ProductCategory category = product.getCategory();
            if (!product.isActive() || !category.isActive())
                throw Errors.badRequest("Product is not available: " + product.getName());

            ProductVariant variant = null;
            BigDecimal unitPrice;
            // Only ACTIVE variants make a variant mandatory. A product whose variants were all deactivated
            // is ordered at its own price, which is what the customer-facing product page shows.
            if (variants.existsByProductIdAndActiveTrue(product.getId())) {
                if (ir.variantId() == null)
                    throw Errors.badRequest("Select a variant for product: " + product.getName());
                variant = variants.findByIdAndProductId(ir.variantId(), product.getId())
                        .orElseThrow(() -> Errors.badRequest("Variant does not belong to product: " + product.getName()));
                if (!variant.isActive())
                    throw Errors.badRequest("Variant is not available: " + product.getName() + " - " + variant.getName());
                unitPrice = variant.getPrice() != null ? variant.getPrice() : product.getPrice();
            } else {
                if (ir.variantId() != null)
                    throw Errors.badRequest("Product has no available variants: " + product.getName());
                unitPrice = product.getPrice();
            }
            if (unitPrice == null) throw Errors.badRequest("No price is configured for: " + product.getName());
            unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);

            BigDecimal line = unitPrice.multiply(BigDecimal.valueOf(ir.quantity()));
            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setVariant(variant);
            item.setProductName(product.getName());
            item.setVariantName(variant == null ? null : variant.getName());
            item.setQuantity(ir.quantity());
            item.setUnitPrice(unitPrice);
            item.setLineSubtotal(line);
            order.addItem(item);
            subtotal = subtotal.add(line);

            categoriesSeen.put(category.getId(), category);
            unitsByCategory.merge(category.getId(), (long) ir.quantity(), Long::sum);
        }

        // 4. Per-category unit cap (e.g. 5 lechon units per order). Other categories are not counted.
        for (Map.Entry<UUID, Long> e : unitsByCategory.entrySet()) {
            ProductCategory c = categoriesSeen.get(e.getKey());
            Integer max = c.getMaxUnitsPerOrder();
            if (max != null && e.getValue() > max)
                throw Errors.badRequest("An order can contain at most " + max + " units of " + c.getName()
                        + " (requested " + e.getValue() + ")");
        }

        // 4b. Per-customer daily cap for the delivery date, counting the customer's other non-cancelled orders.
        for (Map.Entry<UUID, Long> e : unitsByCategory.entrySet()) {
            ProductCategory c = categoriesSeen.get(e.getKey());
            Integer maxPerDay = c.getMaxUnitsPerCustomerPerDay();
            if (maxPerDay == null) continue;
            long already = orders.unitsOfCategoryForDelivery(userId, req.deliveryDate(), c.getId());
            if (already + e.getValue() > maxPerDay)
                throw Errors.badRequest("You can order at most " + maxPerDay + " units of " + c.getName()
                        + " per delivery date (you already have " + already + " for " + req.deliveryDate()
                        + ", requested " + e.getValue() + ")");
        }

        // 5. Totals, delivery snapshot, status history, payment.
        order.setSubtotal(subtotal);
        order.setDeliveryFee(DELIVERY_FEE);
        order.setTotal(subtotal.add(DELIVERY_FEE));
        order.setDeliveryDate(req.deliveryDate());
        order.setDeliveryTime(req.deliveryTime());
        order.setSourceAddressId(address.getId());
        order.setDeliveryLabel(address.getLabel());
        order.setDeliveryAddress(address.getFullAddress());
        order.setDeliveryLatitude(address.getLatitude());
        order.setDeliveryLongitude(address.getLongitude());
        order.setDeliveryInstructions(address.getDeliveryInstructions());
        order.setStatus(OrderStatus.PENDING);
        order.setIdempotencyKey(key);
        order.addHistory(new OrderStatusHistory(null, OrderStatus.PENDING, user, Instant.now(clock)));

        Payment payment = new Payment();
        payment.setReference("PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        payment.setMethod(req.paymentMethod());
        payment.setAmount(order.getTotal());
        // Cash on delivery is never marked paid at creation.
        payment.setStatus(req.paymentMethod() == PaymentMethod.CASH_ON_DELIVERY ? PaymentStatus.UNPAID : PaymentStatus.PENDING);
        order.setPayment(payment);

        return Mappers.order(orders.save(order));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> listOwn(Pageable pageable) {
        Page<Order> page = orders.findByUserId(currentUser.getAuthenticatedUser().getId(), pageable);
        return PageResponse.of(page, Mappers::order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOwn(UUID id) { return Mappers.order(findOwned(id)); }

    /** Customer cancellation: only PENDING/CONFIRMED orders, and only with at least 24 hours before delivery. */
    @Transactional
    public OrderResponse cancelOwn(UUID id) {
        User caller = currentUser.getAuthenticatedUser();
        Order order = findOwned(id);
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED)
            throw Errors.conflict("This order can no longer be cancelled (status: " + order.getStatus() + ")");
        ZonedDateTime deliveryAt = ZonedDateTime.of(order.getDeliveryDate(), order.getDeliveryTime(), AppConfig.BUSINESS_ZONE);
        if (deliveryAt.isBefore(ZonedDateTime.now(clock).plusHours(MIN_HOURS_BEFORE_CANCELLATION)))
            throw Errors.conflict("Orders can only be cancelled at least " + MIN_HOURS_BEFORE_CANCELLATION + " hours before delivery");
        changeStatus(order, OrderStatus.CANCELLED, users.getReferenceById(caller.getId()));
        return Mappers.order(orders.save(order));
    }

    // ---- admin ----

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> adminList(OrderStatus status, Pageable pageable) {
        Page<Order> page = status == null ? orders.findAll(pageable) : orders.findByStatus(status, pageable);
        return PageResponse.of(page, Mappers::order);
    }

    @Transactional(readOnly = true)
    public OrderResponse adminGet(UUID id) { return Mappers.order(findAny(id)); }

    @Transactional
    public OrderResponse adminUpdateStatus(UUID id, OrderStatus target) {
        Order order = findAny(id);
        if (!order.getStatus().canTransitionTo(target))
            throw Errors.conflict("Invalid status change: " + order.getStatus() + " -> " + target);
        changeStatus(order, target, users.getReferenceById(currentUser.getAuthenticatedUser().getId()));
        return Mappers.order(orders.save(order));
    }

    private void changeStatus(Order order, OrderStatus target, User actor) {
        order.addHistory(new OrderStatusHistory(order.getStatus(), target, actor, Instant.now(clock)));
        order.setStatus(target);
        // Payments are simulated, so "refund" only records that a paid order was cancelled. No money moves.
        if (target == OrderStatus.CANCELLED && order.getPayment() != null
                && order.getPayment().getStatus() == PaymentStatus.PAID) {
            order.getPayment().setStatus(PaymentStatus.REFUNDED);
        }
    }

    private Order findOwned(UUID id) {
        return orders.findByIdAndUserId(id, currentUser.getAuthenticatedUser().getId())
                .orElseThrow(() -> Errors.notFound("Order not found"));
    }

    private Order findAny(UUID id) {
        return orders.findById(id).orElseThrow(() -> Errors.notFound("Order not found"));
    }
}
