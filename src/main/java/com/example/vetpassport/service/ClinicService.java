package com.example.vetpassport.service;

import com.example.vetpassport.dto.ClinicForm;
import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.Clinic;
import com.example.vetpassport.repository.AppointmentRepository;
import com.example.vetpassport.repository.ClinicRepository;
import com.example.vetpassport.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ClinicService {

    private final ClinicRepository clinicRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    public ClinicService(ClinicRepository clinicRepository, AppointmentRepository appointmentRepository,
                         UserRepository userRepository) {
        this.clinicRepository = clinicRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
    }

    public List<Clinic> all() {
        return clinicRepository.findAllByOrderByNameAsc();
    }

    public List<Clinic> onDuty() {
        return clinicRepository.findByOnDutyTrueOrderByNameAsc();
    }

    public List<Clinic> search(String city, String district, boolean onlyDuty) {
        return clinicRepository.search(UserService.blankToNull(city), UserService.blankToNull(district), onlyDuty);
    }

    public List<String> cities() { return clinicRepository.findDistinctCities(); }
    public List<String> districts() { return clinicRepository.findDistinctDistricts(); }

    public Clinic get(Long id) {
        return clinicRepository.findById(id).orElseThrow(() -> new NotFoundException("Klinik bulunamadı."));
    }

    public long count() { return clinicRepository.count(); }

    @Transactional
    public Clinic save(ClinicForm form) {
        Clinic c = form.isNew() ? new Clinic() : get(form.getId());
        c.setName(form.getName().trim());
        c.setAddress(form.getAddress().trim());
        c.setCity(form.getCity().trim());
        c.setDistrict(form.getDistrict().trim());
        c.setPhone(form.getPhone().trim());
        c.setWorkingHours(form.getWorkingHours().trim());
        c.setOnDuty(form.isOnDuty());
        return clinicRepository.save(c);
    }

    /** Randevusu olan klinik silinemez; kadrodaki hekimlerin klinik bağlantısı kaldırılır. */
    @Transactional
    public Clinic delete(Long id) {
        Clinic c = get(id);
        if (appointmentRepository.existsByClinic(c)) {
            throw new BusinessException("Bu kliniğe ait randevu kayıtları olduğu için klinik silinemez.");
        }
        userRepository.findByClinic(c).forEach(u -> u.setClinic(null));
        clinicRepository.delete(c);
        return c;
    }

    /** Veterinerin bağlı olduğu kliniğin nöbetçi durumunu tersine çevirir. */
    @Transactional
    public Clinic toggleDuty(AppUser vet) {
        if (vet.getClinic() == null) {
            throw new BusinessException("Bağlı olduğunuz bir klinik bulunmuyor.");
        }
        Clinic c = get(vet.getClinic().getId());
        c.setOnDuty(!c.isOnDuty());
        return c;
    }
}
