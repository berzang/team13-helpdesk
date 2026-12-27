package edu.team13.helpdesk.user.persistence;

import edu.team13.helpdesk.user.domain.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserAccount> findWithLockById(Long id);

    List<UserAccount> findByRoleOrderByName(Role role);
}
