package pl.inero.seatech.auth.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.company.entity.Company;

@Repository
public interface UserDataRepository extends JpaRepository<UserData, Integer> {
    Optional<UserData> findByUserId(UUID userId);
    UserData findFirstBy();
    void deleteByUserId(UUID userUUID);
    int countUserDataByCompany(Company company);
}
