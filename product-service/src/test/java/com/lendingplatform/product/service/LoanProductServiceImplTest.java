package com.lendingplatform.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.product.domain.BillingCycleType;
import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import com.lendingplatform.product.domain.LoanProduct;
import com.lendingplatform.product.domain.RepaymentStructure;
import com.lendingplatform.product.domain.TenureStructure;
import com.lendingplatform.product.domain.TenureType;
import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.LoanProductResponse;
import com.lendingplatform.product.dto.ProductFeeRequest;
import com.lendingplatform.product.exception.BusinessRuleException;
import com.lendingplatform.product.exception.ResourceNotFoundException;
import com.lendingplatform.product.mapper.LoanProductMapper;
import com.lendingplatform.product.repository.LoanProductRepository;
import com.lendingplatform.product.validation.ProductValidator;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class LoanProductServiceImplTest {

    @Mock
    private LoanProductRepository loanProductRepository;

    @Mock
    private LoanProductMapper loanProductMapper;

    private final ProductValidator productValidator = new ProductValidator();

    private LoanProductServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LoanProductServiceImpl(loanProductRepository, productValidator, loanProductMapper);
    }

    private LoanProductRequest validRequest() {
        return new LoanProductRequest(
                "QuickLoan30D",
                "desc",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(5000),
                TenureType.DAYS,
                TenureStructure.FIXED,
                30,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL,
                List.of(new ProductFeeRequest(
                        FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null, null,
                        null, null)));
    }

    @Test
    void create_savesProductWhenNameIsUnique() {
        when(loanProductRepository.existsByName("QuickLoan30D")).thenReturn(false);
        when(loanProductRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(loanProductMapper.toResponse(any(LoanProduct.class)))
                .thenReturn(new LoanProductResponse(
                        UUID.randomUUID(), "QuickLoan30D", "desc", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                        TenureType.DAYS, TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                        BillingCycleType.INDIVIDUAL, true, List.of(), null, null));

        LoanProductResponse response = service.create(validRequest());

        assertThat(response.name()).isEqualTo("QuickLoan30D");
        verify(loanProductRepository).save(any(LoanProduct.class));
    }

    @Test
    void create_rejectsDuplicateName() {
        when(loanProductRepository.existsByName("QuickLoan30D")).thenReturn(true);

        assertThatThrownBy(() -> service.create(validRequest())).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void create_rejectsInvalidRequestBeforeTouchingRepository() {
        LoanProductRequest invalid = new LoanProductRequest(
                "Bad", null, BigDecimal.valueOf(6000), BigDecimal.valueOf(5000), TenureType.DAYS,
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                BillingCycleType.INDIVIDUAL,
                List.of(new ProductFeeRequest(
                        FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null, null,
                        null, null)));

        assertThatThrownBy(() -> service.create(invalid)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void list_returnsPagedActiveProductsWhenActiveOnlyTrue() {
        Pageable pageable = PageRequest.of(0, 20);
        LoanProduct product = new LoanProduct(
                "QuickLoan30D", "desc", BigDecimal.valueOf(500), BigDecimal.valueOf(5000), TenureType.DAYS,
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null, BillingCycleType.INDIVIDUAL);
        Page<LoanProduct> page = new PageImpl<>(List.of(product));
        when(loanProductRepository.findByActiveTrue(pageable)).thenReturn(page);
        when(loanProductMapper.toResponse(product)).thenReturn(new LoanProductResponse(
                UUID.randomUUID(), "QuickLoan30D", "desc", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                TenureType.DAYS, TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                BillingCycleType.INDIVIDUAL, true, List.of(), null, null));

        Page<LoanProductResponse> result = service.list(true, pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(loanProductRepository).findByActiveTrue(pageable);
        verify(loanProductRepository, org.mockito.Mockito.never()).findAll(any(Pageable.class));
    }

    @Test
    void list_returnsAllProductsWhenActiveOnlyFalse() {
        Pageable pageable = PageRequest.of(0, 20);
        when(loanProductRepository.findAll(pageable)).thenReturn(Page.empty());

        service.list(false, pageable);

        verify(loanProductRepository).findAll(pageable);
        verify(loanProductRepository, org.mockito.Mockito.never()).findByActiveTrue(any());
    }

    @Test
    void getById_throwsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(loanProductRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deactivate_flipsActiveFlag() {
        LoanProduct product = new LoanProduct(
                "QuickLoan30D", "desc", BigDecimal.valueOf(500), BigDecimal.valueOf(5000), TenureType.DAYS,
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null, BillingCycleType.INDIVIDUAL);
        when(loanProductRepository.findById(product.getId())).thenReturn(Optional.of(product));

        service.deactivate(product.getId());

        assertThat(product.isActive()).isFalse();
    }

    @Test
    void deactivate_throwsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(loanProductRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deactivate(id)).isInstanceOf(ResourceNotFoundException.class);
    }
}
