package com.example.vetpassport.repository;

import com.example.vetpassport.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Çakışma kontrolü: aynı hekim, aynı gün ve saatte iptal edilmemiş randevu var mı? */
    boolean existsByVetAndDateAndTimeAndStatusNot(AppUser vet, LocalDate date, LocalTime time,
                                                  AppointmentStatus status);

    /** Hekimin o günkü dolu saatleri. */
    List<Appointment> findByVetAndDateAndStatusNot(AppUser vet, LocalDate date, AppointmentStatus status);

    List<Appointment> findByVet(AppUser vet);

    List<Appointment> findByVetAndStatus(AppUser vet, AppointmentStatus status);

    long countByVetAndStatus(AppUser vet, AppointmentStatus status);

    List<Appointment> findByVetAndStatusAndDateGreaterThanEqualOrderByDateAscTimeAsc(
            AppUser vet, AppointmentStatus status, LocalDate date);

    List<Appointment> findByPetOwnerAndStatusAndDateGreaterThanEqualOrderByDateAscTimeAsc(
            AppUser owner, AppointmentStatus status, LocalDate date);

    Optional<Appointment> findFirstByPetAndStatusAndDate(Pet pet, AppointmentStatus status, LocalDate date);

    List<Appointment> findByPetAndStatusOrderByDateAscTimeAsc(Pet pet, AppointmentStatus status);

    List<Appointment> findByStatusOrderByDateAscTimeAsc(AppointmentStatus status);

    boolean existsByClinic(Clinic clinic);

    long countByStatus(AppointmentStatus status);

    /**
     * Randevu listesi filtresi: tarih, durum ve hekim.
     * ownerId doluysa yalnızca o sahibin hayvanlarının randevuları, clinicId doluysa yalnızca o kliniğin randevuları döner.
     */
    @Query("""
            SELECT a FROM Appointment a LEFT JOIN a.vet v
            WHERE (:ownerId IS NULL OR a.pet.owner.id = :ownerId)
              AND (CAST(:date AS LocalDate) IS NULL OR a.date = :date)
              AND (:status IS NULL OR a.status = :status)
              AND (:vetId IS NULL OR v.id = :vetId)
              AND (:clinicId IS NULL OR a.clinic.id = :clinicId)
            ORDER BY a.date ASC, a.time ASC
            """)
    List<Appointment> search(@Param("ownerId") Long ownerId, @Param("date") LocalDate date,
                             @Param("status") AppointmentStatus status, @Param("vetId") Long vetId,
                             @Param("clinicId") Long clinicId);
}
