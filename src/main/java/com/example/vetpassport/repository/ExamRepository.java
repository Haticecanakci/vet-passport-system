package com.example.vetpassport.repository;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findTop3ByOrderByDateDescIdDesc();

    List<Exam> findByVet(AppUser vet);

    long countByVet(AppUser vet);

    @Query("SELECT COUNT(e) FROM Exam e WHERE e.vet = :vet AND SIZE(e.prescriptionItems) > 0")
    long countPrescriptionsByVet(@Param("vet") AppUser vet);
}
