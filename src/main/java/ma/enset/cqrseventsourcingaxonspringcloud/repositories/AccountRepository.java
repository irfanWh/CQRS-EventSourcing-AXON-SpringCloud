package ma.enset.cqrseventsourcingaxonspringcloud.repositories;
import ma.enset.cqrseventsourcingaxonspringcloud.entities.Account;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AccountRepository extends JpaRepository<Account, String> {}
