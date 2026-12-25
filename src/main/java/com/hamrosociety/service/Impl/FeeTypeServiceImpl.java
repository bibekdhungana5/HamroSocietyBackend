package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.FeeTypeRequest;
import com.hamrosociety.dto.response.FeeTypeResponse;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.FeeMapper;
import com.hamrosociety.model.FeeType;
import com.hamrosociety.repository.FeeTypeRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.FeeTypeService;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FeeTypeServiceImpl implements FeeTypeService {

    private final FeeTypeRepository feeTypeRepository;
    private final SocietyRepository societyRepository;
    private final FeeMapper feeMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public List<FeeTypeResponse> list() {
        return feeTypeRepository.findBySocietyIdOrderByName(currentUser.societyId()).stream()
                .map(feeMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public FeeTypeResponse create(FeeTypeRequest request) {
        FeeType feeType = new FeeType();
        feeType.setSociety(societyRepository.getReferenceById(currentUser.societyId()));
        copy(feeType, request);
        return feeMapper.toResponse(feeTypeRepository.save(feeType));
    }

    @Override
    @Transactional
    public FeeTypeResponse update(UUID feeTypeId, FeeTypeRequest request) {
        FeeType feeType = feeTypeRepository.findByIdAndSocietyIdForUpdate(feeTypeId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Fee type"));
        copy(feeType, request);
        return feeMapper.toResponse(feeType);
    }

    private void copy(FeeType feeType, FeeTypeRequest request) {
        String name = request.name().trim();
        if (!name.equalsIgnoreCase(feeType.getName())
                && feeTypeRepository.existsBySocietyIdAndName(currentUser.societyId(), name)) {
            throw ApiException.conflict("A fee with this name already exists");
        }
        feeType.setName(name);
        feeType.setDescription(TextUtil.clean(request.description()));
        feeType.setAmount(request.amount());
        feeType.setFrequency(request.frequency());
        feeType.setActive(request.active() == null || request.active());
    }
}
