package com.harmony.medsched.repository;

import com.harmony.medsched.entity.Role;
import com.harmony.medsched.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByUsername(String username);

    Optional<UserAccount> findByPatientId(Long patientId);

    Optional<UserAccount> findByDoctorId(Long doctorId);

    List<UserAccount> findAllByRoleOrderByIdAsc(Role role);
}
