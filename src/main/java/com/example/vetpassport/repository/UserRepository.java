package com.example.vetpassport.repository;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.Clinic;
import com.example.vetpassport.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    Optional<AppUser> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<AppUser> findByRoleOrderByFullNameAsc(Role role);

    List<AppUser> findByRoleAndClinicOrderByFullNameAsc(Role role, Clinic clinic);

    /** Randevu verilebilecek hekimler: kilitli hesaplar hariç. */
    List<AppUser> findByRoleAndClinicAndLockedFalseAndPendingApprovalFalseOrderByFullNameAsc(Role role, Clinic clinic);

    long countByPendingApprovalTrue();

    List<AppUser> findByClinic(Clinic clinic);

    long countByRole(Role role);

    long countByLockedTrue();

    /** Kullanıcı listesi filtresi: ad / kullanıcı adı / e-posta, rol ve aktif / kilitli / onay bekleyen durumu. */
    @Query("""
            SELECT u FROM AppUser u
            WHERE (:q IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
                              OR LOWER(u.username) LIKE LOWER(CONCAT('%', :q, '%'))
                              OR LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:role IS NULL OR u.role = :role)
              AND (:locked IS NULL OR u.locked = :locked)
              AND (:pending IS NULL OR u.pendingApproval = :pending)
            ORDER BY u.pendingApproval DESC, u.role ASC, u.fullName ASC
            """)
    List<AppUser> search(@Param("q") String q, @Param("role") Role role, @Param("locked") Boolean locked,
                         @Param("pending") Boolean pending);
}
