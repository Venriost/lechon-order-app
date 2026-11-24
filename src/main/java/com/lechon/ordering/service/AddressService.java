package com.lechon.ordering.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumSet;
import java.util.UUID;
import com.lechon.ordering.entity.Address;
import com.lechon.ordering.entity.OrderStatus;
import com.lechon.ordering.repository.AddressRepository;
import com.lechon.ordering.repository.OrderRepository;
import com.lechon.ordering.repository.UserRepository;
import com.lechon.ordering.request.AddressRequest;
import com.lechon.ordering.response.AddressResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.util.Errors;
import com.lechon.ordering.util.FindAuthenticatedUser;
import com.lechon.ordering.util.Mappers;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AddressService {
    private final AddressRepository addresses;
    private final OrderRepository orders;
    private final UserRepository users;
    private final FindAuthenticatedUser currentUser;

    public AddressService(AddressRepository addresses, OrderRepository orders, UserRepository users,
                          FindAuthenticatedUser currentUser) {
        this.addresses = addresses; this.orders = orders; this.users = users; this.currentUser = currentUser;
    }

    @Transactional
    public AddressResponse create(AddressRequest r) {
        return Mappers.address(createEntity(r));
    }

    /** Also used by order creation when the customer supplies a new address inline. */
    @Transactional
    public Address createEntity(AddressRequest r) {
        Address a = new Address();
        a.setUser(users.getReferenceById(currentUser.getAuthenticatedUser().getId()));
        apply(a, r);
        return addresses.save(a);
    }

    @Transactional(readOnly = true)
    public PageResponse<AddressResponse> list(Pageable p) {
        return PageResponse.of(addresses.findByUserId(currentUser.getAuthenticatedUser().getId(), p), Mappers::address);
    }

    @Transactional(readOnly = true)
    public AddressResponse get(UUID id) { return Mappers.address(findOwned(id)); }

    @Transactional
    public AddressResponse update(UUID id, AddressRequest r) {
        Address a = findOwned(id);
        apply(a, r); // Existing orders keep their own delivery snapshot.
        return Mappers.address(addresses.save(a));
    }

    /** Blocked only while an order that used this address is still in progress. */
    @Transactional
    public void delete(UUID id) {
        Address a = findOwned(id);
        if (orders.existsBySourceAddressIdAndStatusNotIn(id, EnumSet.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED)))
            throw Errors.conflict("This address is used by an order that is still in progress");
        addresses.delete(a);
    }

    private Address findOwned(UUID id) {
        return addresses.findByIdAndUserId(id, currentUser.getAuthenticatedUser().getId())
                .orElseThrow(() -> Errors.notFound("Address not found"));
    }

    private void apply(Address a, AddressRequest r) {
        a.setLabel(r.label());
        a.setFullAddress(r.fullAddress().trim());
        a.setLatitude(r.latitude().setScale(7, RoundingMode.HALF_UP));
        a.setLongitude(r.longitude().setScale(7, RoundingMode.HALF_UP));
        a.setDeliveryInstructions(r.deliveryInstructions());
    }
}
