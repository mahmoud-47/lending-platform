package com.lendingplatform.loan.service;

import com.lendingplatform.loan.repository.LoanRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class LoanRefGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final LoanRepository loanRepository;

    public LoanRefGenerator(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    public String generate() {
        String datePart = LocalDate.now().format(DATE_FORMAT);
        String candidate;
        do {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
            candidate = "LN-" + datePart + "-" + suffix;
        } while (loanRepository.findByLoanRef(candidate).isPresent());
        return candidate;
    }
}
