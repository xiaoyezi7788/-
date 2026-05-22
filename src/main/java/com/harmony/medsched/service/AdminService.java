package com.harmony.medsched.service;

import com.harmony.medsched.dto.*;
import com.harmony.medsched.entity.Department;
import com.harmony.medsched.entity.Doctor;
import com.harmony.medsched.entity.Patient;
import com.harmony.medsched.entity.QueueStatus;
import com.harmony.medsched.entity.Role;
import com.harmony.medsched.entity.UserAccount;
import com.harmony.medsched.exception.BusinessException;
import com.harmony.medsched.repository.AppointmentRepository;
import com.harmony.medsched.repository.DepartmentRepository;
import com.harmony.medsched.repository.DoctorRepository;
import com.harmony.medsched.repository.PatientRepository;
import com.harmony.medsched.repository.ReturnVisitRequestRepository;
import com.harmony.medsched.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final UserAccountRepository userAccountRepository;
    private final AppointmentRepository appointmentRepository;
    private final ReturnVisitRequestRepository returnVisitRequestRepository;
    private final SchedulingPolicyService schedulingPolicyService;

    public AdminService(
            DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            UserAccountRepository userAccountRepository,
            AppointmentRepository appointmentRepository,
            ReturnVisitRequestRepository returnVisitRequestRepository,
            SchedulingPolicyService schedulingPolicyService
    ) {
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.userAccountRepository = userAccountRepository;
        this.appointmentRepository = appointmentRepository;
        this.returnVisitRequestRepository = returnVisitRequestRepository;
        this.schedulingPolicyService = schedulingPolicyService;
    }

    @Transactional
    public DepartmentDto createDepartment(DepartmentCreateRequest request) {
        departmentRepository.findByName(request.name().trim()).ifPresent(d -> {
            throw new BusinessException(HttpStatus.CONFLICT, "科室已存在");
        });

        Department department = new Department();
        department.setName(request.name().trim());
        Department saved = departmentRepository.save(department);
        return new DepartmentDto(saved.getId(), saved.getName());
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> listDepartments() {
        return departmentRepository.findAll().stream()
                .map(d -> new DepartmentDto(d.getId(), d.getName()))
                .toList();
    }

    @Transactional
    public void deleteDepartment(Long departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "科室不存在"));
        if (doctorRepository.existsByDepartmentId(departmentId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "该科室下仍有关联医生，无法删除");
        }
        departmentRepository.delete(department);
    }

    @Transactional
    public DoctorDto createDoctor(DoctorCreateRequest request) {
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "科室不存在"));

        if (userAccountRepository.findByUsername(request.username().trim()).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "登录用户名已存在");
        }

        Doctor doctor = new Doctor();
        doctor.setName(request.name().trim());
        doctor.setDepartment(department);
        Doctor savedDoctor = doctorRepository.save(doctor);

        UserAccount doctorAccount = new UserAccount();
        doctorAccount.setUsername(request.username().trim());
        doctorAccount.setPassword(request.password().trim());
        doctorAccount.setRole(Role.DOCTOR);
        doctorAccount.setDisplayName(savedDoctor.getName());
        doctorAccount.setDoctorId(savedDoctor.getId());
        userAccountRepository.save(doctorAccount);

        return new DoctorDto(
                savedDoctor.getId(),
                savedDoctor.getName(),
                savedDoctor.getDepartment().getId(),
                savedDoctor.getDepartment().getName()
        );
    }

    @Transactional(readOnly = true)
    public List<DoctorDto> listDoctors() {
        return doctorRepository.findAll().stream()
                .map(d -> new DoctorDto(d.getId(), d.getName(), d.getDepartment().getId(), d.getDepartment().getName()))
                .toList();
    }

    @Transactional
    public void deleteDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "医生不存在"));
        if (appointmentRepository.existsByDoctorId(doctorId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "该医生已有挂号或就诊记录，无法删除");
        }
        if (returnVisitRequestRepository.existsByDoctorId(doctorId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "该医生已有回诊申请记录，无法删除");
        }
        userAccountRepository.findByDoctorId(doctorId).ifPresent(userAccountRepository::delete);
        doctorRepository.delete(doctor);
    }

    @Transactional
    public PatientAccountDto createPatientAccount(PatientAccountCreateRequest request) {
        String name = request.name().trim();
        String phone = request.phone().trim();
        String username = request.username().trim();
        String password = request.password().trim();

        if (userAccountRepository.findByUsername(username).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "登录用户名已存在");
        }
        if (patientRepository.findByPhone(phone).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "手机号已注册");
        }

        Patient patient = new Patient();
        patient.setName(name);
        patient.setPhone(phone);
        patient = patientRepository.save(patient);

        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setPassword(password);
        account.setRole(Role.PATIENT);
        account.setDisplayName(name);
        account.setPatientId(patient.getId());
        account = userAccountRepository.save(account);

        return toPatientAccountDto(patient, account);
    }

    @Transactional(readOnly = true)
    public List<PatientAccountDto> listPatientAccounts() {
        Map<Long, UserAccount> accountByPatientId = userAccountRepository.findAllByRoleOrderByIdAsc(Role.PATIENT).stream()
                .filter(account -> account.getPatientId() != null)
                .collect(Collectors.toMap(UserAccount::getPatientId, Function.identity(), (left, right) -> left));

        return patientRepository.findAllByOrderByIdAsc().stream()
                .filter(patient -> accountByPatientId.containsKey(patient.getId()))
                .sorted(Comparator.comparing(Patient::getId))
                .map(patient -> toPatientAccountDto(patient, accountByPatientId.get(patient.getId())))
                .toList();
    }

    @Transactional
    public PatientAccountDto updatePatientAccount(Long patientId, PatientAccountUpdateRequest request) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "病患不存在"));
        UserAccount account = userAccountRepository.findByPatientId(patientId)
                .filter(existing -> existing.getRole() == Role.PATIENT)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "病患账号不存在"));

        String name = request.name().trim();
        String phone = request.phone().trim();
        String username = request.username().trim();

        patientRepository.findByPhone(phone)
                .filter(existing -> !existing.getId().equals(patientId))
                .ifPresent(existing -> {
                    throw new BusinessException(HttpStatus.CONFLICT, "手机号已注册");
                });

        userAccountRepository.findByUsername(username)
                .filter(existing -> !existing.getId().equals(account.getId()))
                .ifPresent(existing -> {
                    throw new BusinessException(HttpStatus.CONFLICT, "登录用户名已存在");
                });

        patient.setName(name);
        patient.setPhone(phone);
        patientRepository.save(patient);

        account.setUsername(username);
        account.setDisplayName(name);
        if (request.password() != null && !request.password().trim().isEmpty()) {
            account.setPassword(request.password().trim());
        }
        userAccountRepository.save(account);

        return toPatientAccountDto(patient, account);
    }

    @Transactional(readOnly = true)
    public QueueStatsDto getQueueStats(LocalDate date) {
        LocalDate target = date == null ? LocalDate.now() : date;
        long waiting = appointmentRepository.countByVisitDateAndStatus(target, QueueStatus.WAITING);
        long called = appointmentRepository.countByVisitDateAndStatus(target, QueueStatus.CALLED);
        long completed = appointmentRepository.countByVisitDateAndStatus(target, QueueStatus.COMPLETED);
        long initial = appointmentRepository.countInitialByDate(target);
        long recheck = appointmentRepository.countReturnByDate(target);
        return new QueueStatsDto(target, waiting, called, completed, initial, recheck);
    }

    @Transactional(readOnly = true)
    public List<QueueStatsDto> getQueueStatsRange(LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.now().minusDays(6) : from;
        LocalDate end = to == null ? LocalDate.now() : to;
        if (start.isAfter(end)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "开始日期不能晚于结束日期");
        }
        if (start.plusDays(31).isBefore(end)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "区间最多支持31天");
        }

        List<QueueStatsDto> result = new ArrayList<>();
        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            result.add(getQueueStats(cursor));
            cursor = cursor.plusDays(1);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public SchedulingPolicyDto getSchedulingPolicy() {
        return schedulingPolicyService.getPolicy();
    }

    @Transactional
    public SchedulingPolicyDto updateSchedulingPolicy(SchedulingPolicyUpdateRequest request) {
        return schedulingPolicyService.updatePolicy(request.initialWeight(), request.returnWeight());
    }

    @Transactional(readOnly = true)
    public SchedulingPolicyCompareDto compareSchedulingPolicy(Integer initialCount, Integer returnCount, Integer steps) {
        int safeInitialCount = initialCount == null ? 12 : initialCount;
        int safeReturnCount = returnCount == null ? 6 : returnCount;
        int safeSteps = steps == null ? 12 : steps;
        if (safeInitialCount < 0 || safeReturnCount < 0 || safeSteps <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "参数必须为非负整数，steps 需大于0");
        }
        if (safeInitialCount > 500 || safeReturnCount > 500 || safeSteps > 1000) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "参数过大，请缩小模拟范围");
        }
        return schedulingPolicyService.compareWithFixedPolicy(safeInitialCount, safeReturnCount, safeSteps);
    }

    private PatientAccountDto toPatientAccountDto(Patient patient, UserAccount account) {
        return new PatientAccountDto(
                patient.getId(),
                patient.getName(),
                patient.getPhone(),
                account.getId(),
                account.getUsername(),
                account.getDisplayName()
        );
    }
}
