package com.example.vetpassport.repository;

import com.example.vetpassport.entity.Clinic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClinicRepository extends JpaRepository<Clinic, Long> {

    List<Clinic> findAllByOrderByNameAsc();

    List<Clinic> findByOnDutyTrueOrderByNameAsc();

    /** Ana sayfa klinik rehberi filtresi: şehir, ilçe ve yalnızca nöbetçiler. */
    @Query("""
            SELECT c FROM Clinic c
            WHERE (:city IS NULL OR c.city = :city)
              AND (:district IS NULL OR c.district = :district)
              AND (:onlyDuty = false OR c.onDuty = true)
            ORDER BY c.onDuty DESC, c.name ASC
            """)
    List<Clinic> search(@Param("city") String city, @Param("district") String district,
                        @Param("onlyDuty") boolean onlyDuty);

    @Query("SELECT DISTINCT c.city FROM Clinic c WHERE c.city IS NOT NULL ORDER BY c.city")
    List<String> findDistinctCities();

    @Query("SELECT DISTINCT c.district FROM Clinic c WHERE c.district IS NOT NULL ORDER BY c.district")
    List<String> findDistinctDistricts();
}
