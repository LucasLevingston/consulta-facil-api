package com.consultafacil.adapter.out.persistence.seller;

import com.consultafacil.domain.entity.Seller;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.SellerStatus;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.repository.seller.SellerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SellerRepositoryAdapterTest {

    @Mock
    SellerRepository repository;

    SellerRepositoryAdapter adapter;

    Seller seller;

    @BeforeEach
    void setUp() {
        adapter = new SellerRepositoryAdapter(repository);

        User user = User.builder()
                .id("u-1").name("Lucas").email("lucas@email.com")
                .password("pass").role(UserRole.PROFESSIONAL)
                .build();

        seller = Seller.builder()
                .id("s-1").user(user).slug("LUCAS123")
                .commissionRate(new BigDecimal("20.00"))
                .status(SellerStatus.ACTIVE)
                .build();
    }

    @Test
    void save_delegatesToRepository() {
        when(repository.save(seller)).thenReturn(seller);

        Seller result = adapter.save(seller);

        assertThat(result).isSameAs(seller);
        verify(repository).save(seller);
    }

    @Test
    void findById_found_returnsPresent() {
        when(repository.findById("s-1")).thenReturn(Optional.of(seller));

        Optional<Seller> result = adapter.findById("s-1");

        assertThat(result).isPresent().contains(seller);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(repository.findById("s-missing")).thenReturn(Optional.empty());

        Optional<Seller> result = adapter.findById("s-missing");

        assertThat(result).isEmpty();
    }

    @Test
    void findByUserId_found_returnsPresent() {
        when(repository.findByUserId("u-1")).thenReturn(Optional.of(seller));

        Optional<Seller> result = adapter.findByUserId("u-1");

        assertThat(result).isPresent().contains(seller);
    }

    @Test
    void findByUserId_notFound_returnsEmpty() {
        when(repository.findByUserId("u-none")).thenReturn(Optional.empty());

        Optional<Seller> result = adapter.findByUserId("u-none");

        assertThat(result).isEmpty();
    }

    @Test
    void findBySlug_found_returnsPresent() {
        when(repository.findBySlug("LUCAS123")).thenReturn(Optional.of(seller));

        Optional<Seller> result = adapter.findBySlug("LUCAS123");

        assertThat(result).isPresent().contains(seller);
    }

    @Test
    void findBySlug_notFound_returnsEmpty() {
        when(repository.findBySlug("UNKNOWN")).thenReturn(Optional.empty());

        Optional<Seller> result = adapter.findBySlug("UNKNOWN");

        assertThat(result).isEmpty();
    }

    @Test
    void existsBySlug_true_delegatesToRepository() {
        when(repository.existsBySlug("LUCAS123")).thenReturn(true);

        boolean exists = adapter.existsBySlug("LUCAS123");

        assertThat(exists).isTrue();
    }

    @Test
    void existsBySlug_false_delegatesToRepository() {
        when(repository.existsBySlug("NEWSLUG")).thenReturn(false);

        boolean exists = adapter.existsBySlug("NEWSLUG");

        assertThat(exists).isFalse();
    }

    @Test
    void existsByUserId_true_delegatesToRepository() {
        when(repository.existsByUserId("u-1")).thenReturn(true);

        boolean exists = adapter.existsByUserId("u-1");

        assertThat(exists).isTrue();
    }

    @Test
    void existsByUserId_false_delegatesToRepository() {
        when(repository.existsByUserId("u-new")).thenReturn(false);

        boolean exists = adapter.existsByUserId("u-new");

        assertThat(exists).isFalse();
    }

    @Test
    void findAll_returnsList() {
        when(repository.findAll()).thenReturn(List.of(seller));

        List<Seller> result = adapter.findAll();

        assertThat(result).containsExactly(seller);
        verify(repository).findAll();
    }

    @Test
    void findAll_empty_returnsEmptyList() {
        when(repository.findAll()).thenReturn(List.of());

        List<Seller> result = adapter.findAll();

        assertThat(result).isEmpty();
    }

    @Test
    void findAllByStatus_active_returnsSellers() {
        when(repository.findAllByStatus(SellerStatus.ACTIVE)).thenReturn(List.of(seller));

        List<Seller> result = adapter.findAllByStatus(SellerStatus.ACTIVE);

        assertThat(result).containsExactly(seller);
        verify(repository).findAllByStatus(SellerStatus.ACTIVE);
    }

    @Test
    void findAllByStatus_inactive_returnsEmpty() {
        when(repository.findAllByStatus(SellerStatus.INACTIVE)).thenReturn(List.of());

        List<Seller> result = adapter.findAllByStatus(SellerStatus.INACTIVE);

        assertThat(result).isEmpty();
    }
}
