package com.wgl.depot.controller;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.service.GateInService;
import com.wgl.depot.service.RbacService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class GateInController {

    private final GateInService gateInService;
    private final RbacService rbacService;

    public GateInController(GateInService gateInService, RbacService rbacService) {
        this.gateInService = gateInService;
        this.rbacService = rbacService;
    }

    @RequestMapping(value = {
            "/api/DepotOnline/GetGateInList",
            "/api/Payment/GetPurchaseInvDetails"
    }, method = {RequestMethod.GET, RequestMethod.POST})
    public List<GateInDto> listGateIn(
            @RequestParam(required = false) String search,
            @RequestBody(required = false) Map<String, Object> body,
            Authentication auth
    ) {
        rbacService.require(auth, "gateIn", "FULL", "VIEW");
        String s = search;
        if ((s == null || s.isBlank()) && body != null && body.get("search") != null) {
            s = String.valueOf(body.get("search"));
        }
        return gateInService.listGateIn(s);
    }

    @GetMapping("/api/DepotOnline/GetGateIn/{id}")
    public GateInDto getById(@PathVariable Long id, Authentication auth) {
        rbacService.require(auth, "gateIn", "FULL", "VIEW");
        return gateInService.getById(id);
    }

    @PostMapping("/api/DepotOnline/PostGateIn")
    public String postGateIn(@RequestBody GateInRequest request, Authentication auth) {
        rbacService.require(auth, "gateIn", "FULL");
        return gateInService.createGateIn(request, auth);
    }

    @RequestMapping(value = "/api/DepotOnline/UpdateGateIn/{id}", method = {RequestMethod.PUT, RequestMethod.POST})
    public String updateGateIn(@PathVariable Long id, @RequestBody GateInRequest request, Authentication auth) {
        rbacService.require(auth, "gateIn", "FULL");
        return gateInService.updateGateIn(id, request, auth);
    }

    @DeleteMapping("/api/DepotOnline/DeleteGateIn/{id}")
    public Map<String, Object> deleteGateIn(@PathVariable Long id, Authentication auth) {
        rbacService.require(auth, "gateIn", "FULL");
        gateInService.deleteGateIn(id, auth);
        return Map.of("success", true, "message", "Gate-In record deleted");
    }

    @PostMapping("/api/DepotOnline/ImportGateIn")
    public List<String> importGateIn(@RequestBody List<GateInRequest> rows, Authentication auth) {
        rbacService.require(auth, "gateIn", "FULL");
        return gateInService.bulkImport(rows, auth);
    }

    @GetMapping("/api/DepotOnline/GetYardInventory")
    public List<GateInDto> getYardInventory(
            @RequestParam(required = false) String depotName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sizeCode,
            @RequestParam(required = false) String dmgCode,
            @RequestParam(required = false) Boolean doNotLift,
            @RequestParam(required = false) String search,
            Authentication auth
    ) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return gateInService.listYardInventory(depotName, status, sizeCode, dmgCode, doNotLift, search);
    }

    @GetMapping("/api/DepotOnline/GetAvailableContainers")
    public List<GateInDto> getAvailableContainers(
            @RequestParam(defaultValue = "true") boolean eligibleOnly,
            Authentication auth
    ) {
        rbacService.require(auth, "gateOut", "FULL", "VIEW");
        return gateInService.listAvailableContainersForGateOut(eligibleOnly);
    }

    @PatchMapping("/api/DepotOnline/ToggleDoNotLift/{id}")
    public GateInDto toggleDoNotLift(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body,
            Authentication auth
    ) {
        rbacService.require(auth, "inventory", "FULL");
        String reason = body != null ? body.get("reason") : null;
        String holdType = body != null ? body.get("holdType") : null;
        return gateInService.toggleDoNotLift(id, reason, holdType, auth);
    }

    @PatchMapping("/api/DepotOnline/UpdateYardSlot/{id}")
    public GateInDto updateYardSlot(@PathVariable Long id, @RequestBody YardSlotUpdateRequest req, Authentication auth) {
        rbacService.require(auth, "inventory", "FULL");
        return gateInService.updateYardSlot(id, req, auth);
    }
}
