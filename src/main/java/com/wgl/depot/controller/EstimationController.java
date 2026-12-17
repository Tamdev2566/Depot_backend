package com.wgl.depot.controller;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.entity.DepotEstimation;
import com.wgl.depot.entity.EstimateRevision;
import com.wgl.depot.service.EstimationService;
import com.wgl.depot.service.RbacService;
import com.wgl.depot.service.SurveyMnrV103Service;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class EstimationController {

    private final EstimationService estimationService;
    private final RbacService rbacService;
    private final SurveyMnrV103Service surveyMnrService;

    public EstimationController(EstimationService estimationService, RbacService rbacService, SurveyMnrV103Service surveyMnrService) {
        this.estimationService = estimationService;
        this.rbacService = rbacService;
        this.surveyMnrService = surveyMnrService;
    }

    @RequestMapping(value = "/api/DepotMNR/GetContainerNumberList", method = {RequestMethod.GET, RequestMethod.POST})
    public List<Map<String, Object>> getContainerNumberList(Authentication auth) {
        rbacService.require(auth, "estimation", "FULL", "CREATE", "VIEW");
        return estimationService.listMnrContainerOptions();
    }

    @GetMapping("/api/DepotOnline/GetEstimations")
    public List<DepotEstimation> getEstimations(Authentication auth) {
        rbacService.require(auth, "estimation", "FULL", "CREATE", "VIEW");
        return estimationService.listAllEstimations();
    }

    @GetMapping("/api/DepotOnline/GetEstimation")
    public DepotEstimation getEstimation(
            @RequestParam(required = false) Long gateInId,
            @RequestParam(required = false) String containerNumber,
            Authentication auth
    ) {
        rbacService.require(auth, "estimation", "FULL", "CREATE", "VIEW");
        return estimationService.getOrInitForContainer(gateInId, containerNumber);
    }

    @PostMapping("/api/DepotOnline/SaveEstimation")
    public DepotEstimation saveEstimation(@RequestBody EstimationSaveRequest req, Authentication auth) {
        rbacService.require(auth, "estimation", "FULL", "CREATE");
        return estimationService.saveEstimation(req, auth);
    }

    @RequestMapping(value = {
            "/api/DepotOnline/AddEstimationItem/{estId}",
            "/api/DepotOnline/UpdateEstimationItem/{estId}"
    }, method = {RequestMethod.POST, RequestMethod.PUT})
    public DepotEstimation addOrUpdateItem(@PathVariable Long estId, @RequestBody EstimationItemRequest itemReq, Authentication auth) {
        rbacService.require(auth, "estimation", "FULL", "CREATE");
        return estimationService.addOrUpdateItem(estId, itemReq, auth);
    }

    @DeleteMapping("/api/DepotOnline/DeleteEstimationItem/{itemId}")
    public DepotEstimation deleteItem(@PathVariable Long itemId, Authentication auth) {
        rbacService.require(auth, "estimation", "FULL", "CREATE");
        return estimationService.deleteItem(itemId, auth);
    }

    @PostMapping("/api/DepotOnline/UpdateEstimationStatus/{estId}")
    public DepotEstimation updateStatus(
            @PathVariable Long estId,
            @RequestBody Map<String, String> body,
            Authentication auth
    ) {
        String status = body.getOrDefault("workflowStatus", "SUBMITTED").trim().toUpperCase();
        String reason = body.get("reason");
        if ("APPROVED".equals(status) || "PARTIALLY_APPROVED".equals(status) || "REJECTED".equals(status)) {
            rbacService.require(auth, "approval", "FULL");
        } else {
            rbacService.require(auth, "estimation", "FULL", "CREATE");
        }
        String actor = auth != null ? auth.getName() : "Admin User";
        DepotEstimation updated = estimationService.updateStatus(estId, status, reason, actor, auth);
        surveyMnrService.recordEstimateRevision(updated, reason, auth);
        return updated;
    }

    @GetMapping("/api/DepotOnline/GetEstimateRevisions/{estId}")
    public List<EstimateRevision> getEstimateRevisions(@PathVariable Long estId, Authentication auth) {
        rbacService.require(auth, "estimation", "FULL", "CREATE", "VIEW");
        return surveyMnrService.getRevisions(estId);
    }
}
