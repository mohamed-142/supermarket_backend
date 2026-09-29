package com.supermarket.customer.service;

import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.customer.dto.request.CreateCustomerAddressRequest;
import com.supermarket.customer.dto.request.UpdateCustomerAddressRequest;
import com.supermarket.customer.dto.response.CustomerAddressResponse;
import com.supermarket.customer.entity.Customer;
import com.supermarket.customer.entity.CustomerAddress;
import com.supermarket.customer.mapper.CustomerAddressMapper;
import com.supermarket.customer.repository.CustomerAddressRepository;
import com.supermarket.customer.repository.CustomerRepository;
import com.supermarket.customer.service.impl.CustomerAddressServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerAddressServiceTest {

    @Mock private CustomerAddressRepository addressRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerAddressMapper addressMapper;
    @InjectMocks private CustomerAddressServiceImpl addressService;

    private Customer customer;
    private CustomerAddress address;
    private CustomerAddressResponse addressResponse;

    @BeforeEach
    void setUp() {
        customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);

        address = new CustomerAddress();
        ReflectionTestUtils.setField(address, "id", 5L);
        address.setCustomer(customer);
        address.setLabel("Home");

        addressResponse = new CustomerAddressResponse();
        addressResponse.setId(5L);
        addressResponse.setCustomerId(1L);
        addressResponse.setLabel("Home");
    }

    // --- create ---

    @Test
    void create_success_linksAddressToCustomer() {
        CreateCustomerAddressRequest request = createRequest(false);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(addressMapper.toEntity(request)).thenReturn(address);
        when(addressRepository.save(address)).thenReturn(address);
        when(addressMapper.toResponse(address)).thenReturn(addressResponse);

        CustomerAddressResponse result = addressService.create(1L, request);

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(address.getCustomer()).isSameAs(customer);
        verify(addressRepository, never()).clearDefaultForCustomer(anyLong());
    }

    @Test
    void create_asDefault_clearsPreviousDefault() {
        CreateCustomerAddressRequest request = createRequest(true);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(addressMapper.toEntity(request)).thenReturn(address);
        when(addressRepository.save(address)).thenReturn(address);
        when(addressMapper.toResponse(address)).thenReturn(addressResponse);

        addressService.create(1L, request);

        verify(addressRepository).clearDefaultForCustomer(1L);
    }

    @Test
    void create_customerNotFound_throwsResourceNotFoundException() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.create(99L, createRequest(false)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found");
        verify(addressRepository, never()).save(any());
    }

    // --- findById ---

    @Test
    void findById_success() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(addressRepository.findByIdAndCustomerId(5L, 1L)).thenReturn(Optional.of(address));
        when(addressMapper.toResponse(address)).thenReturn(addressResponse);

        assertThat(addressService.findById(1L, 5L).getLabel()).isEqualTo("Home");
    }

    @Test
    void findById_addressOfAnotherCustomer_throwsResourceNotFoundException() {
        when(customerRepository.existsById(2L)).thenReturn(true);
        when(addressRepository.findByIdAndCustomerId(5L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.findById(2L, 5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Address not found");
    }

    @Test
    void findById_customerNotFound_throwsResourceNotFoundException() {
        when(customerRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> addressService.findById(99L, 5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found");
    }

    // --- findAllByCustomer ---

    @Test
    void findAllByCustomer_success() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(addressRepository.findAllByCustomerId(1L)).thenReturn(List.of(address));
        when(addressMapper.toResponse(address)).thenReturn(addressResponse);

        assertThat(addressService.findAllByCustomer(1L)).containsExactly(addressResponse);
    }

    // --- update ---

    @Test
    void update_success() {
        UpdateCustomerAddressRequest request = updateRequest(false);
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(addressRepository.findByIdAndCustomerId(5L, 1L)).thenReturn(Optional.of(address));
        when(addressRepository.save(address)).thenReturn(address);
        when(addressMapper.toResponse(address)).thenReturn(addressResponse);

        addressService.update(1L, 5L, request);

        verify(addressMapper).updateEntity(request, address);
        verify(addressRepository, never()).clearDefaultForCustomer(anyLong());
    }

    @Test
    void update_asDefault_clearsPreviousDefault() {
        UpdateCustomerAddressRequest request = updateRequest(true);
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(addressRepository.findByIdAndCustomerId(5L, 1L)).thenReturn(Optional.of(address));
        when(addressRepository.save(address)).thenReturn(address);
        when(addressMapper.toResponse(address)).thenReturn(addressResponse);

        addressService.update(1L, 5L, request);

        verify(addressRepository).clearDefaultForCustomer(1L);
    }

    @Test
    void update_addressNotFound_throwsResourceNotFoundException() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(addressRepository.findByIdAndCustomerId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.update(1L, 99L, updateRequest(false)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // --- delete ---

    @Test
    void delete_success() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(addressRepository.existsByIdAndCustomerId(5L, 1L)).thenReturn(true);

        addressService.delete(1L, 5L);

        verify(addressRepository).deleteById(5L);
    }

    @Test
    void delete_addressNotFound_throwsResourceNotFoundException() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(addressRepository.existsByIdAndCustomerId(99L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> addressService.delete(1L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(addressRepository, never()).deleteById(any());
    }

    private static CreateCustomerAddressRequest createRequest(boolean isDefault) {
        CreateCustomerAddressRequest request = new CreateCustomerAddressRequest();
        request.setLabel("Home");
        request.setAddressLine("1 Nile St");
        request.setCity("Cairo");
        request.setIsDefault(isDefault);
        return request;
    }

    private static UpdateCustomerAddressRequest updateRequest(boolean isDefault) {
        UpdateCustomerAddressRequest request = new UpdateCustomerAddressRequest();
        request.setLabel("Work");
        request.setAddressLine("2 Nile St");
        request.setCity("Giza");
        request.setIsDefault(isDefault);
        return request;
    }
}
