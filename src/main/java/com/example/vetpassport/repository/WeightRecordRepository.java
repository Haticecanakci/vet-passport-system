package com.example.vetpassport.repository;

import com.example.vetpassport.entity.WeightRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeightRecordRepository extends JpaRepository<WeightRecord, Long> {
}
