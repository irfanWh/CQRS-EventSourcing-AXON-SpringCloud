package ma.enset.cqrseventsourcingaxonspringcloud.dto;
import java.util.List;
public record AccountStatement(AccountView account, List<AccountOperationView> operations) {}
