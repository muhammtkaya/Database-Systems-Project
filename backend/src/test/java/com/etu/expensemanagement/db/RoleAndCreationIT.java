package com.etu.expensemanagement.db;

import com.etu.expensemanagement.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end tests for Phase 4 (roles, employee creation, category creation, approval scope). */
@SpringBootTest(properties = "app.dev-identity.enabled=true")@AutoConfigureMockMvc
@Transactional
class RoleAndCreationIT {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    RoleRepository roles;

    @Test
    void rolesAreReadFromDatabase() {
        var all = roles.findAllOrderById();
        assertThat(all).hasSize(4);
        assertThat(roles.findById(4).orElseThrow().name()).isEqualTo("finance_admin");
    }

    @Test
    void me_includesRoleName() throws Exception {
        mockMvc.perform(get("/api/employees/me").header("X-Dev-Employee-Id", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roleId").value(4))
                .andExpect(jsonPath("$.roleName").value("finance_admin"));
    }

    @Test
    void team_forEmployee_returns403() throws Exception {
        mockMvc.perform(get("/api/employees/team").header("X-Dev-Employee-Id", "109"))
                .andExpect(status().isForbidden());
    }

    @Test
    void team_forFinanceAdmin_returnsAllEmployees() throws Exception {
        mockMvc.perform(get("/api/employees/team").header("X-Dev-Employee-Id", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(20)));
    }

    @Test
    void createEmployee_byAdminInSubDepartment_returns201() throws Exception {
        String body = """
                {
                  "firstName": "Yeni",
                  "lastName": "Calisan",
                  "departmentId": 5,
                  "supervisorId": 105,
                  "roleId": 1,
                  "mail": "yeni.calisan.test@sirket.com",
                  "password": "tempPassword123"
                }
                """;

        mockMvc.perform(post("/api/employees")
                .header("X-Dev-Employee-Id", "102")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.departmentId").value(5))
                .andExpect(jsonPath("$.roleId").value(1))
                .andExpect(jsonPath("$.roleName").value("employee"))
                .andExpect(jsonPath("$.mail").value("yeni.calisan.test@sirket.com"));
    }

    @Test
    void createEmployee_byAdminOutsideDepartment_returns403() throws Exception {
        String body = """
                {
                  "firstName": "Dis",
                  "lastName": "Departman",
                  "departmentId": 3,
                  "roleId": 1,
                  "mail": "dis.departman@sirket.com",
                  "password": "tempPassword123"
                }
                """;

        mockMvc.perform(post("/api/employees")
                .header("X-Dev-Employee-Id", "102")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void createEmployee_byAdminAssigningFinanceAdmin_returns403() throws Exception {
        String body = """
                {
                  "firstName": "Yetki",
                  "lastName": "Yukseltme",
                  "departmentId": 5,
                  "roleId": 4,
                  "mail": "yetki.yukseltme@sirket.com",
                  "password": "tempPassword123"
                }
                """;

        mockMvc.perform(post("/api/employees")
                .header("X-Dev-Employee-Id", "102")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void createEmployee_duplicateEmail_returns409() throws Exception {
        String body = """
                {
                  "firstName": "Tekrar",
                  "lastName": "Mail",
                  "departmentId": 5,
                  "roleId": 1,
                  "mail": "emre.arslan@sirket.com",
                  "password": "tempPassword123"
                }
                """;

        mockMvc.perform(post("/api/employees")
                .header("X-Dev-Employee-Id", "101")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void createCategory_byFinanceAdmin_returns201() throws Exception {
        mockMvc.perform(post("/api/categories")
                .header("X-Dev-Employee-Id", "101")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Test Danışmanlık\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Test Danışmanlık"));
    }

    @Test
    void createCategory_byAdmin_returns403() throws Exception {
        mockMvc.perform(post("/api/categories")
                .header("X-Dev-Employee-Id", "102")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Yetkisiz Kategori\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void createCategory_duplicateName_returns409() throws Exception {
        mockMvc.perform(post("/api/categories")
                .header("X-Dev-Employee-Id", "101")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Ulaşım\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void approveExpense_byManagerOutsideDepartmentScope_returns403() throws Exception {
        // Expense 6 is PENDING in department 3; employee 105 is manager of department 5 only.
        mockMvc.perform(post("/api/expenses/6/approve")
                .header("X-Dev-Employee-Id", "105")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment\": \"Yetkisiz onay denemesi\"}"))
                .andExpect(status().isForbidden());
    }
}