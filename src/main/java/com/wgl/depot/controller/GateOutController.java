package com.wgl.depot.controller;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.service.GateOutService;
import com.wgl.depot.service.RbacService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class GateOutController {

    private final GateOutService gateOutService;
    private final RbacService rbacService;

    public GateOutController(GateOutService gateOutService, RbacService rbacService) {
        this.gateOutService = gateOutService;
        this.rbacService = rbacService;
    }

    @RequestMapping(value = "/api/DepotOnline/GetGateOutList", method = {RequestMethod.GET, RequestMethod.POST})
    public List<GateOutDto> listGateOut(Authentication auth) {
        rbacService.require(auth, "gateOut", "FULL", "VIEW");
        return gateOutService.listGateOut();
    }

    @PostMapping("/api/DepotOnline/PostGateOut")
    public GateOutDto postGateOut(@RequestBody GateOutRequest req, Authentication auth) {
        rbacService.require(auth, "gateOut", "FULL");
        return gateOutService.postGateOut(req, auth);
    }
}
