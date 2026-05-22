package com.harmony.medsched.controller;

import com.harmony.medsched.dto.*;
import com.harmony.medsched.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/departments")
    public DepartmentDto createDepartment(@RequestBody @Valid DepartmentCreateRequest request) {
        return adminService.createDepartment(request);
    }

    @GetMapping("/departments")
    public List<DepartmentDto> listDepartments() {
        return adminService.listDepartments();
    }

    @DeleteMapping("/departments/{departmentId}")
    public void deleteDepartment(@PathVariable Long departmentId) {
        adminService.deleteDepartment(departmentId);
    }

    @PostMapping("/doctors")
    public DoctorDto createDoctor(@RequestBody @Valid DoctorCreateRequest request) {
        return adminService.createDoctor(request);
    }

    @GetMapping("/doctors")
    public List<DoctorDto> listDoctors() {
        return adminService.listDoctors();
    }

    @DeleteMapping("/doctors/{doctorId}")
    public void deleteDoctor(@PathVariable Long doctorId) {
        adminService.deleteDoctor(doctorId);
    }

    @PostMapping("/patients")
    public PatientAccountDto createPatient(@RequestBody @Valid PatientAccountCreateRequest request) {
        return adminService.createPatientAccount(request);
    }

    @GetMapping("/patients")
    public List<PatientAccountDto> listPatients() {
        return adminService.listPatientAccounts();
    }

    @PutMapping("/patients/{patientId}")
    public PatientAccountDto updatePatient(
            @PathVariable Long patientId,
            @RequestBody @Valid PatientAccountUpdateRequest request
    ) {
        return adminService.updatePatientAccount(patientId, request);
    }

    @GetMapping("/stats/queue")
    public QueueStatsDto queueStats(@RequestParam(required = false) LocalDate date) {
        return adminService.getQueueStats(date);
    }

    @GetMapping("/stats/queue-range")
    public List<QueueStatsDto> queueStatsRange(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to
    ) {
        return adminService.getQueueStatsRange(from, to);
    }

    @GetMapping("/scheduling-policy")
    public SchedulingPolicyDto getSchedulingPolicy() {
        return adminService.getSchedulingPolicy();
    }

    @PutMapping("/scheduling-policy")
    public SchedulingPolicyDto updateSchedulingPolicy(@RequestBody @Valid SchedulingPolicyUpdateRequest request) {
        return adminService.updateSchedulingPolicy(request);
    }

    @GetMapping("/scheduling-policy/compare")
    public SchedulingPolicyCompareDto compareSchedulingPolicy(
            @RequestParam(required = false) Integer initialCount,
            @RequestParam(required = false) Integer returnCount,
            @RequestParam(required = false) Integer steps
    ) {
        return adminService.compareSchedulingPolicy(initialCount, returnCount, steps);
    }
}
