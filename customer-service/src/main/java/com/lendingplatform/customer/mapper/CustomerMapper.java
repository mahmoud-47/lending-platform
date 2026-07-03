package com.lendingplatform.customer.mapper;

import com.lendingplatform.customer.domain.CreditProfile;
import com.lendingplatform.customer.domain.Customer;
import com.lendingplatform.customer.domain.RiskBand;
import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    @Mapping(target = "riskBand", source = "riskBand")
    CustomerResponse toResponse(Customer customer, RiskBand riskBand);

    CreditProfileResponse toResponse(CreditProfile creditProfile);
}
