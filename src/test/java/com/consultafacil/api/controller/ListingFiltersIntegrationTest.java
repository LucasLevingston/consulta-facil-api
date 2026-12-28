package com.consultafacil.api.controller;

import com.consultafacil.ConsultaFacilApplication;
import com.consultafacil.domain.port.out.billing.InvoiceRepositoryPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = ConsultaFacilApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {"spring.profiles.active=test"})
class ListingFiltersIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired InvoiceRepositoryPort invoiceRepository;

    @Test
    void professionals_acceptServiceTitleAndState() throws Exception {
        mockMvc.perform(get("/professionals").param("serviceTitle", "inexistente").param("state", "ZZ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void myInvoices_requireAuthentication() throws Exception {
        mockMvc.perform(get("/billing/invoices")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminAnalytics_acceptThePeriodSentByTheWeb() throws Exception {
        for (String path : new String[]{"financial", "users", "appointments", "referrals"}) {
            var result = mockMvc.perform(get("/admin/analytics/" + path).param("period", "30d")).andReturn();
            assertThat(result.getResponse().getStatus())
                    .as("%s: %s %s", path, result.getResolvedException(), result.getResponse().getContentAsString())
                    .isEqualTo(200);
        }
    }

    @Test
    void invoicesByPayer_queryRuns() {
        assertThat(invoiceRepository.findByPayerId("nobody")).isEmpty();
    }
}
