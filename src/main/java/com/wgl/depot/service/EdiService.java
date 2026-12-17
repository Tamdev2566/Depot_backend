package com.wgl.depot.service;

import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class EdiService {

    private static final DateTimeFormatter EDI_DT = DateTimeFormatter.ofPattern("yyMMdd:HHmm");
    private static final DateTimeFormatter EDI_FULL = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final EdiPartnerConfigRepository configRepo;
    private final EdiTransactionRepository txRepo;
    private final DepotGateInRepository gateInRepo;
    private final DepotEstimationRepository estRepo;
    private final DepotMovementLogRepository moveRepo;
    private final SystemSettingRepository settingRepo;
    private final AuditLogService auditLogService;

    public EdiService(
            EdiPartnerConfigRepository configRepo,
            EdiTransactionRepository txRepo,
            DepotGateInRepository gateInRepo,
            DepotEstimationRepository estRepo,
            DepotMovementLogRepository moveRepo,
            SystemSettingRepository settingRepo,
            AuditLogService auditLogService
    ) {
        this.configRepo = configRepo;
        this.txRepo = txRepo;
        this.gateInRepo = gateInRepo;
        this.estRepo = estRepo;
        this.moveRepo = moveRepo;
        this.settingRepo = settingRepo;
        this.auditLogService = auditLogService;
    }

    public List<EdiPartnerConfig> listConfigs() {
        return configRepo.findAllByOrderByShippingLineAscMessageTypeAsc();
    }

    @Transactional
    public EdiPartnerConfig saveConfig(EdiPartnerConfig req, Authentication auth) {
        if (req.getShippingLine() == null || req.getShippingLine().isBlank()) throw new IllegalArgumentException("Shipping line is required");
        if (req.getMessageType() == null || req.getMessageType().isBlank()) throw new IllegalArgumentException("Message type is required");
        if (req.getSenderId() == null || req.getSenderId().isBlank() || req.getReceiverId() == null || req.getReceiverId().isBlank()) {
            throw new IllegalArgumentException("Sender ID and Receiver ID are required");
        }

        EdiPartnerConfig cfg = req.getConfigId() != null
                ? configRepo.findById(req.getConfigId()).orElse(new EdiPartnerConfig())
                : configRepo.findFirstByShippingLineIgnoreCaseAndMessageTypeIgnoreCase(req.getShippingLine(), req.getMessageType())
                .orElse(new EdiPartnerConfig());
        cfg.setShippingLine(req.getShippingLine().trim().toUpperCase());
        cfg.setMessageType(req.getMessageType().trim().toUpperCase());
        cfg.setSenderId(req.getSenderId().trim().toUpperCase());
        cfg.setReceiverId(req.getReceiverId().trim().toUpperCase());
        cfg.setEndpointUrl(req.getEndpointUrl());
        cfg.setTestMode(req.isTestMode());
        cfg.setTransmissionEnabled(req.isTransmissionEnabled());
        cfg.setActive(req.isActive());

        EdiPartnerConfig saved = configRepo.save(cfg);
        auditLogService.log(auth, "EDI", "SAVE_CONFIG", "EdiPartnerConfig", saved.getShippingLine() + "/" + saved.getMessageType(),
                "Updated EDI config (" + saved.getSenderId() + " -> " + saved.getReceiverId() + ")");
        return saved;
    }

    public List<EdiTransaction> listTransactions() {
        return txRepo.findAllByOrderByEdiIdDesc();
    }

    @Transactional
    public EdiTransaction generateEdi(String messageType, String shippingLine, Long gateInId, boolean forceDuplicate, Authentication auth) {
        String msgType = messageType != null ? messageType.trim().toUpperCase() : "CODECO";
        String line = shippingLine != null && !shippingLine.isBlank() ? shippingLine.trim().toUpperCase() : "HUB&LINKS";
        EdiPartnerConfig cfg = configRepo.findFirstByShippingLineIgnoreCaseAndMessageTypeIgnoreCase(line, msgType)
                .orElseGet(() -> {
                    EdiPartnerConfig fallback = new EdiPartnerConfig();
                    fallback.setShippingLine(line);
                    fallback.setMessageType(msgType);
                    fallback.setSenderId("TSNDEPOT");
                    fallback.setReceiverId(line.replace("&", ""));
                    fallback.setTestMode(true);
                    fallback.setTransmissionEnabled(false);
                    return fallback;
                });

        String ref = msgType + "-" + System.currentTimeMillis();
        String nowEdi = LocalDateTime.now().format(EDI_DT);
        String nowFull = LocalDateTime.now().format(EDI_FULL);
        StringBuilder sb = new StringBuilder();
        String conNo = null;

        if ("DESTIM".equals(msgType)) {
            if (gateInId == null) throw new IllegalArgumentException("Gate-In container is required for DESTIM damage estimate EDI");
            DepotEstimation est = estRepo.findFirstByGateInIdOrderByEstIdDesc(gateInId)
                    .orElseThrow(() -> new EntityNotFoundException("No M&R estimation found for selected container"));
            conNo = est.getContainerNumber();
            preventDuplicate(msgType, conNo, gateInId, forceDuplicate);

            sb.append("UNB+UNOA:2+").append(cfg.getSenderId()).append("+").append(cfg.getReceiverId()).append("+").append(nowEdi).append("+").append(ref).append("'\n");
            sb.append("UNH+1+DESTIM:D:95B:UN'\n");
            sb.append("BGM+34+").append(est.getEstimateNo()).append("+9'\n");
            sb.append("EQD+CN+").append(conNo).append("+").append(est.getSizeType()).append("'\n");
            sb.append("MOA+9:").append(est.getTotalAmount()).append("'\n");
            int idx = 1;
            for (DepotEstimationItem item : est.getItems()) {
                sb.append("LIN+").append(idx++).append("++").append(item.getCom()).append(":").append(item.getRpr()).append(":").append(item.getLoc()).append(":").append(item.getDmg()).append("'\n");
                sb.append("MOA+125:").append(item.getTot()).append("'\n");
            }
            sb.append("UNT+").append(5 + est.getItems().size() * 2).append("+1'\n");
            sb.append("UNZ+1+").append(ref).append("'");
        } else if ("COEDOR".equals(msgType)) {
            List<DepotGateIn> stock = gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                    .filter(g -> line.equalsIgnoreCase(g.getDgiLineName()) || "ALL".equalsIgnoreCase(line))
                    .toList();
            sb.append("UNB+UNOA:2+").append(cfg.getSenderId()).append("+").append(cfg.getReceiverId()).append("+").append(nowEdi).append("+").append(ref).append("'\n");
            sb.append("UNH+1+COEDOR:D:00B:UN'\n");
            sb.append("BGM+36+").append(ref).append("+9'\n");
            for (DepotGateIn g : stock) {
                sb.append("EQD+CN+").append(g.getDgiConNumber()).append("+").append(g.getDgiConSizeCode()).append("++5'\n");
                sb.append("LOC+165+INMAA'\nDTM+7:").append(nowFull).append(":203'\n");
            }
            sb.append("UNT+").append(3 + stock.size() * 3).append("+1'\n");
            sb.append("UNZ+1+").append(ref).append("'");
        } else {
            // CODECO
            if (gateInId != null) {
                DepotGateIn g = gateInRepo.findById(gateInId).orElseThrow(() -> new EntityNotFoundException("Container not found"));
                conNo = g.getDgiConNumber();
                preventDuplicate(msgType, conNo, gateInId, forceDuplicate);
                sb.append("UNB+UNOA:2+").append(cfg.getSenderId()).append("+").append(cfg.getReceiverId()).append("+").append(nowEdi).append("+").append(ref).append("'\n");
                sb.append("UNH+1+CODECO:D:95B:UN'\n");
                sb.append("BGM+34+").append(g.getDgiEirNumber()).append("+9'\n");
                sb.append("EQD+CN+").append(conNo).append("+").append(g.getDgiConSizeCode()).append("+5'\n");
                sb.append("DTM+7:").append(nowFull).append(":203'\n");
                sb.append("LOC+165+INMAA'\n");
                sb.append("UNT+6+1'\nUNZ+1+").append(ref).append("'");
            } else {
                List<DepotMovementLog> moves = moveRepo.findAll().stream()
                        .filter(m -> line.equalsIgnoreCase(m.getLineName()))
                        .limit(20)
                        .toList();
                sb.append("UNB+UNOA:2+").append(cfg.getSenderId()).append("+").append(cfg.getReceiverId()).append("+").append(nowEdi).append("+").append(ref).append("'\n");
                sb.append("UNH+1+CODECO:D:95B:UN'\n");
                sb.append("BGM+34+").append(ref).append("+9'\n");
                for (DepotMovementLog m : moves) {
                    String fn = "In".equalsIgnoreCase(m.getGateType()) ? "34" : "36";
                    sb.append("EQD+CN+").append(m.getContainerNumber()).append("+").append(m.getIsoType()).append("++").append(fn).append("'\n");
                    sb.append("RFF+BM:").append(m.getEirNumber()).append("'\n");
                }
                sb.append("UNT+").append(3 + moves.size() * 2).append("+1'\nUNZ+1+").append(ref).append("'");
            }
        }

        EdiTransaction tx = new EdiTransaction();
        tx.setMessageRefNo(ref);
        tx.setMessageType(msgType);
        tx.setShippingLine(line);
        tx.setSenderId(cfg.getSenderId());
        tx.setReceiverId(cfg.getReceiverId());
        tx.setContainerNumber(conNo);
        tx.setGateInId(gateInId);
        tx.setPayloadText(sb.toString());
        tx.setTestMode(cfg.isTestMode());
        tx.setStatus("VALIDATED");
        tx.setCreatedBy(auth != null ? auth.getName() : "System");
        EdiTransaction saved = txRepo.save(tx);

        auditLogService.log(auth, "EDI", "GENERATE_EDI", "EdiTransaction", saved.getMessageRefNo(),
                "Generated " + msgType + " EDI message " + saved.getMessageRefNo());
        return saved;
    }

    @Transactional
    public EdiTransaction dispatchOrRetry(Long ediId, Authentication auth) {
        EdiTransaction tx = txRepo.findById(ediId).orElseThrow(() -> new EntityNotFoundException("EDI transaction not found"));
        boolean globalEnabled = settingRepo.findById("edi.external_transmission_enabled")
                .map(s -> "true".equalsIgnoreCase(s.getSettingValue())).orElse(false);

        EdiPartnerConfig cfg = configRepo.findFirstByShippingLineIgnoreCaseAndMessageTypeIgnoreCase(tx.getShippingLine(), tx.getMessageType())
                .orElse(null);

        if (tx.isTestMode() || (cfg != null && cfg.isTestMode())) {
            tx.setStatus("TEST_SIMULATED");
            tx.setAckRef("TEST-ACK-" + System.currentTimeMillis() % 100000);
            tx.setSentAt(LocalDateTime.now());
            tx.setErrorMessage(null);
        } else if (!globalEnabled || cfg == null || !cfg.isTransmissionEnabled()) {
            tx.setStatus("FAILED");
            tx.setRetryCount((tx.getRetryCount() != null ? tx.getRetryCount() : 0) + 1);
            tx.setErrorMessage("External EDI dispatch is disabled until partner endpoint authorization is enabled");
        } else {
            tx.setStatus("SENT");
            tx.setAckRef("APERAK-" + System.currentTimeMillis() % 100000);
            tx.setSentAt(LocalDateTime.now());
            tx.setErrorMessage(null);
        }
        EdiTransaction saved = txRepo.save(tx);
        auditLogService.log(auth, "EDI", "DISPATCH_EDI", "EdiTransaction", saved.getMessageRefNo(),
                "Dispatched EDI " + saved.getMessageRefNo() + " -> " + saved.getStatus());
        return saved;
    }

    private void preventDuplicate(String msgType, String conNo, Long gateInId, boolean forceDuplicate) {
        if (forceDuplicate || conNo == null || gateInId == null) return;
        boolean dup = txRepo.existsByMessageTypeIgnoreCaseAndContainerNumberIgnoreCaseAndGateInIdAndStatusIn(
                msgType, conNo, gateInId, List.of("VALIDATED", "SENT", "ACK_RECEIVED", "TEST_SIMULATED"));
        if (dup) {
            throw new IllegalStateException("Duplicate " + msgType + " EDI already exists for " + conNo + " (enable forceDuplicate only if retransmission is required)");
        }
    }
}
