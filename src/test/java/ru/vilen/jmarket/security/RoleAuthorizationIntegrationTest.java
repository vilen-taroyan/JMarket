package ru.vilen.jmarket.security;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import ru.vilen.jmarket.TestcontainersConfiguration;
import ru.vilen.jmarket.entity.Ad;
import ru.vilen.jmarket.entity.AdStatus;
import ru.vilen.jmarket.entity.Role;
import ru.vilen.jmarket.entity.User;
import ru.vilen.jmarket.repository.AdRepository;
import ru.vilen.jmarket.repository.CategoryRepository;
import ru.vilen.jmarket.repository.UserRepository;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties =
        "jmarket.security.jwt.secret=" +
                "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RoleAuthorizationIntegrationTest {

    private static final String PASSWORD = "password123";
    private static final String NEW_CATEGORY_NAME = "Хобби";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdRepository adRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        adRepository.deleteAll();
        userRepository.deleteAll();
    }

    @AfterEach
    void removeCreatedCategory() {
        categoryRepository.findByName(NEW_CATEGORY_NAME)
                .ifPresent(categoryRepository::delete);
    }

    @Test
    void createCategory_shouldBeAllowedOnlyForAdmin() throws Exception {
        String userToken = loginAs("user@example.com", Role.USER);
        String adminToken = loginAs("admin@example.com", Role.ADMIN);

        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(categoryJson(NEW_CATEGORY_NAME)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(categoryJson(NEW_CATEGORY_NAME)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(NEW_CATEGORY_NAME));

        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(categoryJson("хобби")))
                .andExpect(status().isConflict());
    }

    @Test
    void adminDeleteAd_shouldDeleteAnotherUsersAd_onlyForAdmin() throws Exception {
        User author = saveUser("author@example.com", Role.USER);
        Ad ad = saveAd(author);

        String userToken = loginAs("user@example.com", Role.USER);
        String adminToken = loginAs("admin@example.com", Role.ADMIN);

        mockMvc.perform(delete("/api/admin/ads/{id}", ad.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        assertThat(adRepository.existsById(ad.getId())).isTrue();

        mockMvc.perform(delete("/api/admin/ads/{id}", ad.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(adRepository.existsById(ad.getId())).isFalse();
    }

    private String loginAs(String email, Role role) throws Exception {
        saveUser(email, role);

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.accessToken");
    }

    private User saveUser(String email, Role role) {
        User user = new User();
        user.setName("Test");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);

        return userRepository.save(user);
    }

    private Ad saveAd(User author) {
        Ad ad = new Ad();
        ad.setTitle("Phone");
        ad.setDescription("Good phone");
        ad.setPrice(new BigDecimal("15000.00"));
        ad.setAuthor(author);
        ad.setStatus(AdStatus.ACTIVE);
        ad.setCategory(categoryRepository.findByName("Электроника").orElseThrow());

        return adRepository.save(ad);
    }

    private String categoryJson(String name) {
        return """
                {
                  "name": "%s"
                }
                """.formatted(name);
    }
}
