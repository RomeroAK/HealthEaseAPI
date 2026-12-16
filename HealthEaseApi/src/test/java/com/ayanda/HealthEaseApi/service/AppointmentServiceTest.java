package com.ayanda.HealthEaseApi.service;
import com.ayanda.HealthEaseApi.additional.UserPrincipal;
import com.ayanda.HealthEaseApi.entities.*;
import com.ayanda.HealthEaseApi.repos.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AppointmentServiceTest {
    private final AppointmentRepository repo = mock(AppointmentRepository.class);
    private final AppointmentService service = new AppointmentService(repo, mock(UserRepository.class),
        mock(DoctorRepository.class), mock(PatientRepository.class), mock(MedicalHistoryRepository.class));
    private final Appointment appointment = mock(Appointment.class);
    @BeforeEach void setup() {
        Doctor doctor = mock(Doctor.class);
        Patient patient = mock(Patient.class);
        User doctorUser = mock(User.class);
        User patientUser = mock(User.class);
        when(doctorUser.getId()).thenReturn(10L);
        when(patientUser.getId()).thenReturn(20L);
        when(doctor.getUser()).thenReturn(doctorUser);
        when(patient.getUser()).thenReturn(patientUser);
        when(appointment.getDoctor()).thenReturn(doctor);
        when(appointment.getPatient()).thenReturn(patient);
        when(repo.findById(1L)).thenReturn(Optional.of(appointment));
    }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private void login(long id, String role) {
        UserPrincipal principal = mock(UserPrincipal.class);
        when(principal.getId()).thenReturn(id);
        var authorities = List.of(new SimpleGrantedAuthority(role));
        doReturn(authorities).when(principal).getAuthorities();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, authorities));
    }
    @Test void unrelatedDoctorCannotAccept() {
        login(99L, "DOCTOR");
        assertThrows(AccessDeniedException.class, () -> service.markAppointmentAsAccepted(1L, 99L));
        verify(repo, never()).save(any());
    }
    @Test void patientCannotComplete() {
        login(20L, "PATIENT");
        assertThrows(AccessDeniedException.class, () -> service.markAppointmentAsCompleted(1L, 20L));
        verify(repo, never()).save(any());
    }
    @Test void anonymousCannotCancel() {
        assertThrows(AccessDeniedException.class, () -> service.markAppointmentAsCancelled(1L, 20L));
        verify(repo, never()).save(any());
    }
    @Test void pendingAppointmentCannotBeCompleted() {
        login(10L, "DOCTOR");
        when(appointment.getStatus()).thenReturn("pending");
        var error = assertThrows(ResponseStatusException.class, () -> service.markAppointmentAsCompleted(1L, 10L));
        assertEquals(409, error.getStatusCode().value());
        verify(repo, never()).save(any());
    }
    @Test void mismatchedCallerIdRejected() {
        login(99L, "DOCTOR");
        assertThrows(AccessDeniedException.class, () -> service.markAppointmentAsAccepted(1L, 10L));
        verify(repo, never()).save(any());
    }
}
