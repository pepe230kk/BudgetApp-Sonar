package pk.ni.pasir_kacprzak_krzysztof;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import org.springframework.web.context.WebApplicationContext;

import pk.ni.pasir_kacprzak_krzysztof.dto.LoginDto;
import pk.ni.pasir_kacprzak_krzysztof.dto.UserDTO;
import pk.ni.pasir_kacprzak_krzysztof.repository.DebtRepository;
import pk.ni.pasir_kacprzak_krzysztof.repository.GroupRepository;
import pk.ni.pasir_kacprzak_krzysztof.repository.MembershipRepository;
import pk.ni.pasir_kacprzak_krzysztof.repository.UserRepository;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
public abstract class GraphQLTestBase {

    protected MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected GroupRepository groupRepository;

    @Autowired
    protected MembershipRepository membershipRepository;

    @Autowired
    protected DebtRepository debtRepository;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
        cleanDatabase();
    }

    @AfterEach
    void tearDown() {
        cleanDatabase();
    }

    protected void cleanDatabase() {
        debtRepository.deleteAll();
        membershipRepository.deleteAll();
        groupRepository.deleteAll();
        userRepository.deleteAll();
    }

    protected String generateUniqueEmail() {
        return "test_" + UUID.randomUUID().toString().substring(0, 8) + "@pk.pl";
    }

    protected String registerAndLogin(String username, String email, String password) throws Exception {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername(username);
        userDTO.setEmail(email);
        userDTO.setPassword(password);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk());

        LoginDto loginDto = new LoginDto();
        loginDto.setEmail(email);
        loginDto.setPassword(password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode responseJson = objectMapper.readTree(result.getResponse().getContentAsString());
        return responseJson.get("token").asText();
    }

    protected JsonNode executeGraphql(String query, String token) throws Exception {
        Map<String, String> requestBody = Map.of("query", query);

        MockHttpServletRequestBuilder requestBuilder = post("/graphql")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestBody));

        if (token != null) {
            requestBuilder.header("Authorization", "Bearer " + token);
        }

        MvcResult result = mockMvc.perform(requestBuilder).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    protected JsonNode executeGraphqlWithVariables(String query, Map<String, Object> variables, String token) throws Exception {
        Map<String, Object> requestBody = Map.of(
                "query", query,
                "variables", variables
        );

        MockHttpServletRequestBuilder requestBuilder = post("/graphql")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestBody));

        if (token != null) {
            requestBuilder.header("Authorization", "Bearer " + token);
        }

        MvcResult result = mockMvc.perform(requestBuilder).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
