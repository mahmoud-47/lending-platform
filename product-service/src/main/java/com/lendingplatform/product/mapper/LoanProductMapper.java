package com.lendingplatform.product.mapper;

import com.lendingplatform.product.domain.LoanProduct;
import com.lendingplatform.product.domain.ProductFee;
import com.lendingplatform.product.dto.LoanProductResponse;
import com.lendingplatform.product.dto.ProductFeeResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface LoanProductMapper {

    LoanProductResponse toResponse(LoanProduct product);

    ProductFeeResponse toResponse(ProductFee fee);
}
