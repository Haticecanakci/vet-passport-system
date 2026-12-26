package com.example.vetpassport.repository;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.Pet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PetRepository extends JpaRepository<Pet, Long> {

    List<Pet> findAllByOrderByNameAsc();

    List<Pet> findByOwnerOrderByNameAsc(AppUser owner);

    long countByOwner(AppUser owner);

    boolean existsByPassportNo(String passportNo);

    boolean existsByMicrochipNoIgnoreCase(String microchipNo);

    boolean existsByMicrochipNoIgnoreCaseAndIdNot(String microchipNo, Long id);

    Optional<Pet> findFirstByMicrochipNoIgnoreCaseOrPassportNoIgnoreCase(String microchipNo, String passportNo);

    /**
     * Hayvan listesi filtresi: ad, çip no ve tür.
     * ownerId doluysa yalnızca o sahibin hayvanları döner (hayvan sahibi yalnızca kendi hayvanlarını görür).
     */
    @Query("""
            SELECT p FROM Pet p
            WHERE (:ownerId IS NULL OR p.owner.id = :ownerId)
              AND (:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:chip IS NULL OR LOWER(p.microchipNo) LIKE LOWER(CONCAT('%', :chip, '%'))
                                 OR LOWER(p.passportNo) LIKE LOWER(CONCAT('%', :chip, '%')))
              AND (:species IS NULL OR p.species = :species)
            ORDER BY p.name ASC
            """)
    List<Pet> search(@Param("ownerId") Long ownerId, @Param("name") String name,
                     @Param("chip") String chip, @Param("species") String species);

    /** Veteriner hızlı hasta arama: çip, pasaport no veya ad içinde geçen. */
    @Query("""
            SELECT p FROM Pet p
            WHERE LOWER(p.microchipNo) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(p.passportNo) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
            ORDER BY p.name ASC
            """)
    List<Pet> quickSearch(@Param("q") String q);
}
