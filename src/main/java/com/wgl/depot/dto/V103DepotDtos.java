package com.wgl.depot.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class V103DepotDtos {

    private V103DepotDtos() {}

    public record BookingRequest(
            Long bookingId,
            String bookingNumber,
            String containerLine,
            String customerName,
            String sizeTypeCode,
            String requiredGrade,
            Integer bookedQty,
            String bookingDate,
            String validTill,
            Long depotId,
            String depotName,
            String doReference,
            String stuffingPoint,
            String portOfDischarge,
            String outFor,
            String specialInstructions,
            String remarks,
            String status,
            String reason
    ) {}

    public record ReserveContainerRequest(
            Long bookingId,
            String bookingNumber,
            Long gateInId,
            String containerNumber,
            Integer expiryHours
    ) {}

    public record HoldApplyRequest(
            Long gateInId,
            String holdType,
            String reason,
            String releaseAuthority,
            String supportingDocName,
            String supportingDocData
    ) {}

    public record SurveyDamageItemRequest(
            String componentCode,
            String damageCode,
            String locationCode,
            String panelArea,
            String repairMethod,
            BigDecimal lengthVal,
            BigDecimal widthVal,
            Integer qty,
            String measureUnit,
            String severity,
            String responsibility,
            Boolean repairRequired,
            String remarks
    ) {}

    public record SurveySaveFullRequest(
            Long surveyId,
            Long gateInId,
            String containerNumber,
            String surveyorName,
            String surveyDate,
            String grade,
            String damageSeverity,
            Boolean cleaningRequired,
            Boolean structuralOk,
            String findings,
            String status,
            List<SurveyDamageItemRequest> damageItems
    ) {}

    public record InvoiceCancelRequest(
            String reason
    ) {}

    public record MultiPaymentRequest(
            String customerName,
            BigDecimal totalAmount,
            String paymentMethod,
            String referenceNo,
            String currency,
            String remarks,
            Boolean isAdvance,
            List<PaymentInvoiceAllocationItem> allocations
    ) {}

    public record PaymentInvoiceAllocationItem(
            Long invoiceId,
            BigDecimal amount
    ) {}

    public record ActionPermissionDto(
            Long actionPermId,
            Long roleId,
            String moduleKey,
            boolean canView,
            boolean canCreate,
            boolean canEdit,
            boolean canDeleteDraft,
            boolean canApprove,
            boolean canReject,
            boolean canCancel,
            boolean canExport,
            boolean canPrint,
            boolean canImport,
            boolean canReleaseHold,
            boolean canOverride,
            boolean canViewFinancial
    ) {}

    public record UserProfileExtendedDto(
            Long userId,
            String userCode,
            String userName,
            String email,
            String role,
            Long companyId,
            String companyName,
            Long depotId,
            String depotName,
            boolean allDepotsAccess,
            List<Long> assignedDepotIds,
            Map<String, String> permissions,
            Map<String, ActionPermissionDto> actionPermissions
    ) {}
}
