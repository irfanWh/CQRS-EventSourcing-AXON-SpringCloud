package ma.enset.cqrseventsourcingaxonspringcloud.repositories;
import java.util.List;
import ma.enset.cqrseventsourcingaxonspringcloud.entities.AccountOperation;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AccountOperationRepository extends JpaRepository<AccountOperation, String> {
    List<AccountOperation> findByAccountIdOrderByOccurredAtDesc(String accountId);
}
