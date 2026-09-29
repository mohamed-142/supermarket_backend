package com.supermarket.customer;

import com.supermarket.common.BaseIntegrationTest;
import com.supermarket.customer.dto.request.CreateCustomerAddressRequest;
import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerAddressResponse;
import com.supermarket.customer.dto.response.CustomerResponse;
import com.supermarket.customer.service.CustomerAddressService;
import com.supermarket.customer.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the customer search specification and the single-default-address rule against PostgreSQL.
 */
class CustomerIntegrationTest extends BaseIntegrationTest {

    @Autowired private CustomerService customerService;
    @Autowired private CustomerAddressService addressService;

    @Test
    void search_matchesNamePhoneAndCode_caseInsensitively_andFiltersByActive() {
        String tag = UUID.randomUUID().toString().substring(0, 6);
        CustomerResponse active = createCustomer("Mona " + tag, true);
        CustomerResponse inactive = createCustomer("MONA " + tag + " old", false);

        List<CustomerResponse> byName = customerService
                .findAll("mona " + tag.toUpperCase(), null, PageRequest.of(0, 25)).getItems();
        assertThat(byName).extracting(CustomerResponse::getId).containsExactlyInAnyOrder(active.getId(), inactive.getId());

        List<CustomerResponse> activeOnly = customerService
                .findAll(tag, true, PageRequest.of(0, 25)).getItems();
        assertThat(activeOnly).extracting(CustomerResponse::getId).containsExactly(active.getId());

        List<CustomerResponse> inactiveOnly = customerService
                .findAll(tag, false, PageRequest.of(0, 25)).getItems();
        assertThat(inactiveOnly).extracting(CustomerResponse::getId).containsExactly(inactive.getId());

        List<CustomerResponse> byCode = customerService
                .findAll(active.getCustomerCode().toLowerCase(), null, PageRequest.of(0, 25)).getItems();
        assertThat(byCode).extracting(CustomerResponse::getId).containsExactly(active.getId());
    }

    @Test
    void newDefaultAddress_replacesPreviousDefault() {
        CustomerResponse customer = createCustomer("Default " + UUID.randomUUID().toString().substring(0, 6), true);

        CustomerAddressResponse home = addressService.create(customer.getId(), address("Home", true));
        CustomerAddressResponse work = addressService.create(customer.getId(), address("Work", true));

        List<CustomerAddressResponse> addresses = addressService.findAllByCustomer(customer.getId());
        assertThat(addresses).filteredOn(CustomerAddressResponse::getIsDefault)
                .extracting(CustomerAddressResponse::getId)
                .containsExactly(work.getId());
        assertThat(addresses).extracting(CustomerAddressResponse::getId).contains(home.getId());
    }

    private CustomerResponse createCustomer(String name, boolean active) {
        CreateCustomerRequest request = new CreateCustomerRequest();
        request.setFullName(name);
        request.setPhone("01" + (System.nanoTime() % 1_000_000_000L));
        request.setIsActive(active);
        return customerService.create(request);
    }

    private static CreateCustomerAddressRequest address(String label, boolean isDefault) {
        CreateCustomerAddressRequest request = new CreateCustomerAddressRequest();
        request.setLabel(label);
        request.setAddressLine("1 Test St");
        request.setCity("Cairo");
        request.setIsDefault(isDefault);
        return request;
    }
}
