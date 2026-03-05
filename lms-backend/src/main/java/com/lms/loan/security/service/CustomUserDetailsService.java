package com.lms.loan.security.service;


import com.lms.loan.entity.Customer;
import com.lms.loan.repository.CustomerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private CustomerRepository customerRepository;

    @Override
    public UserDetails loadUserByUsername(String customerId) throws UsernameNotFoundException {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new UsernameNotFoundException("Customer not found with ID: " + customerId));

        List<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + customer.getRole().name())
        );

        return User.builder()
                .username(customer.getCustomerId())
                .password(customer.getPassword())
                .authorities(authorities)
                .accountLocked(customer.isAccountLocked())
                .disabled(false)
                .build();
    }

    public UserDetails loadUserByEmail(String email) throws UsernameNotFoundException {
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Customer not found with email: " + email));

        List<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + customer.getRole().name())
        );

        return User.builder()
                .username(customer.getCustomerId())
                .password(customer.getPassword())
                .authorities(authorities)
                .accountLocked(customer.isAccountLocked())
                .disabled(false)
                .build();
    }
}