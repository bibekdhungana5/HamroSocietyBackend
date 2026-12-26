package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.LocationPin;
import com.hamrosociety.dto.request.EmergencyAlertRequest;
import com.hamrosociety.dto.response.EmergencyAlertResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.AlertStatus;
import com.hamrosociety.enums.NotificationType;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.EmergencyAlertMapper;
import com.hamrosociety.model.EmergencyAlert;
import com.hamrosociety.repository.EmergencyAlertRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.EmergencyAlertService;
import com.hamrosociety.service.Interface.NotificationService;
import com.hamrosociety.service.Interface.NotificationService.Message;
import com.hamrosociety.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmergencyAlertServiceImpl implements EmergencyAlertService {

    private final EmergencyAlertRepository emergencyAlertRepository;
    private final SocietyRepository societyRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final NotificationService notificationService;
    private final EmergencyAlertMapper emergencyAlertMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public List<EmergencyAlertResponse> active() {
        return emergencyAlertRepository
                .findBySocietyIdAndStatusOrderBySentAtDesc(currentUser.societyId(), AlertStatus.ACTIVE).stream()
                .map(emergencyAlertMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EmergencyAlertResponse> history(int page, int size) {
        return PageResponse.of(emergencyAlertRepository
                .findBySocietyIdOrderBySentAtDesc(currentUser.societyId(), PageUtil.of(page, size))
                .map(emergencyAlertMapper::toResponse));
    }

    @Override
    @Transactional
    public EmergencyAlertResponse send(EmergencyAlertRequest request) {
        EmergencyAlert alert = new EmergencyAlert();
        alert.setSociety(societyRepository.getReferenceById(currentUser.societyId()));
        alert.setSentBy(societyMemberRepository.getReferenceById(currentUser.memberId()));
        alert.setAlertType(request.alertType());
        alert.setSeverity(request.severity());
        alert.setTitle(request.title().trim());
        alert.setMessage(request.message().trim());
        alert.setSentAt(LocalDateTime.now());
        alert.setPin(LocationPin.toPin(request.location()));
        emergencyAlertRepository.save(alert);

        notificationService.notifySociety(currentUser.societyId(), new Message(NotificationType.EMERGENCY,
                "EMERGENCY: " + alert.getTitle(), alert.getMessage(), "EMERGENCY_ALERT", alert.getId()));
        return emergencyAlertMapper.toResponse(alert);
    }

    @Override
    @Transactional
    public EmergencyAlertResponse resolve(UUID alertId) {
        EmergencyAlert alert = emergencyAlertRepository.findByIdAndSocietyIdForUpdate(alertId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Alert"));
        if (alert.getStatus() == AlertStatus.RESOLVED) {
            throw ApiException.conflict("This alert is already resolved");
        }
        alert.setStatus(AlertStatus.RESOLVED);
        return emergencyAlertMapper.toResponse(alert);
    }
}
