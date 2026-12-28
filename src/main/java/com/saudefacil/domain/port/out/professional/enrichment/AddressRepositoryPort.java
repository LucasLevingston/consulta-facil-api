package com.saudefacil.domain.port.out.professional.enrichment;

import com.saudefacil.domain.entity.Address;

import java.util.Optional;

public interface AddressRepositoryPort {

    Address save(Address address);

    Optional<Address> findByUserId(String userId);
}
