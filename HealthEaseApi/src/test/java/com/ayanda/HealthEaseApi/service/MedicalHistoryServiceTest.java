package com.ayanda.HealthEaseApi.service;
import com.ayanda.HealthEaseApi.additional.UserPrincipal;
import com.ayanda.HealthEaseApi.dto.dtoObjects.*;
import com.ayanda.HealthEaseApi.entities.*;
import com.ayanda.HealthEaseApi.repos.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MedicalHistoryServiceTest {
    private final MedicalHistoryRepository records = mock(MedicalHistoryRepository.class);
    private final PatientRepository patients = mock(PatientRepository.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final MedicalHistoryService service = new MedicalHistoryService(records, patients, doctors, mock(UserRepository.class));
    private final MedicalHistoryDto dto = mock(MedicalHistoryDto.class);
    @BeforeEach void setup() {
        var patientDto = mock(PatientSummaryDto.class);
        var doctorDto = mock(DoctorSummaryDto.class);
        when(patientDto.getId()).thenReturn(20L);
        when(doctorDto.getId()).thenReturn(10L);
        when(dto.getPatient()).thenReturn(patientDto);
        when(dto.getDoctor()).thenReturn(doctorDto);
        Patient patient = mock(Patient.class);
        Doctor doctor = mock(Doctor.class);
        User user = mock(User.class);
        when(user.getId()).thenReturn(10L);
        when(doctor.getUser()).thenReturn(user);
        when(patients.findByPatientId(20L)).thenReturn(Optional.of(patient));
        when(doctors.findByDoctorId(10L)).thenReturn(Optional.of(doctor));
    }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private void login(long id, String role) {
        UserPrincipal principal = mock(UserPrincipal.class);
        when(principal.getId()).thenReturn(id);
        var authorities = List.of(new SimpleGrantedAuthority(role));
        doReturn(authorities).when(principal).getAuthorities();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, authorities));
    }
    @Test void patientCannotCreateDoctorRecord() {
        login(20L, "PATIENT");
        assertThrows(AccessDeniedException.class, () -> service.createMedicalHistory(dto));
        verify(records, never()).save(any());
    }
    @Test void doctorCannotImpersonateAnotherDoctor() {
        login(99L, "DOCTOR");
        assertThrows(AccessDeniedException.class, () -> service.createMedicalHistory(dto));
        verify(records, never()).save(any());
    }
    @Test void unlinkedDoctorCannotCreateRecord() {
        login(10L, "DOCTOR");
        assertThrows(AccessDeniedException.class, () -> service.createMedicalHistory(dto));
        verify(records, never()).save(any());
    }
}
