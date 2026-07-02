package com.lendingplatform.customer.mapper;

import com.lendingplatform.customer.domain.CreditProfile;
import com.lendingplatform.customer.domain.Customer;
import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    CustomerResponse toResponse(Customer customer);

    CreditProfileResponse toResponse(CreditProfile creditProfile);
}
