package com.ayanda.HealthEaseApi.service;

import com.ayanda.HealthEaseApi.dto.dtoObjects.AppointmentDto;
import com.ayanda.HealthEaseApi.dto.dtoObjects.DoctorSummaryDto;
import com.ayanda.HealthEaseApi.dto.dtoObjects.PatientSummaryDto;
import com.ayanda.HealthEaseApi.dto.dtoObjects.doctorDtos.helper.exceptions.ResourceNotFoundException;
import com.ayanda.HealthEaseApi.entities.*;
import com.ayanda.HealthEaseApi.repos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final MedicalHistoryRepository medicalHistoryRepository;

    public List<AppointmentDto> getAllAppointments() {
        return appointmentRepository.findAll().stream()
                .map(this::mapToDto)
                .toList();
    }

    @org.springframework.transaction.annotation.Transactional
    public AppointmentDto bookAppointment(Long patientId, AppointmentDto appointmentDto) {
        if (appointmentDto.getDoctorId() == null || appointmentDto.getAppointmentDateTime() == null
                || !appointmentDto.getAppointmentDateTime().isAfter(java.time.LocalDateTime.now())
                || appointmentDto.getAppointmentType() == null || appointmentDto.getAppointmentType().isBlank()
                || appointmentDto.getReason() == null || appointmentDto.getReason().isBlank()
                || appointmentDto.getReason().length() > 500) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid appointment details");
        }
        User user = userRepository.findById(patientId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + patientId));
        Patient patient = patientRepository.findByUser_id(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "userId", patientId));

        Doctor doctor = doctorRepository.findByUser_Id(appointmentDto.getDoctorId())
                .orElseThrow(() ->new ResourceNotFoundException("Doctor not found", "userId", patientId));
        Appointment appointment = mapToEntity(appointmentDto);
        appointment.setAppointmentId(null);
        appointment.setStatus("pending");
        appointment.setDoctor(doctor);
        appointment.setPatient(patient);
       Appointment savedAppointment = appointmentRepository.save(appointment);
       AppointmentDto savedDto = mapToDto(savedAppointment);
       savedDto.setPatientId(patient.getPatientId());
       savedDto.setDoctorId(doctor.getDoctorId());
       linkPatientToDoctor(patient, doctor);
       return savedDto;
    }

    public List<AppointmentDto> getAppointmentsByUserIdSortByDate(Long patientId) {
        User user = userRepository.findById(patientId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + patientId));
        Patient patient = patientRepository.findByUser_id(user.getId())
                .orElseThrow(() -> new RuntimeException("Patient not found for user id: "+user.getId()));
        return appointmentRepository.findByPatient_PatientIdOrderByAppointmentDateTimeDesc(patient.getPatientId()).stream().map(this::mapToDto).toList();
    }

    public List<AppointmentDto> getUpcomingAppointments(Long doctorId){
        User user = userRepository.findById(doctorId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + doctorId));

        Doctor doctor = doctorRepository.findByUser_id(user.getId())
                .orElseThrow(() -> new RuntimeException("Doctor not found by user_id: "+user.getId()));
        List<Appointment> allAppointments = appointmentRepository.findByDoctor_DoctorId(doctor.getDoctorId());
        List<AppointmentDto> upcomingAppointments = new ArrayList<>();
        for(Appointment ap: allAppointments){
            if("confirmed".equalsIgnoreCase(ap.getStatus()) && ap.getAppointmentDateTime().isAfter(java.time.LocalDateTime.now())){
                upcomingAppointments.add(mapToDto(ap));
            }
        }

        return upcomingAppointments;

    }
    public List<AppointmentDto> getUpcomingPatientAppointments(Long patientId){
        User user = userRepository.findById(patientId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + patientId));

        Patient doctor = patientRepository.findByUser_id(user.getId())
                .orElseThrow(() -> new RuntimeException("Doctor not found by user_id: "+user.getId()));
        List<Appointment> allAppointments = appointmentRepository.findByPatient_PatientIdOrderByAppointmentDateTimeDesc(doctor.getPatientId());
        List<AppointmentDto> upcomingAppointments = new ArrayList<>();
        for(Appointment ap: allAppointments){
            if("confirmed".equalsIgnoreCase(ap.getStatus()) && ap.getAppointmentDateTime().isAfter(java.time.LocalDateTime.now())){
                upcomingAppointments.add(mapToDto(ap));
            }
        }

        return upcomingAppointments;

    }
    public List<AppointmentDto> getAppointmentsByDoctorUserIdSortByDate(Long doctorId){
        User user = userRepository.findById(doctorId).orElseThrow(() -> new RuntimeException("User not found with id: "+doctorId));
        Doctor doctor = doctorRepository.findByUser_id(user.getId())
                .orElseThrow(() -> new RuntimeException("Doctor not found with id: "+doctorId));
        return appointmentRepository.findByDoctor_DoctorIdOrderByAppointmentDateTimeDesc(doctor.getDoctorId()).stream().map(this::mapToDto).toList();
    }

    @org.springframework.transaction.annotation.Transactional
    public AppointmentDto markAppointmentAsCompleted(Long appointmentId, Long userId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", appointmentId));
        requireOwner(appointment, userId, true);
        requireStatus(appointment, "confirmed");
        appointment.setStatus("completed");
        return mapToDto(appointmentRepository.save(appointment));
    }

    @org.springframework.transaction.annotation.Transactional
    public AppointmentDto markAppointmentAsCancelled(Long appointmentId, Long userId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", appointmentId));
        requireOwner(appointment, userId, false);
        requireStatus(appointment, "pending", "confirmed");
        appointment.setStatus(Appointment.AppointmentStatus.CANCELLED.toString().toLowerCase());
        Appointment savedAppointment = appointmentRepository.save(appointment);
        return mapToDto(savedAppointment);
    }

    @org.springframework.transaction.annotation.Transactional
    public AppointmentDto markAppointmentAsAccepted(Long appointmentId, Long userId){
        Appointment appointment = appointmentRepository.findById(appointmentId).orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", appointmentId));
        requireOwner(appointment, userId, true);
        requireStatus(appointment, "pending");
        appointment.setStatus(Appointment.AppointmentStatus.CONFIRMED.toString().toLowerCase());
        Appointment savedAppointment = appointmentRepository.save(appointment);
        return mapToDto(savedAppointment);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public AppointmentDto getOwnedAppointment(Long appointmentId, Long userId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", appointmentId));
        requireOwner(appointment, userId, false);
        return mapToDto(appointment);
    }

    private void requireOwner(Appointment appointment, Long userId, boolean doctorOnly) {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof com.ayanda.HealthEaseApi.additional.UserPrincipal principal)
                || !java.util.Objects.equals(principal.getId(), userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Appointment access denied");
        }
        boolean doctor = principal.getAuthorities().stream().anyMatch(a -> "DOCTOR".equals(a.getAuthority()))
                && java.util.Objects.equals(appointment.getDoctor().getUser().getId(), userId);
        boolean patient = principal.getAuthorities().stream().anyMatch(a -> "PATIENT".equals(a.getAuthority()))
                && java.util.Objects.equals(appointment.getPatient().getUser().getId(), userId);
        if (!doctor && (doctorOnly || !patient)) {
            throw new org.springframework.security.access.AccessDeniedException("Appointment access denied");
        }
    }

    private void requireStatus(Appointment appointment, String... allowed) {
        if (java.util.Arrays.stream(allowed).noneMatch(s -> s.equalsIgnoreCase(appointment.getStatus()))) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Invalid appointment status transition");
        }
    }

    public void linkPatientToDoctor(Patient patient, Doctor doctor) {

        // Update both sides of the relationship
        if (!patient.getDoctors().contains(doctor)) {
            patient.getDoctors().add(doctor);
        }

        if (!doctor.getPatients().contains(patient)) {
            doctor.getPatients().add(patient);
        }
        // Save the updated entities
        patientRepository.save(patient);
        doctorRepository.save(doctor);
    }

// In AppointmentService.java
public AppointmentDto mapToDto(Appointment appointment) {
    return AppointmentDto.builder()
            .id(appointment.getAppointmentId())
            .patientId(appointment.getPatient().getPatientId())
            .doctorId(appointment.getDoctor().getDoctorId())
            .appointmentDateTime(appointment.getAppointmentDateTime())
            .appointmentType(appointment.getAppointmentType())
            .status(appointment.getStatus())
            .reason(appointment.getReason())
            .consultationFee(appointment.getDoctor().getConsultationFee())
            .doctorName(appointment.getDoctor().getFirstName() + " " + appointment.getDoctor().getLastName())
            .build();
}

public Appointment mapToEntity(AppointmentDto dto) {
    return Appointment.builder()
            .appointmentId(dto.getId())
            .appointmentDateTime(dto.getAppointmentDateTime())
            .appointmentType(dto.getAppointmentType())
            .status(dto.getStatus())
            .reason(dto.getReason())
            .build();
}


}
