package com.harmony.medsched.service;

import com.harmony.medsched.dto.*;
import com.harmony.medsched.entity.*;
import com.harmony.medsched.exception.BusinessException;
import com.harmony.medsched.repository.*;
import com.harmony.medsched.websocket.QueueRealtimeService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SchedulingService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final ExamOrderRepository examOrderRepository;
    private final ReturnVisitRequestRepository returnVisitRequestRepository;
    private final QueueRealtimeService queueRealtimeService;
    private final SchedulingPolicyService schedulingPolicyService;

    private final Map<Long, Object> doctorLocks = new ConcurrentHashMap<>();
    private final Map<Long, DispatchState> dispatchStates = new ConcurrentHashMap<>();

    public SchedulingService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            ExamOrderRepository examOrderRepository,
            ReturnVisitRequestRepository returnVisitRequestRepository,
            QueueRealtimeService queueRealtimeService,
            SchedulingPolicyService schedulingPolicyService
    ) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.examOrderRepository = examOrderRepository;
        this.returnVisitRequestRepository = returnVisitRequestRepository;
        this.queueRealtimeService = queueRealtimeService;
        this.schedulingPolicyService = schedulingPolicyService;
    }

    @Transactional
    public AppointmentDto createAppointment(AuthPrincipal principal, AppointmentCreateRequest request) {
        requirePatient(principal);
        validateLocation(request.latitude(), request.longitude());
        if (request.type() == AppointmentType.RETURN) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "回诊号请通过检查后回诊申请流程生成");
        }

        Patient patient = patientRepository.findById(principal.patientId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "患者不存在"));
        Doctor doctor = doctorRepository.findById(request.doctorId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "医生不存在"));

        Object lock = doctorLocks.computeIfAbsent(doctor.getId(), k -> new Object());
        synchronized (lock) {
            Integer max = appointmentRepository.findMaxQueueNumber(doctor.getId(), request.visitDate());
            int nextQueueNo = (max == null ? 0 : max) + 1;

            Appointment appointment = new Appointment();
            appointment.setPatient(patient);
            appointment.setDoctor(doctor);
            appointment.setVisitDate(request.visitDate());
            appointment.setType(AppointmentType.INITIAL);
            appointment.setStatus(QueueStatus.WAITING);
            appointment.setQueueNumber(nextQueueNo);

            Appointment saved = appointmentRepository.save(appointment);
            queueRealtimeService.notifyQueueChanged(saved.getDoctor().getId(), saved.getVisitDate(), "APPOINTMENT_CREATED", saved.getId());
            return toDto(saved);
        }
    }

    @Transactional(readOnly = true)
    public QueueSnapshotDto getQueueSnapshot(Long doctorId, LocalDate visitDate) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "医生不存在"));

        Appointment called = appointmentRepository
                .findTopByDoctorIdAndVisitDateAndStatusOrderByCalledAtDesc(doctor.getId(), visitDate, QueueStatus.CALLED)
                .orElse(null);

        List<AppointmentDto> waiting = appointmentRepository
                .findByDoctorIdAndVisitDateAndStatusOrderByCreatedAtAsc(doctor.getId(), visitDate, QueueStatus.WAITING)
                .stream()
                .map(this::toDto)
                .toList();

        return new QueueSnapshotDto(called == null ? null : toDto(called), waiting);
    }

    @Transactional(readOnly = true)
    public List<AppointmentDto> getPatientAppointments(AuthPrincipal principal) {
        requirePatient(principal);
        return appointmentRepository.findByPatientIdOrderByCreatedAtDesc(principal.patientId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamOrderDto> getPatientExamOrders(AuthPrincipal principal) {
        requirePatient(principal);
        return examOrderRepository.findByAppointmentPatientIdOrderByCreatedAtDesc(principal.patientId())
                .stream()
                .map(this::toExamDto)
                .toList();
    }

    @Transactional
    public ExamOrderDto finishExam(AuthPrincipal principal, Long examOrderId) {
        requirePatient(principal);
        ExamOrder examOrder = examOrderRepository.findById(examOrderId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "检查单不存在"));

        if (!examOrder.getAppointment().getPatient().getId().equals(principal.patientId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能操作他人的检查单");
        }
        examOrder.setStatus(ExamStatus.FINISHED);
        examOrder.setFinishedAt(LocalDateTime.now());
        return toExamDto(examOrderRepository.save(examOrder));
    }

    @Transactional
    public ReturnVisitRequestDto applyReturnVisit(AuthPrincipal principal, ReturnVisitApplyRequest request) {
        requirePatient(principal);

        Patient patient = patientRepository.findById(principal.patientId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "患者不存在"));
        Doctor doctor = doctorRepository.findById(request.doctorId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "医生不存在"));
        ExamOrder examOrder = examOrderRepository.findById(request.examOrderId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "检查单不存在"));

        if (!examOrder.getAppointment().getPatient().getId().equals(patient.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "检查单不属于当前患者");
        }
        if (examOrder.getStatus() != ExamStatus.FINISHED) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "检查单未完成，不能申请回诊");
        }

        ReturnVisitRequest entity = new ReturnVisitRequest();
        entity.setPatient(patient);
        entity.setDoctor(doctor);
        entity.setExamOrder(examOrder);
        entity.setStatus(ReturnRequestStatus.PENDING);
        return toReturnVisitDto(returnVisitRequestRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<ReturnVisitRequestDto> getPatientReturnRequests(AuthPrincipal principal) {
        requirePatient(principal);
        return returnVisitRequestRepository.findByPatientIdOrderByCreatedAtDesc(principal.patientId())
                .stream()
                .map(this::toReturnVisitDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public QueueSnapshotDto getDoctorQueue(AuthPrincipal principal, LocalDate visitDate) {
        requireDoctor(principal);
        return getQueueSnapshot(principal.doctorId(), visitDate);
    }

    @Transactional
    public AppointmentDto callNext(AuthPrincipal principal, LocalDate visitDate) {
        requireDoctor(principal);
        Long doctorId = principal.doctorId();

        Object lock = doctorLocks.computeIfAbsent(doctorId, k -> new Object());
        synchronized (lock) {
            Appointment current = appointmentRepository
                    .findTopByDoctorIdAndVisitDateAndStatusOrderByCalledAtDesc(doctorId, visitDate, QueueStatus.CALLED)
                    .orElse(null);
            if (current != null) {
                throw new BusinessException(HttpStatus.CONFLICT, "当前已有叫号患者，请先完成诊疗");
            }

            List<Appointment> waiting = appointmentRepository
                    .findByDoctorIdAndVisitDateAndStatusOrderByCreatedAtAsc(doctorId, visitDate, QueueStatus.WAITING);
            if (waiting.isEmpty()) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "当前没有待叫号患者");
            }

            Appointment next = selectNextByCrossQueue(doctorId, visitDate, waiting);
            next.setStatus(QueueStatus.CALLED);
            next.setCalledAt(LocalDateTime.now());
            Appointment saved = appointmentRepository.save(next);
            queueRealtimeService.notifyQueueChanged(saved.getDoctor().getId(), saved.getVisitDate(), "NEXT_CALLED", saved.getId());
            return toDto(saved);
        }
    }

    @Transactional
    public AppointmentDto completeCurrent(AuthPrincipal principal, Long appointmentId) {
        requireDoctor(principal);
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "就诊记录不存在"));

        if (!appointment.getDoctor().getId().equals(principal.doctorId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能操作其他医生的就诊记录");
        }
        if (appointment.getStatus() != QueueStatus.CALLED) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "仅叫号中的就诊记录可完成");
        }

        appointment.setStatus(QueueStatus.COMPLETED);
        appointment.setCompletedAt(LocalDateTime.now());
        Appointment saved = appointmentRepository.save(appointment);
        queueRealtimeService.notifyQueueChanged(saved.getDoctor().getId(), saved.getVisitDate(), "APPOINTMENT_COMPLETED", saved.getId());
        return toDto(saved);
    }

    @Transactional
    public ExamOrderDto createExamOrder(AuthPrincipal principal, Long appointmentId, ExamCreateRequest request) {
        requireDoctor(principal);
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "就诊记录不存在"));

        if (!appointment.getDoctor().getId().equals(principal.doctorId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能为其他医生患者开单");
        }

        ExamOrder examOrder = new ExamOrder();
        examOrder.setAppointment(appointment);
        examOrder.setItemName(request.itemName());
        examOrder.setStatus(ExamStatus.CREATED);
        return toExamDto(examOrderRepository.save(examOrder));
    }

    @Transactional(readOnly = true)
    public List<ReturnVisitRequestDto> listPendingReturnRequests(AuthPrincipal principal) {
        requireDoctor(principal);
        return returnVisitRequestRepository
                .findByDoctorIdAndStatusOrderByCreatedAtAsc(principal.doctorId(), ReturnRequestStatus.PENDING)
                .stream()
                .map(this::toReturnVisitDto)
                .toList();
    }

    @Transactional
    public ReturnVisitRequestDto approveReturnRequest(AuthPrincipal principal, Long requestId, LocalDate visitDate) {
        requireDoctor(principal);

        ReturnVisitRequest request = returnVisitRequestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "回诊申请不存在"));
        if (!request.getDoctor().getId().equals(principal.doctorId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能审批其他医生回诊申请");
        }
        if (request.getStatus() != ReturnRequestStatus.PENDING) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该申请已处理");
        }

        request.setStatus(ReturnRequestStatus.APPROVED);
        returnVisitRequestRepository.save(request);

        Object lock = doctorLocks.computeIfAbsent(request.getDoctor().getId(), k -> new Object());
        synchronized (lock) {
            Appointment appointment = new Appointment();
            appointment.setDoctor(request.getDoctor());
            appointment.setPatient(request.getPatient());
            appointment.setType(AppointmentType.RETURN);
            appointment.setStatus(QueueStatus.WAITING);
            appointment.setVisitDate(visitDate);

            Integer max = appointmentRepository.findMaxQueueNumber(request.getDoctor().getId(), visitDate);
            appointment.setQueueNumber((max == null ? 0 : max) + 1);
            Appointment saved = appointmentRepository.save(appointment);
            queueRealtimeService.notifyQueueChanged(saved.getDoctor().getId(), saved.getVisitDate(), "RETURN_APPROVED", saved.getId());
        }

        return toReturnVisitDto(request);
    }

    @Transactional
    public ReturnVisitRequestDto rejectReturnRequest(AuthPrincipal principal, Long requestId, String reason) {
        requireDoctor(principal);

        ReturnVisitRequest request = returnVisitRequestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "回诊申请不存在"));
        if (!request.getDoctor().getId().equals(principal.doctorId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能审批其他医生回诊申请");
        }
        if (request.getStatus() != ReturnRequestStatus.PENDING) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该申请已处理");
        }

        request.setStatus(ReturnRequestStatus.REJECTED);
        request.setRejectReason(reason == null || reason.isBlank() ? "医生拒绝" : reason.trim());
        return toReturnVisitDto(returnVisitRequestRepository.save(request));
    }

    private Appointment selectNextByCrossQueue(Long doctorId, LocalDate visitDate, List<Appointment> waiting) {
        List<Appointment> initialQueue = new ArrayList<>();
        List<Appointment> returnQueue = new ArrayList<>();

        for (Appointment appointment : waiting) {
            if (appointment.getType() == AppointmentType.RETURN) {
                returnQueue.add(appointment);
            } else {
                initialQueue.add(appointment);
            }
        }

        DispatchState state = dispatchStates.computeIfAbsent(doctorId, id -> new DispatchState(visitDate));
        if (!state.date.equals(visitDate)) {
            state.resetForDate(visitDate);
        }
        SchedulingPolicyDto policy = schedulingPolicyService.getPolicy();

        if (initialQueue.isEmpty()) {
            state.servedReturn++;
            return returnQueue.get(0);
        }
        if (returnQueue.isEmpty()) {
            state.servedInitial++;
            return initialQueue.get(0);
        }

        double initialScore = (state.servedInitial + 1.0) / policy.initialWeight();
        double returnScore = (state.servedReturn + 1.0) / policy.returnWeight();

        if (initialScore <= returnScore) {
            state.servedInitial++;
            return initialQueue.get(0);
        }
        state.servedReturn++;
        return returnQueue.get(0);
    }

    private static final class DispatchState {
        private LocalDate date;
        private int servedInitial;
        private int servedReturn;

        private DispatchState(LocalDate date) {
            this.date = date;
        }

        private void resetForDate(LocalDate targetDate) {
            this.date = targetDate;
            this.servedInitial = 0;
            this.servedReturn = 0;
        }
    }

    private void validateLocation(Double latitude, Double longitude) {
        // Simulated geofence: near hospital center point
        double hospitalLat = 31.2304;
        double hospitalLng = 121.4737;
        double distanceKm = distanceInKm(latitude, longitude, hospitalLat, hospitalLng);
        if (distanceKm > 3.0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "位置校验失败：请在医院3km范围内挂号（当前距离约 " + String.format("%.2f", distanceKm) + "km）");
        }
    }

    private double distanceInKm(double lat1, double lon1, double lat2, double lon2) {
        double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    private void requirePatient(AuthPrincipal principal) {
        if (principal.patientId() == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "当前账号不是患者账号");
        }
    }

    private void requireDoctor(AuthPrincipal principal) {
        if (principal.doctorId() == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "当前账号不是医生账号");
        }
    }

    public AppointmentDto toDto(Appointment appointment) {
        return new AppointmentDto(
                appointment.getId(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getName(),
                appointment.getPatient().getId(),
                appointment.getPatient().getName(),
                appointment.getVisitDate(),
                appointment.getType(),
                appointment.getStatus(),
                appointment.getQueueNumber(),
                appointment.getCreatedAt(),
                appointment.getCalledAt(),
                appointment.getCompletedAt()
        );
    }

    private ExamOrderDto toExamDto(ExamOrder examOrder) {
        return new ExamOrderDto(
                examOrder.getId(),
                examOrder.getAppointment().getId(),
                examOrder.getItemName(),
                examOrder.getStatus(),
                examOrder.getCreatedAt(),
                examOrder.getFinishedAt()
        );
    }

    private ReturnVisitRequestDto toReturnVisitDto(ReturnVisitRequest request) {
        return new ReturnVisitRequestDto(
                request.getId(),
                request.getPatient().getId(),
                request.getPatient().getName(),
                request.getDoctor().getId(),
                request.getDoctor().getName(),
                request.getExamOrder().getId(),
                request.getStatus(),
                request.getRejectReason(),
                request.getCreatedAt()
        );
    }
}
