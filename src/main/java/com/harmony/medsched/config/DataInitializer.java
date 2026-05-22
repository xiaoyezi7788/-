package com.harmony.medsched.config;

import com.harmony.medsched.entity.Appointment;
import com.harmony.medsched.entity.AppointmentType;
import com.harmony.medsched.entity.Department;
import com.harmony.medsched.entity.Doctor;
import com.harmony.medsched.entity.Patient;
import com.harmony.medsched.entity.QueueStatus;
import com.harmony.medsched.entity.Role;
import com.harmony.medsched.entity.UserAccount;
import com.harmony.medsched.repository.AppointmentRepository;
import com.harmony.medsched.repository.DepartmentRepository;
import com.harmony.medsched.repository.DoctorRepository;
import com.harmony.medsched.repository.PatientRepository;
import com.harmony.medsched.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDemoData(
            AppointmentRepository appointmentRepository,
            DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            UserAccountRepository userAccountRepository
    ) {
        return args -> {
            if (userAccountRepository.count() > 0) {
                return;
            }

            Department internal = new Department();
            internal.setName("内科");
            internal = departmentRepository.save(internal);

            Department surgery = new Department();
            surgery.setName("外科");
            surgery = departmentRepository.save(surgery);

            Doctor doctor1 = new Doctor();
            doctor1.setName("张医生");
            doctor1.setDepartment(internal);
            doctor1 = doctorRepository.save(doctor1);

            Doctor doctor2 = new Doctor();
            doctor2.setName("王医生");
            doctor2.setDepartment(surgery);
            doctor2 = doctorRepository.save(doctor2);

            Patient patient1 = new Patient();
            patient1.setName("李明");
            patient1.setPhone("13800000000");
            patient1 = patientRepository.save(patient1);

            Patient patient2 = new Patient();
            patient2.setName("王芳");
            patient2.setPhone("13900000000");
            patient2 = patientRepository.save(patient2);

            UserAccount admin = new UserAccount();
            admin.setUsername("admin");
            admin.setPassword("123");
            admin.setRole(Role.ADMIN);
            admin.setDisplayName("系统管理员");
            userAccountRepository.save(admin);

            UserAccount doctorUser1 = new UserAccount();
            doctorUser1.setUsername("doctor1");
            doctorUser1.setPassword("123");
            doctorUser1.setRole(Role.DOCTOR);
            doctorUser1.setDisplayName(doctor1.getName());
            doctorUser1.setDoctorId(doctor1.getId());
            userAccountRepository.save(doctorUser1);

            UserAccount doctorUser2 = new UserAccount();
            doctorUser2.setUsername("doctor2");
            doctorUser2.setPassword("123");
            doctorUser2.setRole(Role.DOCTOR);
            doctorUser2.setDisplayName(doctor2.getName());
            doctorUser2.setDoctorId(doctor2.getId());
            userAccountRepository.save(doctorUser2);

            UserAccount patientUser1 = new UserAccount();
            patientUser1.setUsername("patient1");
            patientUser1.setPassword("123");
            patientUser1.setRole(Role.PATIENT);
            patientUser1.setDisplayName(patient1.getName());
            patientUser1.setPatientId(patient1.getId());
            userAccountRepository.save(patientUser1);

            UserAccount patientUser2 = new UserAccount();
            patientUser2.setUsername("patient2");
            patientUser2.setPassword("123");
            patientUser2.setRole(Role.PATIENT);
            patientUser2.setDisplayName(patient2.getName());
            patientUser2.setPatientId(patient2.getId());
            userAccountRepository.save(patientUser2);

            LocalDate today = LocalDate.now();
            LocalDate yesterday = today.minusDays(1);

            Appointment waitingInitial1 = new Appointment();
            waitingInitial1.setPatient(patient1);
            waitingInitial1.setDoctor(doctor1);
            waitingInitial1.setType(AppointmentType.INITIAL);
            waitingInitial1.setStatus(QueueStatus.WAITING);
            waitingInitial1.setVisitDate(today);
            waitingInitial1.setQueueNumber(1);
            waitingInitial1.setCreatedAt(LocalDateTime.now().minusHours(2));
            appointmentRepository.save(waitingInitial1);

            Appointment calledReturn1 = new Appointment();
            calledReturn1.setPatient(patient1);
            calledReturn1.setDoctor(doctor1);
            calledReturn1.setType(AppointmentType.RETURN);
            calledReturn1.setStatus(QueueStatus.CALLED);
            calledReturn1.setVisitDate(today);
            calledReturn1.setQueueNumber(2);
            calledReturn1.setCreatedAt(LocalDateTime.now().minusHours(1).minusMinutes(20));
            calledReturn1.setCalledAt(LocalDateTime.now().minusMinutes(40));
            appointmentRepository.save(calledReturn1);

            Appointment waitingInitial2 = new Appointment();
            waitingInitial2.setPatient(patient2);
            waitingInitial2.setDoctor(doctor2);
            waitingInitial2.setType(AppointmentType.INITIAL);
            waitingInitial2.setStatus(QueueStatus.WAITING);
            waitingInitial2.setVisitDate(today);
            waitingInitial2.setQueueNumber(1);
            waitingInitial2.setCreatedAt(LocalDateTime.now().minusMinutes(55));
            appointmentRepository.save(waitingInitial2);

            Appointment completedInitial1 = new Appointment();
            completedInitial1.setPatient(patient1);
            completedInitial1.setDoctor(doctor1);
            completedInitial1.setType(AppointmentType.INITIAL);
            completedInitial1.setStatus(QueueStatus.COMPLETED);
            completedInitial1.setVisitDate(yesterday);
            completedInitial1.setQueueNumber(1);
            completedInitial1.setCreatedAt(LocalDateTime.now().minusDays(1).minusHours(2));
            completedInitial1.setCalledAt(LocalDateTime.now().minusDays(1).minusHours(1).minusMinutes(30));
            completedInitial1.setCompletedAt(LocalDateTime.now().minusDays(1).minusHours(1));
            appointmentRepository.save(completedInitial1);

            Appointment completedReturn1 = new Appointment();
            completedReturn1.setPatient(patient1);
            completedReturn1.setDoctor(doctor1);
            completedReturn1.setType(AppointmentType.RETURN);
            completedReturn1.setStatus(QueueStatus.COMPLETED);
            completedReturn1.setVisitDate(yesterday);
            completedReturn1.setQueueNumber(2);
            completedReturn1.setCreatedAt(LocalDateTime.now().minusDays(1).minusHours(1).minusMinutes(50));
            completedReturn1.setCalledAt(LocalDateTime.now().minusDays(1).minusHours(1).minusMinutes(10));
            completedReturn1.setCompletedAt(LocalDateTime.now().minusDays(1).minusMinutes(45));
            appointmentRepository.save(completedReturn1);
        };
    }
}
