package pk.ni.pasir_kacprzak_krzysztof.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import pk.ni.pasir_kacprzak_krzysztof.config.GroupNotificationHandler;
import pk.ni.pasir_kacprzak_krzysztof.dto.GroupTransactionDTO;
import pk.ni.pasir_kacprzak_krzysztof.model.Debt;
import pk.ni.pasir_kacprzak_krzysztof.model.Group;
import pk.ni.pasir_kacprzak_krzysztof.model.Membership;
import pk.ni.pasir_kacprzak_krzysztof.model.Transaction;
import pk.ni.pasir_kacprzak_krzysztof.model.TransactionType;
import pk.ni.pasir_kacprzak_krzysztof.model.User;
import pk.ni.pasir_kacprzak_krzysztof.repository.DebtRepository;
import pk.ni.pasir_kacprzak_krzysztof.repository.GroupRepository;
import pk.ni.pasir_kacprzak_krzysztof.repository.MembershipRepository;
import pk.ni.pasir_kacprzak_krzysztof.repository.TransactionRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class GroupTransactionService {
    private final GroupRepository groupRepository;
    private final MembershipRepository membershipRepository;
    private final DebtRepository debtRepository;
    private final MembershipService membershipService;
    private final TransactionRepository transactionRepository;
    private final GroupNotificationHandler groupNotificationHandler;
    private final ObjectMapper objectMapper;

    public GroupTransactionService(
            GroupRepository groupRepository,
            MembershipRepository membershipRepository,
            DebtRepository debtRepository,
            MembershipService membershipService,
            TransactionRepository transactionRepository,
            GroupNotificationHandler groupNotificationHandler,
            ObjectMapper objectMapper) {
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
        this.debtRepository = debtRepository;
        this.membershipService = membershipService;
        this.transactionRepository = transactionRepository;
        this.groupNotificationHandler = groupNotificationHandler;
        this.objectMapper = objectMapper;
    }

    public void addGroupTransaction(GroupTransactionDTO transactionDTO, User currentUser) {
        Group group = groupRepository.findById(transactionDTO.getGroupId())
                .orElseThrow(() -> new EntityNotFoundException("Nie znaleziono Grupy"));

        membershipService.assertCurrentUserIsGroupMember(group.getId());

        List<Membership> members = membershipRepository.findByGroupId(group.getId());
        List<Membership> selectedMembers = selectParticipants(transactionDTO, members, currentUser);

        if (selectedMembers.isEmpty()) {
            throw new IllegalStateException("Grupa nie ma członków, nie można dodać transakcji.");
        }

        // Zapisujemy całą transakcję dla currentUser (dzięki temu odlicza/dodaje się cała kwota)
        Transaction userTx = new Transaction();
        userTx.setAmount(transactionDTO.getAmount());
        userTx.setType(TransactionType.valueOf(transactionDTO.getType()));
        userTx.setUser(currentUser);
        userTx.setNotes("Transakcja grupowa: " + transactionDTO.getTitle() + " (Grupa: " + group.getName() + ")");
        userTx.setTimestamp(LocalDateTime.now());
        transactionRepository.save(userTx);

        double amountPerUser = transactionDTO.getAmount() / selectedMembers.size();
        boolean expense = "EXPENSE".equals(transactionDTO.getType());

        for (Membership member : selectedMembers) {
            User otherUser = member.getUser();

            // Tworzymy dług tylko dla innych członków grupy
            if (!otherUser.getId().equals(currentUser.getId())) {
                Debt debt = new Debt();
                debt.setDebtor(expense ? otherUser : currentUser);
                debt.setCreditor(expense ? currentUser : otherUser);
                debt.setGroup(group);
                debt.setAmount(amountPerUser);
                debt.setTitle(transactionDTO.getTitle());
                debtRepository.save(debt);

                // Wysyłamy powiadomienie do dłużnika (lub drugiego uczestnika)
                sendExpenseNotification(otherUser.getEmail(), group, transactionDTO, amountPerUser, currentUser.getEmail());
            }
        }
    }

    private void sendExpenseNotification(String targetEmail, Group group, GroupTransactionDTO transactionDTO, double userShare, String creatorEmail) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "GROUP_EXPENSE_ADDED");
            payload.put("groupId", group.getId());
            payload.put("groupName", group.getName());
            payload.put("title", transactionDTO.getTitle());
            payload.put("amount", transactionDTO.getAmount());
            payload.put("userShare", userShare);
            payload.put("createdByEmail", creatorEmail);
            
            String formattedShare = String.format(Locale.US, "%.2f", userShare);
            String message = String.format("%s dodał wydatek \"%s\" w grupie %s. Twoja część: %s zł.",
                    creatorEmail, transactionDTO.getTitle(), group.getName(), formattedShare);
            payload.put("message", message);

            String json = objectMapper.writeValueAsString(payload);
            groupNotificationHandler.sendNotification(targetEmail, json);
        } catch (Exception e) {
            System.err.println("Błąd podczas wysyłania powiadomienia: " + e.getMessage());
        }
    }

    private List<Membership> selectParticipants(
            GroupTransactionDTO transactionDTO,
            List<Membership> members,
            User currentUser) {
        List<Long> selectedUserIds = transactionDTO.getSelectedUserIds();
        if (selectedUserIds == null || selectedUserIds.isEmpty()) {
            return members;
        }
        Set<Long> uniqueSelectedUserIds = new HashSet<>(selectedUserIds);
        List<Membership> selectedMembers = members.stream()
                .filter(membership -> uniqueSelectedUserIds.contains(membership.getUser().getId()))
                .toList();

        if (selectedMembers.size() != uniqueSelectedUserIds.size()) {
            throw new IllegalStateException(
                    "Wszyscy wybrani uzytkownicy musza byc czlonkami grupy.");
        }

        boolean currentUserSelected = selectedMembers.stream()
                .anyMatch(membership -> membership.getUser().getId().equals(currentUser.getId()));
        if (!currentUserSelected) {
            throw new IllegalStateException(
                    "Aktualny uzytkownik musi byc uczestnikiem transakcji grupowej.");
        }

        if (selectedMembers.size() < 2) {
            throw new IllegalStateException("Transakcja grupowa wymaga co najmniej dwoch uczestnikow.");
        }

        return selectedMembers;
    }
}