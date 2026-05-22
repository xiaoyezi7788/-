package com.harmony.medsched.controller;

import com.harmony.medsched.dto.*;
import com.harmony.medsched.service.SchedulingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctor")
public class DoctorController {

    private final SchedulingService schedulingService;

    public DoctorController(SchedulingService schedulingService) {
        this.schedulingService = schedulingService;
    }

    @GetMapping("/queue")
    public QueueSnapshotDto queue(@RequestParam(required = false) LocalDate visitDate, HttpServletRequest request) {
        LocalDate target = visitDate == null ? LocalDate.now() : visitDate;
        return schedulingService.getDoctorQueue(AuthRequestUtil.principal(request), target);
    }

    @PostMapping("/queue/call-next")
    public AppointmentDto callNext(@RequestParam(required = false) LocalDate visitDate, HttpServletRequest request) {
        LocalDate target = visitDate == null ? LocalDate.now() : visitDate;
        return schedulingService.callNext(AuthRequestUtil.principal(request), target);
    }

    @PostMapping("/appointments/{appointmentId}/complete")
    public AppointmentDto complete(@PathVariable Long appointmentId, HttpServletRequest request) {
        return schedulingService.completeCurrent(AuthRequestUtil.principal(request), appointmentId);
    }

    @PostMapping("/appointments/{appointmentId}/exam-orders")
    public ExamOrderDto createExamOrder(
            @PathVariable Long appointmentId,
            @RequestBody @Valid ExamCreateRequest createRequest,
            HttpServletRequest request
    ) {
        return schedulingService.createExamOrder(AuthRequestUtil.principal(request), appointmentId, createRequest);
    }

    @GetMapping("/return-requests/pending")
    public List<ReturnVisitRequestDto> pendingRequests(HttpServletRequest request) {
        return schedulingService.listPendingReturnRequests(AuthRequestUtil.principal(request));
    }

    @PostMapping("/return-requests/{requestId}/approve")
    public ReturnVisitRequestDto approve(
            @PathVariable Long requestId,
            @RequestParam(required = false) LocalDate visitDate,
            HttpServletRequest request
    ) {
        LocalDate target = visitDate == null ? LocalDate.now() : visitDate;
        return schedulingService.approveReturnRequest(AuthRequestUtil.principal(request), requestId, target);
    }

    @PostMapping("/return-requests/{requestId}/reject")
    public ReturnVisitRequestDto reject(
            @PathVariable Long requestId,
            @RequestBody(required = false) ReturnVisitDecisionRequest decision,
            HttpServletRequest request
    ) {
        String reason = decision == null ? null : decision.rejectReason();
        return schedulingService.rejectReturnRequest(AuthRequestUtil.principal(request), requestId, reason);
    }
}
