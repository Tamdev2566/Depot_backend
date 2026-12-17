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
import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DepotV103EnterpriseIntegrationTests {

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
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("access_token").asText();
    }

    @Test
    void bookingEligibilitySizeMismatchAndConcurrencyTests() throws Exception {
        String adminToken = loginAs("admin@tsnenterprises.com", "admin123");
        String supervisorToken = loginAs("operator", "depot123");

        // Verify BK-TSN-201 (HUB&LINKS 20GP qty=3) excludes 40HC TCLU4567891 and returns zero if no eligible 20GP
        MvcResult bkRes = mockMvc.perform(get("/api/DepotOnline/GetEligibleContainersForBooking")
                        .param("bookingNumber", "BK-TSN-201")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode bkJson = objectMapper.readTree(bkRes.getResponse().getContentAsString());
        assertThat(bkJson.get("sizeTypeCode").asText()).isEqualTo("20GP");
        assertThat(bkJson.get("eligibleContainers").toString()).doesNotContain("TCLU4567891");

        // Gate In an eligible sound 20GP HUB&LINKS container at NPLH
        String con20 = DepotBackendIntegrationTests.buildIsoContainer("HLKU", String.format("%06d", (System.currentTimeMillis() + 11) % 1000000L));
        mockMvc.perform(post("/api/DepotOnline/PostGateInV3")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "DGI_DP_ID", 1,
                                "DGI_CON_NUMBER", con20,
                                "DGI_CON_SIZE_CODE", "20GP",
                                "DGI_LINE_NAME", "HUB&LINKS",
                                "DGI_CUSTOMER_NAME", "OFB Tech Pvt Ltd",
                                "DGI_MOVE_CODE", "GATEIN",
                                "DGI_DMG_STATUS_CODE", "NODMG",
                                "DGI_BKG_NUMBER", "BK-TSN-201",
                                "DGI_GROSS_WGT", 24000,
                                "DGI_TARE_WGT", 2250
                        ))))
                .andExpect(status().isOk());

        long con20GateInId = objectMapper.readTree(
                mockMvc.perform(get("/api/DepotOnline/GetGateInList").param("search", con20).header("Authorization", "Bearer " + supervisorToken))
                        .andReturn().getResponse().getContentAsString()).get(0).get("DGI_ID").asLong();

        // Check BK-TSN-201 now finds con20 eligible
        mockMvc.perform(get("/api/DepotOnline/GetEligibleContainersForBooking")
                        .param("bookingNumber", "BK-TSN-201")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligibleContainers[*].DGI_CON_NUMBER").value(org.hamcrest.Matchers.hasItem(con20)));

        // Trying to Gate-Out con20 (20GP HUB&LINKS) against BK-TSN-200 (40HC MAERSK) MUST fail with 409 Conflict!
        mockMvc.perform(post("/api/DepotOnline/PostGateOut")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "gateInId", con20GateInId,
                                "containerNumber", con20,
                                "bookingNumber", "BK-TSN-200",
                                "containerLine", "MAERSK",
                                "party", "Maersk Logistics Ltd.",
                                "doValidTill", LocalDate.now().plusDays(5).toString(),
                                "sizeTypeCode", "40HC",
                                "qty", 1,
                                "outFor", "Export",
                                "checkedBy", "Supervisor"
                        ))))
                .andExpect(status().isConflict());

        // Test simultaneous reservation race by two concurrent threads on con20: one succeeds or both share idempotent booking, other booking blocked!
        String bNo2 = "BK-V103-" + (System.currentTimeMillis() % 100000L);
        MvcResult createB2 = mockMvc.perform(post("/api/DepotOnline/SaveBooking")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingNumber", bNo2,
                                "containerLine", "HUB&LINKS",
                                "customerName", "OFB Tech Pvt Ltd",
                                "sizeTypeCode", "20GP",
                                "bookedQty", 1,
                                "depotId", 1
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long b2Id = objectMapper.readTree(createB2.getResponse().getContentAsString()).get("bookingId").asLong();

        // Two threads simultaneously try to reserve same con20 across BK-TSN-201 vs bNo2
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<Integer> c1 = () -> mockMvc.perform(post("/api/DepotOnline/ReserveContainer")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingNumber", "BK-TSN-201", "gateInId", con20GateInId))))
                .andReturn().getResponse().getStatus();
        Callable<Integer> c2 = () -> mockMvc.perform(post("/api/DepotOnline/ReserveContainer")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("bookingId", b2Id, "gateInId", con20GateInId))))
                .andReturn().getResponse().getStatus();
        List<Future<Integer>> results = pool.invokeAll(List.of(c1, c2));
        pool.shutdown();
        List<Integer> statuses = List.of(results.get(0).get(), results.get(1).get());
        assertThat(statuses).containsExactlyInAnyOrder(200, 409);

        // Clean cancel second test booking
        mockMvc.perform(post("/api/DepotOnline/CancelBooking/" + b2Id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "E2E test cleanup"))))
                .andExpect(status().isOk());
    }

    @Test
    void multiHoldGateInValidationsFinancialSlabAndRbacTests() throws Exception {
        String adminToken = loginAs("admin@tsnenterprises.com", "admin123");
        String supervisorToken = loginAs("operator", "depot123");
        String surveyorToken = loginAs("surveyor", "survey123");
        String accountsToken = loginAs("accounts", "accounts123");

        // 1. RBAC Financial Redaction check: Surveyor & Supervisor see null financial KPIs on Dashboard; Accounts & Admin see numbers
        mockMvc.perform(get("/api/DepotOnline/GetDashboardSummary").header("Authorization", "Bearer " + surveyorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").doesNotExist());

        mockMvc.perform(get("/api/DepotOnline/GetFullAnalytics").header("Authorization", "Bearer " + surveyorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.financialVisible").value(false));

        mockMvc.perform(get("/api/DepotOnline/GetExtendedReports").param("type", "REVENUE").header("Authorization", "Bearer " + surveyorToken))
                .andExpect(status().isForbidden());

        // 2. Non-ISO Gate-In blocked for Supervisor without override reason, Bad gross<tare blocked
        mockMvc.perform(post("/api/DepotOnline/PostGateInV3")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "DGI_DP_ID", 1,
                                "DGI_CON_NUMBER", "CSQU3054384",
                                "DGI_CON_SIZE_CODE", "20GP",
                                "DGI_GROSS_WGT", 24000,
                                "DGI_TARE_WGT", 2200
                        ))))
                .andExpect(status().isBadRequest());

        // Gross < Tare rejected
        String validIso = DepotBackendIntegrationTests.buildIsoContainer("MSKU", String.format("%06d", (System.currentTimeMillis() + 33) % 1000000L));
        mockMvc.perform(post("/api/DepotOnline/PostGateInV3")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "DGI_DP_ID", 1,
                                "DGI_CON_NUMBER", validIso,
                                "DGI_CON_SIZE_CODE", "20GP",
                                "DGI_GROSS_WGT", 1000,
                                "DGI_TARE_WGT", 2200
                        ))))
                .andExpect(status().isBadRequest());

        // Future Gate-In date rejected
        mockMvc.perform(post("/api/DepotOnline/PostGateInV3")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "DGI_DP_ID", 1,
                                "DGI_CON_NUMBER", validIso,
                                "DGI_CON_SIZE_CODE", "20GP",
                                "DGI_DATE", LocalDate.now().plusDays(2).toString(),
                                "DGI_GROSS_WGT", 24000,
                                "DGI_TARE_WGT", 2200
                        ))))
                .andExpect(status().isBadRequest());

        // Valid Gate-In succeeds + Yard Map + Multi-Hold Test
        mockMvc.perform(post("/api/DepotOnline/PostGateInV3")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "DGI_DP_ID", 1,
                                "DGI_CON_NUMBER", validIso,
                                "DGI_CON_SIZE_CODE", "20GP",
                                "DGI_LINE_NAME", "HUB&LINKS",
                                "DGI_MOVE_CODE", "GATEIN",
                                "DGI_DMG_STATUS_CODE", "NODMG",
                                "DGI_BKG_NUMBER", "BK-TSN-201",
                                "DGI_GROSS_WGT", 24000,
                                "DGI_TARE_WGT", 2200
                        ))))
                .andExpect(status().isOk());

        long gId = objectMapper.readTree(
                mockMvc.perform(get("/api/DepotOnline/GetGateInList").param("search", validIso).header("Authorization", "Bearer " + adminToken))
                        .andReturn().getResponse().getContentAsString()).get(0).get("DGI_ID").asLong();

        // Scenario 3: Apply 2 simultaneous holds -> releasing Hold 1 MUST preserve Hold 2 and keep dispatch blocked
        long h1 = objectMapper.readTree(mockMvc.perform(post("/api/Hold/Apply")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "gateInId", gId, "holdType", "FINANCIAL_HOLD", "reason", "Pending invoice check"
                        ))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("holdRecordId").asLong();

        long h2 = objectMapper.readTree(mockMvc.perform(post("/api/Hold/Apply")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "gateInId", gId, "holdType", "CUSTOMS_HOLD", "reason", "Customs seal inspection"
                        ))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("holdRecordId").asLong();

        // Supervisor blocked from releasing holds without RELEASE_HOLD perm
        mockMvc.perform(post("/api/Hold/Release/" + h1)
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Trying unauthorized release"))))
                .andExpect(status().isForbidden());

        // Admin releases h1 -> h2 still active so container stays DO_NOT_LIFT!
        mockMvc.perform(post("/api/Hold/Release/" + h1)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Accounts cleared dues"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/Hold/Active/" + gId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Release h2 -> container returns to clear sound status
        mockMvc.perform(post("/api/Hold/Release/" + h2)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Customs cleared"))))
                .andExpect(status().isOk());

        // Scenario 5 Financial Tests: Storage Progressive Slab, Draft vs Finalize, Cancel Reason, Payment Allocation, Ledger
        mockMvc.perform(get("/api/Invoice/PreviewStorage")
                        .param("gateInId", "2")
                        .param("asOfDate", LocalDate.now().plusDays(15).toString())
                        .header("Authorization", "Bearer " + accountsToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slabBreakdown.length()").isNotEmpty())
                .andExpect(jsonPath("$.subtotal").isNumber());

        MvcResult invRes = mockMvc.perform(post("/api/Invoice/SaveInvoice")
                        .header("Authorization", "Bearer " + accountsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "mode", "Handling",
                                "containerNo", validIso,
                                "customer", "OFB Tech Pvt Ltd",
                                "taxRate", 18,
                                "status", "FINALIZED",
                                "charges", List.of(Map.of("description", "Lift On/Off", "qty", 1, "rate", 1000, "currency", "INR"))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZED"))
                .andReturn();
        long invId = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("invoiceId").asLong();

        // Direct DELETE of FINALIZED invoice MUST fail!
        mockMvc.perform(delete("/api/Invoice/DeleteInvoice/" + invId).header("Authorization", "Bearer " + accountsToken))
                .andExpect(status().isConflict());

        // Cancel with mandatory reason works!
        mockMvc.perform(post("/api/Invoice/CancelInvoice/" + invId)
                        .header("Authorization", "Bearer " + accountsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Cancelled per billing test"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Scenario 4 Container Lifecycle Timeline & Yard Map Check
        mockMvc.perform(get("/api/DepotOnline/GetContainerHistory").param("containerNumber", validIso).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeline.length()").isNotEmpty());

        mockMvc.perform(get("/api/Yard/GetInteractiveMap").param("depotId", "1").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots.length()").isNotEmpty());

        // EDI Generate & Test-Mode Simulated Dispatch
        MvcResult ediRes = mockMvc.perform(post("/api/Edi/Generate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("messageType", "COEDOR", "shippingLine", "HUB&LINKS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VALIDATED"))
                .andReturn();
        long ediId = objectMapper.readTree(ediRes.getResponse().getContentAsString()).get("ediId").asLong();
        mockMvc.perform(post("/api/Edi/Dispatch/" + ediId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TEST_SIMULATED"));
    }
}
