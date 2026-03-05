package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.loan.dto.request.CustomerCreateRequest;
import com.lms.loan.dto.request.CustomerUpdateRequest;
import com.lms.loan.dto.response.CustomerResponse;
import com.lms.loan.entity.Customer;
import com.lms.loan.enum_.CustomerStatus;
import com.lms.loan.exception.CustomerNotFoundException;
import com.lms.loan.exception.DuplicateCustomerException;
import com.lms.loan.repository.CustomerRepository;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private CustomerServiceImpl service;

    @Test
    void createCustomer_success() {
        CustomerCreateRequest request = new CustomerCreateRequest();
        request.setName("John");
        request.setEmail("john@example.com");
        request.setPhone("9876543210");

        when(customerRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setCustomerId("C1");
            return c;
        });

        CustomerResponse response = service.createCustomer(request);

        assertNotNull(response);
        assertEquals("C1", response.getCustomerId());
        assertEquals(CustomerStatus.ACTIVE, response.getStatus());
        verify(auditService).logCreation(eq("CUSTOMER"), eq("C1"), any(Customer.class), eq("SYSTEM"), eq("ADMIN"));
    }

    @Test
    void createCustomer_duplicateEmail_throwsException() {
        CustomerCreateRequest request = new CustomerCreateRequest();
        request.setName("John");
        request.setEmail("john@example.com");
        request.setPhone("9876543210");

        when(customerRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThrows(DuplicateCustomerException.class, () -> service.createCustomer(request));
    }

    @Test
    void updateCustomer_notFound_throwsException() {
        CustomerUpdateRequest request = new CustomerUpdateRequest("John Updated", "9876543210", "Pune");
        when(customerRepository.findById("C404")).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> service.updateCustomer("C404", request, "admin"));
    }
}
