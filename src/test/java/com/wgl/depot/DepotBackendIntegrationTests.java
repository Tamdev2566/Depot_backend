package com.wgl.depot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DepotBackendIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/Token")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", username)
                        .param("password", password)
                        .param("grant_type", "password"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("access_token").asText();
    }

    @Test
    void fullDepotLifecycleAndRbacSecurityTests() throws Exception {
        String adminToken = loginAs("admin@tsnenterprises.com", "admin123");
        String supervisorToken = loginAs("operator", "depot123");
        String surveyorToken = loginAs("surveyor", "survey123");
        String accountsToken = loginAs("accounts", "accounts123");

        // 1. Verify User Password Check returns permissions
        mockMvc.perform(post("/api/CustomerPasswordCheck/GetCustomerPasswordCheck")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("user_code", "operator", "user_pass", "depot123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("Yard Supervisor"))
                .andExpect(jsonPath("$[0].permissions.userManagement").value("NONE"))
                .andExpect(jsonPath("$[0].permissions.approval").value("NONE"));

        // 2. Bug 1 RBAC Backend Enforcement Checks
        // Supervisor cannot access User Management, Estimation Approval, SaveInvoice, or SaveDepot
        mockMvc.perform(get("/api/UserCompany/GetUserMaster").header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/UserCompany/SaveUser")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("userCode", "hack", "email", "hack@x.com"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/Depot/SaveDepot")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("depotCode", "X", "depotName", "X"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/Invoice/SaveInvoice")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("containerNo", "ABCD1234567", "charges", List.of()))))
                .andExpect(status().isForbidden());

        // Surveyor cannot access Invoices or Gate-In Create, and cannot Approve Estimations
        mockMvc.perform(get("/api/Invoice/ListInvoices").header("Authorization", "Bearer " + surveyorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/DepotOnline/UpdateEstimationStatus/1")
                        .header("Authorization", "Bearer " + surveyorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("workflowStatus", "APPROVED"))))
                .andExpect(status().isForbidden());

        // Accounts can access Invoices, and SaveCustomer (LIMITED), but NOT SaveDepot or PostGateIn
        mockMvc.perform(get("/api/Invoice/ListInvoices").header("Authorization", "Bearer " + accountsToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/Depot/SaveDepot")
                        .header("Authorization", "Bearer " + accountsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("depotCode", "X", "depotName", "X"))))
                .andExpect(status().isForbidden());

        // 3. Supervisor creates a Gate-In container with valid ISO 6346 check digit
        String testContainer = buildIsoContainer("TSTU", String.format("%06d", System.currentTimeMillis() % 1000000L));
        Map<String, Object> gateInPayload = Map.of(
                "DGI_DP_ID", 1,
                "DGI_CON_NUMBER", testContainer,
                "DGI_CON_SIZE_CODE", "40HC",
                "DGI_LINE_NAME", "MAERSK",
                "DGI_MOVE_CODE", "GATEIN",
                "DGI_DMG_STATUS_CODE", "REPAIR",
                "DGI_BKG_NUMBER", "BK-TSN-200",
                "DGI_DO_NOT_LIFT", 0,
                "DGI_GROSS_WGT", 30480,
                "DGI_TARE_WGT", 3800
        );
        mockMvc.perform(post("/api/DepotOnline/PostGateIn")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(gateInPayload)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Gate-In Entry Saved Successfully")));

        MvcResult listRes = mockMvc.perform(get("/api/DepotOnline/GetGateInList")
                        .param("search", testContainer)
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode gateInArr = objectMapper.readTree(listRes.getResponse().getContentAsString());
        assertThat(gateInArr.size()).isGreaterThan(0);
        long gateInId = gateInArr.get(0).get("DGI_ID").asLong();

        // 4. Bug 3 Check: UNDER_ESTIMATION container must NOT appear in eligible Gate-Out dropdown and must fail PostGateOut
        MvcResult eligibleRes = mockMvc.perform(get("/api/DepotOnline/GetAvailableContainers")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(eligibleRes.getResponse().getContentAsString()).doesNotContain(testContainer);

        // Bug 2 Check: Empty DO fields fail with 400 Bad Request; expired DO fails with 409 Conflict
        mockMvc.perform(post("/api/DepotOnline/PostGateOut")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("containerNumber", testContainer))))
                .andExpect(status().isBadRequest());

        Map<String, Object> expiredDoPayload = Map.of(
                "gateInId", gateInId,
                "containerNumber", testContainer,
                "bookingNumber", "BK-TSN-200",
                "containerLine", "MAERSK",
                "party", "Maersk Logistics Ltd.",
                "doValidTill", LocalDate.now().minusDays(1).toString(),
                "sizeTypeCode", "40HC",
                "qty", 1,
                "outFor", "Export",
                "checkedBy", "Supervisor"
        );
        mockMvc.perform(post("/api/DepotOnline/PostGateOut")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(expiredDoPayload)))
                .andExpect(status().isConflict());

        // 5. Surveyor initializes Estimation & adds line item -> Admin Approves -> QC Pass -> Ready for Delivery
        MvcResult estRes = mockMvc.perform(get("/api/DepotOnline/GetEstimation")
                        .param("gateInId", String.valueOf(gateInId))
                        .header("Authorization", "Bearer " + surveyorToken))
                .andExpect(status().isOk())
                .andReturn();
        long estId = objectMapper.readTree(estRes.getResponse().getContentAsString()).get("estId").asLong();

        mockMvc.perform(post("/api/DepotOnline/AddEstimationItem/" + estId)
                        .header("Authorization", "Bearer " + surveyorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "com", "WWW", "rpr", "PA", "loc", "DT", "lng", 4, "wdh", 2, "qty", 1, "mhr", 1, "lct", 50, "mct", 80, "rp", "U"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(130.0));

        // Supervisor blocked from Approving
        mockMvc.perform(post("/api/DepotOnline/UpdateEstimationStatus/" + estId)
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("workflowStatus", "APPROVED"))))
                .andExpect(status().isForbidden());

        // Admin approves -> Work Order -> Completed -> QC Pass
        mockMvc.perform(post("/api/DepotOnline/UpdateEstimationStatus/" + estId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("workflowStatus", "APPROVED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStatus").value("APPROVED"));

        MvcResult woRes = mockMvc.perform(post("/api/DepotOnline/CreateWorkOrder")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "estimationId", estId,
                                "assignedTo", "MNR Workshop",
                                "bayLocation", "BAY-01"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long woId = objectMapper.readTree(woRes.getResponse().getContentAsString()).get("woId").asLong();

        mockMvc.perform(post("/api/DepotOnline/UpdateWorkOrderStatus/" + woId)
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED", "completionNotes", "Repaired"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/DepotOnline/SubmitQualityCheck")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "workOrderId", woId,
                                "gateInId", gateInId,
                                "structuralPass", true,
                                "watertightPass", true,
                                "doorSealPass", true,
                                "floorPass", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("PASSED"));

        // Now container is REPAIRED and matches BK-TSN-200 (40HC MAERSK) -> Gate-Out succeeds!
        Map<String, Object> validDoPayload = Map.of(
                "gateInId", gateInId,
                "containerNumber", testContainer,
                "bookingNumber", "BK-TSN-200",
                "containerLine", "MAERSK",
                "party", "Maersk Logistics Ltd.",
                "doValidTill", LocalDate.now().plusDays(5).toString(),
                "sizeTypeCode", "40HC",
                "qty", 1,
                "outFor", "Export",
                "checkedBy", "Supervisor"
        );
        mockMvc.perform(post("/api/DepotOnline/PostGateOut")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDoPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.DGO_CONTAINER_NUMBER").value(testContainer));

        // 6. Bug 7 Check: Accounts saves Invoice, Duplicate Invoice is blocked with 409 Conflict
        Map<String, Object> invoicePayload = Map.of(
                "mode", "Gate-Out",
                "containerNo", testContainer,
                "customer", "TEST INDUSTRIES",
                "taxRate", 10,
                "status", "ISSUED",
                "charges", List.of(Map.of("description", "LOLO", "qty", 1, "rate", 120, "currency", "USD"))
        );
        mockMvc.perform(post("/api/Invoice/SaveInvoice")
                        .header("Authorization", "Bearer " + accountsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invoicePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grandTotal").value(132.0));

        mockMvc.perform(post("/api/Invoice/SaveInvoice")
                        .header("Authorization", "Bearer " + accountsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invoicePayload)))
                .andExpect(status().isConflict());

        // 7. Bug 5 Check: Dashboard TEU & metrics
        mockMvc.perform(get("/api/DepotOnline/GetDashboardSummary")
                        .param("days", "7")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTeu").isNumber())
                .andExpect(jsonPath("$.depotOccupancy.length()").value(4))
                .andExpect(jsonPath("$.containerAgeing.length()").value(4));
    }

    static String buildIsoContainer(String prefix4, String sixDigits) {
        String p = prefix4.toUpperCase();
        String d = sixDigits;
        String base = p + d;
        String alpha = "0123456789A?BCDEFGHIJK?LMNOPQRSTU?VWXYZ";
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char ch = base.charAt(i);
            int v = i < 4 ? alpha.indexOf(ch) : (ch - '0');
            sum += v * (1 << i);
        }
        int cd = (sum % 11) % 10;
        return base + cd;
    }
}
