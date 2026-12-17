package com.ayanda.HealthEaseApi.controller;

import com.ayanda.HealthEaseApi.dto.dtoObjects.*;
import com.ayanda.HealthEaseApi.dto.dtoObjects.doctorDtos.helper.exceptions.ResourceNotFoundException;
import com.ayanda.HealthEaseApi.dto.dtoObjects.doctorDtos.helper.exceptions.UnauthorizedException;
import com.ayanda.HealthEaseApi.service.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/doctors/service")
@RequiredArgsConstructor
public class DoctorServiceController {

    private final DoctorService doctorService;
    private final com.ayanda.HealthEaseApi.service.AppointmentService appointmentService;

    @PostMapping("{userId}/doctor/medical-history/create")
    public ResponseEntity<ApiResponseDto> createPatientMedical(@PathVariable Long userId, @RequestBody MedicalRecordInfo recordData){
        try {
            MedicalHistoryDto savedMH = doctorService.createMedicalHistory(recordData.getMedicalHistoryInfo());
            return ResponseEntity.ok(new ApiResponseDto(true, "Medical history saved successfully", savedMH));
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(404).body(new ApiResponseDto(false, e.getMessage()));
        } catch (UnauthorizedException e) {
            return ResponseEntity.status(403).body(new ApiResponseDto(false, "Access denied"));
        }

    }

    @GetMapping("{userId}/doctor/medical-history/get")
    public ResponseEntity<ApiResponseDto> getPatientMedicalHistory(@PathVariable Long userId){
        try {
            List<MedicalHistoryDto> medicalHistoryDtoList = doctorService.getPatientMedicalHistoriesByDoctorId(userId);
            return ResponseEntity.ok(new ApiResponseDto(true, "Medical history saved successfully", medicalHistoryDtoList));
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(404).body(new ApiResponseDto(false, e.getMessage()));
        } catch (UnauthorizedException e) {
            return ResponseEntity.status(403).body(new ApiResponseDto(false, "Access denied"));
        }
    }

    @GetMapping("{userId}/doctor/appointments/get-all")
    public ResponseEntity<ApiResponseDto> getAppointmentsByIdOrderByDate(@PathVariable Long userId){
        try{
            List<AppointmentDto> appointmentDtoList = doctorService.getAppointmentsByDoctorID(userId);
            return ResponseEntity.status(200).body(new ApiResponseDto(true,"Success got appointments",appointmentDtoList));
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(404).body(new ApiResponseDto(false, e.getMessage()));
        } catch (UnauthorizedException e) {
            return ResponseEntity.status(403).body(new ApiResponseDto(false, "Access denied"));
        }
    }

    @GetMapping("{userId}/doctor/patients/get-all")
    public ResponseEntity<ApiResponseDto> getAllPatientsLinkedToDoctor(@PathVariable Long userId){
        try{
            List<PatientProfileResponseDto> patientsLinkedTpDoctor = doctorService.getAllPatientsLinkedTpDoctor(userId);
            return ResponseEntity.status(200).body(new ApiResponseDto(true,"Success got all patients",patientsLinkedTpDoctor));
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(404).body(new ApiResponseDto(false, e.getMessage()));
        } catch (UnauthorizedException e) {
            return ResponseEntity.status(403).body(new ApiResponseDto(false, "Access denied"));
        }
    }

    @PutMapping("{userId}/doctor/appointments/{appointmentId}/accept")
    public ResponseEntity<ApiResponseDto> acceptAppointment(@PathVariable Long userId, @PathVariable Long appointmentId) {
        return ResponseEntity.ok(new ApiResponseDto(true, "Appointment updated", appointmentService.markAppointmentAsAccepted(appointmentId, userId)));
    }

    @PutMapping("{userId}/doctor/appointments/{appointmentId}/complete")
    public ResponseEntity<ApiResponseDto> completeAppointment(@PathVariable Long userId, @PathVariable Long appointmentId) {
        return ResponseEntity.ok(new ApiResponseDto(true, "Appointment updated", appointmentService.markAppointmentAsCompleted(appointmentId, userId)));
    }

    @PutMapping("{userId}/doctor/appointments/{appointmentId}/cancel")
    public ResponseEntity<ApiResponseDto> cancelAppointment(@PathVariable Long userId, @PathVariable Long appointmentId) {
        return ResponseEntity.ok(new ApiResponseDto(true, "Appointment updated", appointmentService.markAppointmentAsCancelled(appointmentId, userId)));
    }
}
