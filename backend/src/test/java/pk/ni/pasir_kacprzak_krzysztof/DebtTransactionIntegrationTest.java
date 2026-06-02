package pk.ni.pasir_kacprzak_krzysztof;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class DebtTransactionIntegrationTest extends GraphQLTestBase {

    @Test
    @DisplayName("4. groupDebts zwraca długi grupy tylko członkowi tej grupy")
    void groupDebtsReturnedOnlyToMembers() throws Exception {
        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");
        String token2 = registerAndLogin("User2", generateUniqueEmail(), "pwd123");

        Long groupId = executeGraphql("mutation { createGroup(groupDTO: {name: \"Debt Group\"}) { id } }", token1)
                .path("data").path("createGroup").get("id").asLong();

        // User2 nie jest w grupie, groupDebts powinno rzucić AccessDenied
        String debtsQuery = "query($groupId: ID!) { groupDebts(groupId: $groupId) { id } }";
        JsonNode debtsResponseFail = executeGraphqlWithVariables(debtsQuery, Map.of("groupId", groupId), token2);
        
        assertNotNull(debtsResponseFail.get("errors"), "Osoba spoza grupy powinna dostać błąd przy pobieraniu długów");

        // User1 (właściciel) ma dostęp
        JsonNode debtsResponseSuccess = executeGraphqlWithVariables(debtsQuery, Map.of("groupId", groupId), token1);
        assertNull(debtsResponseSuccess.get("errors"));
    }

    @Test
    @DisplayName("5 & 6. Transakcja INCOME, a nowy członek dostaje tylko długi z transakcji dodanych po dołączeniu")
    void incomeTransactionAndNewMemberHistory() throws Exception {
        String user2Email = generateUniqueEmail();
        String user3Email = generateUniqueEmail();

        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");
        String token2 = registerAndLogin("User2", user2Email, "pwd123");
        String token3 = registerAndLogin("User3", user3Email, "pwd123");

        // User1 tworzy grupę i dodaje User2
        Long groupId = executeGraphql("mutation { createGroup(groupDTO: {name: \"Inc Group\"}) { id ownerId } }", token1).path("data").path("createGroup").get("id").asLong();
        Long u1Id = executeGraphql("mutation { createGroup(groupDTO: {name: \"Inc Group 2\"}) { ownerId } }", token1).path("data").path("createGroup").get("ownerId").asLong();

        executeGraphqlWithVariables("mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user2Email + "\"}) { id userId } }", Map.of("groupId", groupId), token1);

        // User1 dodaje transakcję INCOME (np. 100). Długi powinny pójść od User1 do reszty (User2).
        String transactionMutation = "mutation($groupId: ID!) { addGroupTransaction(groupTransactionDTO: {groupId: $groupId, amount: 100.0, type: \"INCOME\", title: \"Wplyw\"}) }";
        executeGraphqlWithVariables(transactionMutation, Map.of("groupId", groupId), token1);

        // Teraz dodajemy User3
        Long user3Id = executeGraphqlWithVariables("mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user3Email + "\"}) { userId } }", Map.of("groupId", groupId), token1)
                .path("data").path("addMember").get("userId").asLong();

        // Pobieramy długi z perspektywy User3
        String debtsQuery = "query($groupId: ID!) { groupDebts(groupId: $groupId) { id debtor { id } creditor { id } amount } }";
        JsonNode debtsNode = executeGraphqlWithVariables(debtsQuery, Map.of("groupId", groupId), token3).path("data").path("groupDebts");

        // Sprawdzamy czy User3 ma jakiś dług z pierwszej transakcji
        boolean user3HasDebt = false;
        for (JsonNode debt : debtsNode) {
            if (debt.path("debtor").get("id").asLong() == user3Id || debt.path("creditor").get("id").asLong() == user3Id) {
                user3HasDebt = true;
            }
        }
        assertFalse(user3HasDebt, "Nowy członek nie powinien dostać długów z transakcji utworzonych przed jego dołączeniem");
    }

    @Test
    @DisplayName("7. Usunięcie członka nie usuwa jego historycznych długów")
    void memberRemovalDoesNotDeleteDebts() throws Exception {
        String user2Email = generateUniqueEmail();
        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");
        String token2 = registerAndLogin("User2", user2Email, "pwd123");

        Long groupId = executeGraphql("mutation { createGroup(groupDTO: {name: \"Hist Group\"}) { id } }", token1).path("data").path("createGroup").get("id").asLong();
        
        Long membership2Id = executeGraphqlWithVariables("mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user2Email + "\"}) { id } }", Map.of("groupId", groupId), token1)
                .path("data").path("addMember").get("id").asLong();

        // Tworzymy wydatek
        executeGraphqlWithVariables("mutation($groupId: ID!) { addGroupTransaction(groupTransactionDTO: {groupId: $groupId, amount: 100.0, type: \"EXPENSE\", title: \"Wydatek\"}) }", Map.of("groupId", groupId), token1);

        // Usuwamy User2
        executeGraphqlWithVariables("mutation($mId: ID!) { removeMember(membershipId: $mId) }", Map.of("mId", membership2Id), token1);

        // Sprawdzamy czy długi User2 pozostały
        JsonNode debtsNode = executeGraphqlWithVariables("query($groupId: ID!) { groupDebts(groupId: $groupId) { id debtor { email } } }", Map.of("groupId", groupId), token1).path("data").path("groupDebts");
        
        boolean debtRemains = false;
        for (JsonNode debt : debtsNode) {
            if (debt.path("debtor").get("email").asText().equals(user2Email)) {
                debtRemains = true;
            }
        }
        assertTrue(debtRemains, "Długi usuniętego członka grupy powinny zostać zachowane");
    }

    @Test
    @DisplayName("10-13, 17. Tworzenie i walidacja ręcznego długu (createDebt)")
    void manualDebtCreationTests() throws Exception {
        String user2Email = generateUniqueEmail();
        String user3Email = generateUniqueEmail();

        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");
        String token2 = registerAndLogin("User2", user2Email, "pwd123");
        String token3 = registerAndLogin("User3", user3Email, "pwd123"); // Nie w grupie

        JsonNode grp = executeGraphql("mutation { createGroup(groupDTO: {name: \"Debt Test Group\"}) { id ownerId } }", token1).path("data").path("createGroup");
        Long groupId = grp.get("id").asLong();
        Long u1Id = grp.get("ownerId").asLong();

        Long u2Id = executeGraphqlWithVariables("mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user2Email + "\"}) { userId } }", Map.of("groupId", groupId), token1).path("data").path("addMember").get("userId").asLong();

        // 10, 12. Właściciel tworzy ręczny dług między 1 a 2
        String createDebtMutation = "mutation($gId: ID!, $dId: ID!, $cId: ID!) { createDebt(debtDTO: {groupId: $gId, debtorId: $dId, creditorId: $cId, amount: 50.0, title: \"Reczny\"}) { id } }";
        JsonNode successDebt = executeGraphqlWithVariables(createDebtMutation, Map.of("gId", groupId, "dId", u2Id, "cId", u1Id), token1);
        assertNull(successDebt.get("errors"));

        // Pobranie u3Id
        Long u3Id = executeGraphql("mutation { createGroup(groupDTO: {name: \"Dummy\"}) { ownerId } }", token3).path("data").path("createGroup").get("ownerId").asLong();

        // 11. Odrzuca użytkownika spoza grupy
        JsonNode outsideDebt = executeGraphqlWithVariables(createDebtMutation, Map.of("gId", groupId, "dId", u3Id, "cId", u1Id), token1);
        assertNotNull(outsideDebt.get("errors"), "Nie można utworzyć długu z osobą spoza grupy");

        // 11. Odrzuca dług do samego siebie
        JsonNode selfDebt = executeGraphqlWithVariables(createDebtMutation, Map.of("gId", groupId, "dId", u1Id, "cId", u1Id), token1);
        assertNotNull(selfDebt.get("errors"), "Nie można utworzyć długu do samego siebie");

        // 13. Członek grupy nie może utworzyć długu dla innych jeśli nie jest właścicielem (chyba że jest uczestnikiem długu, jeśli logika na to pozwala, ew. odrzuca, sprawdzamy błędy)
        // User 2 (nie właściciel) próbuje utworzyć dług z User 1 - powinien móc, bo jest jego uczestnikiem (o ile serwisy to obsługują).
        JsonNode u2Debt = executeGraphqlWithVariables(createDebtMutation, Map.of("gId", groupId, "dId", u1Id, "cId", u2Id), token2);
        assertNull(u2Debt.get("errors"), "Uczestnik powinien móc utworzyć dług, w którym bierze udział");
    }

    @Test
    @DisplayName("14-16. Usuwanie długów (deleteDebt)")
    void debtDeletionTests() throws Exception {
        String user2Email = generateUniqueEmail();
        String user3Email = generateUniqueEmail();

        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");
        String token2 = registerAndLogin("User2", user2Email, "pwd123");
        String token3 = registerAndLogin("User3", user3Email, "pwd123");

        JsonNode grp = executeGraphql("mutation { createGroup(groupDTO: {name: \"Delete Debt Group\"}) { id ownerId } }", token1).path("data").path("createGroup");
        Long groupId = grp.get("id").asLong();
        Long u1Id = grp.get("ownerId").asLong();

        Long u2Id = executeGraphqlWithVariables("mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user2Email + "\"}) { userId } }", Map.of("groupId", groupId), token1).path("data").path("addMember").get("userId").asLong();
        Long u3Id = executeGraphqlWithVariables("mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user3Email + "\"}) { userId } }", Map.of("groupId", groupId), token1).path("data").path("addMember").get("userId").asLong();

        // Utworzenie długu między u2 i u3
        String createDebtMutation = "mutation($gId: ID!, $dId: ID!, $cId: ID!) { createDebt(debtDTO: {groupId: $gId, debtorId: $dId, creditorId: $cId, amount: 20.0, title: \"Test\"}) { id } }";
        Long debtId = executeGraphqlWithVariables(createDebtMutation, Map.of("gId", groupId, "dId", u2Id, "cId", u3Id), token1).path("data").path("createDebt").get("id").asLong();

        // 16. Właściciel może usunąć dług, chociaż nie jest uczestnikiem (User 1)
        JsonNode ownerDelete = executeGraphqlWithVariables("mutation($dId: ID!) { deleteDebt(debtId: $dId) }", Map.of("dId", debtId), token1);
        assertNull(ownerDelete.get("errors"));
        assertTrue(ownerDelete.path("data").path("deleteDebt").asBoolean());

        // Tworzymy dług ponownie, by przetestować uczestnika
        Long debtId2 = executeGraphqlWithVariables(createDebtMutation, Map.of("gId", groupId, "dId", u2Id, "cId", u3Id), token1).path("data").path("createDebt").get("id").asLong();

        // 14. Uczestnik (User 2) może usunąć
        JsonNode participantDelete = executeGraphqlWithVariables("mutation($dId: ID!) { deleteDebt(debtId: $dId) }", Map.of("dId", debtId2), token2);
        assertNull(participantDelete.get("errors"));
        assertTrue(participantDelete.path("data").path("deleteDebt").asBoolean());

        // Tworzymy jeszcze raz
        Long debtId3 = executeGraphqlWithVariables(createDebtMutation, Map.of("gId", groupId, "dId", u1Id, "cId", u2Id), token1).path("data").path("createDebt").get("id").asLong();

        // 15. User3 (nie uczestnik, nie właściciel) próbuje usunąć
        JsonNode outsiderDelete = executeGraphqlWithVariables("mutation($dId: ID!) { deleteDebt(debtId: $dId) }", Map.of("dId", debtId3), token3);
        assertNotNull(outsiderDelete.get("errors"), "Nie-właściciel i nie-uczestnik nie może usunąć długu");
    }

    @Test
    @DisplayName("18. Usunięcie grupy przez właściciela usuwa powiązane długi i grupę")
    void groupDeletionCascadesToDebts() throws Exception {
        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");
        
        Long groupId = executeGraphql("mutation { createGroup(groupDTO: {name: \"Group to Delete\"}) { id } }", token1).path("data").path("createGroup").get("id").asLong();

        // Dodajemy transakcje (utworzy dług)
        executeGraphqlWithVariables("mutation($groupId: ID!) { addGroupTransaction(groupTransactionDTO: {groupId: $groupId, amount: 100.0, type: \"EXPENSE\", title: \"W\"}) }", Map.of("groupId", groupId), token1);

        // Usuwamy grupę
        JsonNode deleteResponse = executeGraphqlWithVariables("mutation($groupId: ID!) { deleteGroup(id: $groupId) }", Map.of("groupId", groupId), token1);
        assertNull(deleteResponse.get("errors"));
        assertTrue(deleteResponse.path("data").path("deleteGroup").asBoolean());

        // Upewniamy się że nie ma jej w bazie
        assertEquals(0, groupRepository.count());
        assertEquals(0, membershipRepository.count());
        assertEquals(0, debtRepository.count()); // Długi usunięte
    }
}
