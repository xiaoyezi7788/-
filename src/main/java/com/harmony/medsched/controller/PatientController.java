package com.harmony.medsched.controller;

import com.harmony.medsched.dto.*;
import com.harmony.medsched.service.AuthPrincipal;
import com.harmony.medsched.service.SchedulingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/patient")
public class PatientController {

    private final SchedulingService schedulingService;

    public PatientController(SchedulingService schedulingService) {
        this.schedulingService = schedulingService;
    }

    @PostMapping("/appointments")
    public AppointmentDto createAppointment(@RequestBody @Valid AppointmentCreateRequest request, HttpServletRequest httpRequest) {
        AuthPrincipal principal = AuthRequestUtil.principal(httpRequest);
        return schedulingService.createAppointment(principal, request);
    }

    @GetMapping("/appointments")
    public List<AppointmentDto> myAppointments(HttpServletRequest httpRequest) {
        return schedulingService.getPatientAppointments(AuthRequestUtil.principal(httpRequest));
    }

    @GetMapping("/queue")
    public QueueSnapshotDto queueSnapshot(
            @RequestParam Long doctorId,
            @RequestParam LocalDate visitDate
    ) {
        return schedulingService.getQueueSnapshot(doctorId, visitDate);
    }

    @GetMapping("/exams")
    public List<ExamOrderDto> myExamOrders(HttpServletRequest httpRequest) {
        return schedulingService.getPatientExamOrders(AuthRequestUtil.principal(httpRequest));
    }

    @PostMapping("/exams/{examOrderId}/finish")
    public ExamOrderDto finishExam(@PathVariable Long examOrderId, HttpServletRequest httpRequest) {
        return schedulingService.finishExam(AuthRequestUtil.principal(httpRequest), examOrderId);
    }

    @PostMapping("/return-requests")
    public ReturnVisitRequestDto applyReturnVisit(@RequestBody @Valid ReturnVisitApplyRequest request, HttpServletRequest httpRequest) {
        return schedulingService.applyReturnVisit(AuthRequestUtil.principal(httpRequest), request);
    }

    @GetMapping("/return-requests")
    public List<ReturnVisitRequestDto> myReturnRequests(HttpServletRequest httpRequest) {
        return schedulingService.getPatientReturnRequests(AuthRequestUtil.principal(httpRequest));
    }
}
