package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.FundResponse;
import com.hamrosociety.model.Fund;
import org.springframework.stereotype.Component;

@Component
public class FundMapper {

    public FundResponse toResponse(Fund fund) {
        return new FundResponse(fund.getId(), fund.getName(), fund.getDescription(), fund.getBalance(), fund.isActive());
    }
}
