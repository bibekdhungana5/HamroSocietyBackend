package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.MapPoint;
import com.hamrosociety.dto.request.BoundaryRequest;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.RoadMapper;
import com.hamrosociety.model.Society;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.BoundaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BoundaryServiceImpl implements BoundaryService {

    private final SocietyRepository societyRepository;
    private final RoadMapper roadMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public List<MapPoint> get() {
        return roadMapper.toPoints(society().getBoundary());
    }

    @Override
    @Transactional
    public List<MapPoint> save(BoundaryRequest request) {

        Society society = society();
        society.setBoundary(roadMapper.toJson(request.points()));
        return roadMapper.toPoints(society.getBoundary());
    }

    @Override
    @Transactional
    public void remove() {
        society().setBoundary(null);
    }

    private Society society() {
        return societyRepository.findById(currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Society"));
    }
}
