package com.lendingplatform.product.service;

import com.lendingplatform.product.domain.LoanProduct;
import com.lendingplatform.product.domain.ProductFee;
import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.LoanProductResponse;
import com.lendingplatform.product.dto.ProductFeeRequest;
import com.lendingplatform.product.exception.BusinessRuleException;
import com.lendingplatform.product.exception.ResourceNotFoundException;
import com.lendingplatform.product.mapper.LoanProductMapper;
import com.lendingplatform.product.repository.LoanProductRepository;
import com.lendingplatform.product.validation.ProductValidator;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanProductServiceImpl implements LoanProductService {

    private final LoanProductRepository loanProductRepository;
    private final ProductValidator productValidator;
    private final LoanProductMapper loanProductMapper;

    public LoanProductServiceImpl(
            LoanProductRepository loanProductRepository,
            ProductValidator productValidator,
            LoanProductMapper loanProductMapper) {
        this.loanProductRepository = loanProductRepository;
        this.productValidator = productValidator;
        this.loanProductMapper = loanProductMapper;
    }

    @Override
    @Transactional
    public LoanProductResponse create(LoanProductRequest request) {
        productValidator.validate(request);
        if (loanProductRepository.existsByName(request.name())) {
            throw new BusinessRuleException("a product named '" + request.name() + "' already exists");
        }

        LoanProduct product = new LoanProduct(
                request.name(),
                request.description(),
                request.minAmount(),
                request.maxAmount(),
                request.tenureType(),
                request.tenureStructure(),
                request.tenureValue(),
                request.minTenure(),
                request.maxTenure(),
                request.repaymentStructure(),
                request.installmentCount(),
                request.billingCycleType());
        product.replaceFees(toFees(request.fees()));

        return loanProductMapper.toResponse(loanProductRepository.save(product));
    }

    @Override
    @Transactional(readOnly = true)
    public LoanProductResponse getById(UUID id) {
        return loanProductMapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LoanProductResponse> list(boolean activeOnly, Pageable pageable) {
        Page<LoanProduct> products = activeOnly
                ? loanProductRepository.findByActiveTrue(pageable)
                : loanProductRepository.findAll(pageable);
        return products.map(loanProductMapper::toResponse);
    }

    @Override
    @Transactional
    public LoanProductResponse update(UUID id, LoanProductRequest request) {
        productValidator.validate(request);
        LoanProduct product = findOrThrow(id);

        if (!product.getName().equals(request.name()) && loanProductRepository.existsByName(request.name())) {
            throw new BusinessRuleException("a product named '" + request.name() + "' already exists");
        }

        product.setName(request.name());
        product.setDescription(request.description());
        product.setMinAmount(request.minAmount());
        product.setMaxAmount(request.maxAmount());
        product.setTenureType(request.tenureType());
        product.setTenureStructure(request.tenureStructure());
        product.setTenureValue(request.tenureValue());
        product.setMinTenure(request.minTenure());
        product.setMaxTenure(request.maxTenure());
        product.setRepaymentStructure(request.repaymentStructure());
        product.setInstallmentCount(request.installmentCount());
        product.setBillingCycleType(request.billingCycleType());
        product.replaceFees(toFees(request.fees()));

        return loanProductMapper.toResponse(product);
    }

    @Override
    @Transactional
    public void deactivate(UUID id) {
        findOrThrow(id).deactivate();
    }

    private LoanProduct findOrThrow(UUID id) {
        return loanProductRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("product " + id + " not found"));
    }

    private List<ProductFee> toFees(List<ProductFeeRequest> requests) {
        return requests.stream()
                .map(fee -> new ProductFee(
                        fee.feeType(),
                        fee.chargeMode(),
                        fee.amount(),
                        fee.rate(),
                        fee.daysAfterDue(),
                        fee.serviceFeeTiming(),
                        fee.daysAfterDisbursement(),
                        fee.accrualGracePeriodDays(),
                        fee.maxAccrualAmount()))
                .toList();
    }
}
