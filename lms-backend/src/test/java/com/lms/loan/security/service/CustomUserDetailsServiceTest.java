package com.lms.loan.security.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.entity.Customer;
import com.lms.loan.enum_.Role;
import com.lms.loan.repository.CustomerRepository;

class CustomUserDetailsServiceTest {

    @Test
    void loadUserByUsername_success() {
        CustomUserDetailsService service = new CustomUserDetailsService();
        CustomerRepository repository = org.mockito.Mockito.mock(CustomerRepository.class);
        ReflectionTestUtils.setField(service, "customerRepository", repository);

        Customer customer = Customer.builder()
                .customerId("C1")
                .email("john@example.com")
                .password("enc")
                .role(Role.CUSTOMER)
                .accountLocked(false)
                .build();
        when(repository.findById("C1")).thenReturn(Optional.of(customer));

        var user = service.loadUserByUsername("C1");
        assertEquals("C1", user.getUsername());
        assertEquals(1, user.getAuthorities().size());
    }

    @Test
    void loadUserByUsername_notFound_throws() {
        CustomUserDetailsService service = new CustomUserDetailsService();
        CustomerRepository repository = org.mockito.Mockito.mock(CustomerRepository.class);
        ReflectionTestUtils.setField(service, "customerRepository", repository);
        when(repository.findById("C404")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("C404"));
    }
}
