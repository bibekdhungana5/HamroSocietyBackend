package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.FundRequest;
import com.hamrosociety.dto.request.UpdateFundRequest;
import com.hamrosociety.dto.response.FundResponse;
import com.hamrosociety.dto.response.FundSummaryResponse;
import com.hamrosociety.dto.response.FundSummaryResponse.CategoryTotal;
import com.hamrosociety.enums.TransactionType;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.FundMapper;
import com.hamrosociety.model.Fund;
import com.hamrosociety.repository.FundRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.repository.TransactionRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.FundService;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FundServiceImpl implements FundService {

    private final FundRepository fundRepository;
    private final TransactionRepository transactionRepository;
    private final SocietyRepository societyRepository;
    private final FundMapper fundMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public List<FundResponse> list() {
        return fundRepository.findBySocietyIdOrderByName(currentUser.societyId()).stream()
                .map(fundMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FundSummaryResponse summary(LocalDate from, LocalDate to) {
        UUID societyId = currentUser.societyId();
        List<CategoryTotal> categories = transactionRepository.sumByCategory(societyId, from, to);
        BigDecimal balance = fundRepository.findBySocietyId(societyId).stream()
                .map(Fund::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new FundSummaryResponse(balance, total(categories, TransactionType.INCOME),
                total(categories, TransactionType.EXPENSE), categories);
    }

    @Override
    @Transactional
    public FundResponse create(FundRequest request) {
        UUID societyId = currentUser.societyId();
        String name = request.name().trim();
        checkNameIsFree(societyId, name);

        Fund fund = new Fund();
        fund.setSociety(societyRepository.getReferenceById(societyId));
        fund.setName(name);
        fund.setDescription(TextUtil.clean(request.description()));
        return fundMapper.toResponse(fundRepository.save(fund));
    }

    /** The row is locked, because saving a fund writes its balance too. */
    @Override
    @Transactional
    public FundResponse update(UUID fundId, UpdateFundRequest request) {
        UUID societyId = currentUser.societyId();
        Fund fund = fundRepository.findByIdAndSocietyIdForUpdate(fundId, societyId)
                .orElseThrow(() -> ApiException.notFound("Fund"));
        String name = request.name().trim();
        if (!name.equalsIgnoreCase(fund.getName())) {
            checkNameIsFree(societyId, name);
        }
        fund.setName(name);
        fund.setDescription(TextUtil.clean(request.description()));
        fund.setActive(request.active());
        return fundMapper.toResponse(fund);
    }

    private void checkNameIsFree(UUID societyId, String name) {
        if (fundRepository.existsBySocietyIdAndName(societyId, name)) {
            throw ApiException.conflict("A fund with this name already exists");
        }
    }

    private BigDecimal total(List<CategoryTotal> categories, TransactionType type) {
        return categories.stream()
                .filter(category -> category.type() == type)
                .map(CategoryTotal::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
