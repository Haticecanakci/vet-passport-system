package com.example.vetpassport.repository;

import com.example.vetpassport.entity.Vaccine;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VaccineRepository extends JpaRepository<Vaccine, Long> {

    long countByAdministeredDateIsNull();
}
