package pk.ni.pasir_kacprzak_krzysztof;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class GroupManagementIntegrationTest extends GraphQLTestBase {

    @Test
    @DisplayName("1. Utworzenie grupy dodaje właściciela jako członka i zwraca ją w myGroups")
    void shouldCreateGroupAndAddOwnerAsMember() throws Exception {
        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");

        // Stworzenie grupy
        String createGroupQuery = "mutation { createGroup(groupDTO: {name: \"Test Group\"}) { id name ownerId } }";
        JsonNode createResponse = executeGraphql(createGroupQuery, token1);

        assertNull(createResponse.get("errors"), "Zapytanie GraphQL nie powinno zwrócić błędów");
        JsonNode groupData = createResponse.path("data").path("createGroup");
        Long groupId = groupData.get("id").asLong();
        assertEquals("Test Group", groupData.get("name").asText());

        // Sprawdzenie w myGroups
        String myGroupsQuery = "query { myGroups { id name } }";
        JsonNode myGroupsResponse = executeGraphql(myGroupsQuery, token1);
        
        boolean found = false;
        for (JsonNode g : myGroupsResponse.path("data").path("myGroups")) {
            if (g.get("id").asLong() == groupId) {
                found = true;
                break;
            }
        }
        assertTrue(found, "Utworzona grupa powinna być zwrócona w zapytaniu myGroups");
    }

    @Test
    @DisplayName("2. Tylko właściciel grupy może dodawać członków")
    void onlyOwnerCanAddMembers() throws Exception {
        String user1Email = generateUniqueEmail();
        String user2Email = generateUniqueEmail();
        String user3Email = generateUniqueEmail();

        String token1 = registerAndLogin("User1", user1Email, "pwd123");
        String token2 = registerAndLogin("User2", user2Email, "pwd123");
        String token3 = registerAndLogin("User3", user3Email, "pwd123");

        // User1 tworzy grupę
        JsonNode groupData = executeGraphql("mutation { createGroup(groupDTO: {name: \"Group 2\"}) { id } }", token1).path("data").path("createGroup");
        Long groupId = groupData.get("id").asLong();

        // User2 próbuje dodać User3
        String addMemberQuery = "mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user3Email + "\"}) { id } }";
        JsonNode addResponseFail = executeGraphqlWithVariables(addMemberQuery, Map.of("groupId", groupId), token2);
        
        assertNotNull(addResponseFail.get("errors"), "Próba dodania przez nie-właściciela powinna rzucić błąd AccessDenied");

        // User1 dodaje User2
        String addMemberQueryOwner = "mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user2Email + "\"}) { id userEmail } }";
        JsonNode addResponseSuccess = executeGraphqlWithVariables(addMemberQueryOwner, Map.of("groupId", groupId), token1);
        
        assertNull(addResponseSuccess.get("errors"));
        assertEquals(user2Email, addResponseSuccess.path("data").path("addMember").path("userEmail").asText());
    }

    @Test
    @DisplayName("3. groupMembers zwraca członków grupy tylko członkowi tej grupy")
    void groupMembersAreReturnedOnlyToMembers() throws Exception {
        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");
        String token2 = registerAndLogin("User2", generateUniqueEmail(), "pwd123"); // Nie będzie w grupie

        Long groupId = executeGraphql("mutation { createGroup(groupDTO: {name: \"Group 3\"}) { id } }", token1)
                .path("data").path("createGroup").get("id").asLong();

        String membersQuery = "query($groupId: ID!) { groupMembers(groupId: $groupId) { id userEmail } }";

        // Próba User2 (spoza grupy)
        JsonNode membersResponseFail = executeGraphqlWithVariables(membersQuery, Map.of("groupId", groupId), token2);
        assertNotNull(membersResponseFail.get("errors"), "Osoba spoza grupy powinna dostać błąd przy pobieraniu członków");

        // Próba User1 (członek grupy)
        JsonNode membersResponseSuccess = executeGraphqlWithVariables(membersQuery, Map.of("groupId", groupId), token1);
        assertNull(membersResponseSuccess.get("errors"));
        assertTrue(membersResponseSuccess.path("data").path("groupMembers").isArray());
        assertTrue(membersResponseSuccess.path("data").path("groupMembers").size() >= 1);
    }

    @Test
    @DisplayName("8. Nie można usunąć właściciela z jego grupy przez removeMember")
    void ownerCannotBeRemovedFromGroup() throws Exception {
        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");

        Long groupId = executeGraphql("mutation { createGroup(groupDTO: {name: \"Group 8\"}) { id } }", token1)
                .path("data").path("createGroup").get("id").asLong();

        // Znajdź membershipId właściciela
        JsonNode members = executeGraphqlWithVariables("query($groupId: ID!) { groupMembers(groupId: $groupId) { id } }", Map.of("groupId", groupId), token1)
                .path("data").path("groupMembers");
        
        Long ownerMembershipId = members.get(0).get("id").asLong();

        // Próba usunięcia
        JsonNode removeFail = executeGraphqlWithVariables("mutation($mId: ID!) { removeMember(membershipId: $mId) }", Map.of("mId", ownerMembershipId), token1);
        assertNotNull(removeFail.get("errors"), "Usunięcie właściciela z grupy powinno się nie udać");
    }

    @Test
    @DisplayName("9. Członek grupy niebędący właścicielem nie może usunąć grupy")
    void nonOwnerCannotDeleteGroup() throws Exception {
        String user2Email = generateUniqueEmail();
        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");
        String token2 = registerAndLogin("User2", user2Email, "pwd123");

        Long groupId = executeGraphql("mutation { createGroup(groupDTO: {name: \"Group 9\"}) { id } }", token1)
                .path("data").path("createGroup").get("id").asLong();

        executeGraphqlWithVariables("mutation($groupId: ID!) { addMember(membershipDTO: {groupId: $groupId, userEmail: \"" + user2Email + "\"}) { id } }", Map.of("groupId", groupId), token1);

        // User2 próbuje usunąć grupę
        JsonNode deleteFail = executeGraphqlWithVariables("mutation($groupId: ID!) { deleteGroup(id: $groupId) }", Map.of("groupId", groupId), token2);
        assertNotNull(deleteFail.get("errors"), "Członek niebędący właścicielem nie może usunąć grupy");
    }

    @Test
    @DisplayName("17. Walidacje danych wejściowych GraphQL odrzucają puste lub niepoprawne wartości")
    void inputValidationRejectsEmptyValues() throws Exception {
        String token1 = registerAndLogin("User1", generateUniqueEmail(), "pwd123");

        // Pusta nazwa grupy
        JsonNode invalidGroupResponse = executeGraphql("mutation { createGroup(groupDTO: {name: \"\"}) { id } }", token1);
        assertNotNull(invalidGroupResponse.get("errors"), "Tworzenie grupy z pustą nazwą powinno rzucać błędem walidacji");
        assertTrue(invalidGroupResponse.get("errors").toString().contains("Nazwa grupy nie może być pusta") || 
                   invalidGroupResponse.get("errors").toString().contains("Validation") || 
                   invalidGroupResponse.get("errors").toString().contains("ConstraintViolationException"));
    }
}
