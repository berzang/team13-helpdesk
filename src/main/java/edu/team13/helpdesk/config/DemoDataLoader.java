package edu.team13.helpdesk.config;

import edu.team13.helpdesk.user.domain.Role;
import edu.team13.helpdesk.user.persistence.UserAccount;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "helpdesk.demo-data.enabled", havingValue = "true")
public class DemoDataLoader implements ApplicationRunner {

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final String password;

    public DemoDataLoader(UserAccountRepository users, PasswordEncoder encoder,
                          @Value("${helpdesk.demo-data.password}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        String hash = encoder.encode(password);
        users.save(new UserAccount("Sara Student", "student@helpdesk.test", hash, Role.REQUESTER));
        users.save(new UserAccount("Omar Staff", "staff@helpdesk.test", hash, Role.REQUESTER));
        users.save(new UserAccount("Selin Supervisor", "supervisor@helpdesk.test", hash, Role.SUPERVISOR));
        users.save(new UserAccount("Tarik Technician", "tech1@helpdesk.test", hash, Role.TECHNICIAN));
        users.save(new UserAccount("Deniz Technician", "tech2@helpdesk.test", hash, Role.TECHNICIAN));
    }
}
