package com.harmony.medsched.service;

import com.harmony.medsched.dto.LoginResponse;
import com.harmony.medsched.dto.PatientRegisterRequest;
import com.harmony.medsched.entity.Patient;
import com.harmony.medsched.entity.Role;
import com.harmony.medsched.entity.UserAccount;
import com.harmony.medsched.exception.BusinessException;
import com.harmony.medsched.repository.PatientRepository;
import com.harmony.medsched.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final long SESSION_HOURS = 8;

    private final UserAccountRepository userAccountRepository;
    private final PatientRepository patientRepository;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthService(UserAccountRepository userAccountRepository, PatientRepository patientRepository) {
        this.userAccountRepository = userAccountRepository;
        this.patientRepository = patientRepository;
    }

    public LoginResponse login(String username, String password) {
        UserAccount account = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误"));
        if (!account.getPassword().equals(password)) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        return createSession(account);
    }

    public LoginResponse registerPatient(PatientRegisterRequest request) {
        String name = request.name().trim();
        String username = request.username().trim();
        String password = request.password().trim();
        String phone = request.phone().trim();

        if (userAccountRepository.findByUsername(username).isPresent()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "用户名已存在");
        }
        if (patientRepository.findByPhone(phone).isPresent()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "手机号已注册");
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

        return createSession(account);
    }

    public AuthPrincipal requireValidToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "缺少或非法 Authorization 头");
        }
        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        Session session = sessions.get(token);
        if (session == null || LocalDateTime.now().isAfter(session.expireAt())) {
            sessions.remove(token);
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
        }
        return session.principal();
    }

    private LoginResponse createSession(UserAccount account) {
        String token = UUID.randomUUID().toString().replace("-", "");
        AuthPrincipal principal = new AuthPrincipal(
                account.getId(),
                account.getRole(),
                account.getDisplayName(),
                account.getPatientId(),
                account.getDoctorId()
        );
        sessions.put(token, new Session(principal, LocalDateTime.now().plusHours(SESSION_HOURS)));
        return new LoginResponse(token, account.getRole(), account.getDisplayName());
    }

    private record Session(AuthPrincipal principal, LocalDateTime expireAt) {
    }
}
