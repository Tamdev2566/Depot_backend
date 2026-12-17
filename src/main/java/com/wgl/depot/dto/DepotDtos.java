package com.wgl.depot.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class DepotDtos {
    private DepotDtos() {}

    public record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type") String tokenType,
            @JsonProperty("expires_in") long expiresIn,
            @JsonProperty("user_name") String userName,
            @JsonProperty("role") String role
    ) {}

    public record PasswordCheckRequest(
            @JsonProperty("user_code") @JsonAlias({"username", "email"}) String userCode,
            @JsonProperty("user_pass") @JsonAlias({"password"}) String userPass
    ) {}

    public record ChangePasswordRequest(
            @JsonAlias({"user_code", "email", "username"}) String userCode,
            @JsonAlias({"old_password", "oldPassword"}) String oldPassword,
            @JsonAlias({"new_password", "newPassword"}) String newPassword
    ) {}

    public record SaveUserRequest(
            Long userId,
            String userCode,
            String userName,
            String email,
            String password,
            String role,
            Long depotId,
            Boolean active
    ) {}

    public record UserDto(
            @JsonProperty("user_id") Long userId,
            @JsonProperty("user_code") String userCode,
            @JsonProperty("user_name") String userName,
            @JsonProperty("email") String email,
            @JsonProperty("role") String role,
            @JsonProperty("company_id") Long companyId,
            @JsonProperty("company_name") String companyName,
            @JsonProperty("depot_id") Long depotId,
            @JsonProperty("depot_name") String depotName,
            @JsonProperty("avatar") String avatar,
            @JsonProperty("is_active") boolean isActive,
            @JsonProperty("permissions") Map<String, String> permissions
    ) {}

    public record GeneralMasterRequest(
            @JsonProperty("GM_REFERENCE_CODE") @JsonAlias({"gm_reference_code", "gmReferenceCode"}) String gmReferenceCode
    ) {}

    public record GeneralMasterDto(
            @JsonProperty("gm_id") Long gmId,
            @JsonProperty("gm_reference_code") String gmReferenceCode,
            @JsonProperty("gm_code") String gmCode,
            @JsonProperty("gm_name") String gmName,
            @JsonProperty("gm_description") String gmDescription,
            @JsonProperty("sort_order") Integer sortOrder,
            @JsonProperty("is_active") boolean isActive
    ) {}

    public record GateInRequest(
            @JsonProperty("DGI_ID") @JsonAlias({"dgiId", "id"}) Long dgiId,
            @JsonProperty("DGI_DP_ID") @JsonAlias({"dpId", "depotId"}) Long dgiDpId,
            @JsonProperty("DGI_DEPOT_NAME") @JsonAlias({"depotName"}) String dgiDepotName,
            @JsonProperty("DGI_MOVE_ID") @JsonAlias({"moveId"}) Long dgiMoveId,
            @JsonProperty("DGI_MOVE_CODE") @JsonAlias({"moveCode"}) String dgiMoveCode,
            @JsonProperty("DGI_DATE") @JsonAlias({"gateInDate"}) String dgiDate,
            @JsonProperty("DGI_TIME") @JsonAlias({"gateInTime"}) String dgiTime,
            @JsonProperty("DGI_CON_NUMBER") @JsonAlias({"containerNumber"}) String dgiConNumber,
            @JsonProperty("DGI_CON_SIZE") @JsonAlias({"conSizeId"}) Long dgiConSize,
            @JsonProperty("DGI_CON_SIZE_CODE") @JsonAlias({"conSizeCode"}) String dgiConSizeCode,
            @JsonProperty("DGI_BKG_NUMBER") @JsonAlias({"blNumber", "bookingNumber"}) String dgiBkgNumber,
            @JsonProperty("DGI_DMG_STATUS") @JsonAlias({"dmgStatusId"}) Long dgiDmgStatus,
            @JsonProperty("DGI_DMG_STATUS_CODE") @JsonAlias({"dmgStatusCode"}) String dgiDmgStatusCode,
            @JsonProperty("DGI_DO_NOT_LIFT") @JsonAlias({"doNotLift"}) Object dgiDoNotLift,
            @JsonProperty("DGI_GROSS_WGT") @JsonAlias({"grossWgt"}) BigDecimal dgiGrossWgt,
            @JsonProperty("DGI_TARE_WGT") @JsonAlias({"tareWgt"}) BigDecimal dgiTareWgt,
            @JsonProperty("DGI_PAYLOAD") @JsonAlias({"payload"}) BigDecimal dgiPayload,
            @JsonProperty("DGI_GRADE") @JsonAlias({"grade"}) String dgiGrade,
            @JsonProperty("DGI_LINE_NAME") @JsonAlias({"lineName"}) String dgiLineName,
            @JsonProperty("DGI_CUSTOMER_NAME") @JsonAlias({"customerName"}) String dgiCustomerName,
            @JsonProperty("DGI_VEHICLE_NO") @JsonAlias({"vehicleNo", "truckNo"}) String dgiVehicleNo,
            @JsonProperty("DGI_DRIVER_NAME") @JsonAlias({"driverName"}) String dgiDriverName,
            @JsonProperty("DGI_TRANSPORTER") @JsonAlias({"transporter"}) String dgiTransporter,
            @JsonProperty("DGI_SEAL_NO") @JsonAlias({"sealNo"}) String dgiSealNo,
            @JsonProperty("DGI_YARD_SLOT") @JsonAlias({"yardSlot"}) String dgiYardSlot,
            @JsonProperty("DGI_STATUS") @JsonAlias({"status"}) String dgiStatus,
            @JsonProperty("DGI_REMARKS") @JsonAlias({"remarks"}) String dgiRemarks,
            @JsonProperty("DGI_CREATED_BY") @JsonAlias({"createdBy"}) Long dgiCreatedBy
    ) {}

    public record GateInDto(
            @JsonProperty("DGI_ID") Long dgiId,
            @JsonProperty("DGI_SERIAL_NO") String dgiSerialNo,
            @JsonProperty("DGI_EIR_NUMBER") String dgiEirNumber,
            @JsonProperty("DGI_DP_ID") Long dgiDpId,
            @JsonProperty("DGI_DEPOT_NAME") String dgiDepotName,
            @JsonProperty("DGI_DATE") String dgiDate,
            @JsonProperty("DGI_TIME") String dgiTime,
            @JsonProperty("DGI_CON_NUMBER") String dgiConNumber,
            @JsonProperty("DGI_CON_SIZE") Long dgiConSize,
            @JsonProperty("DGI_CON_SIZE_CODE") String dgiConSizeCode,
            @JsonProperty("DGI_MOVE_ID") Long dgiMoveId,
            @JsonProperty("DGI_MOVE_CODE") String dgiMoveCode,
            @JsonProperty("DGI_BKG_NUMBER") String dgiBkgNumber,
            @JsonProperty("DGI_DMG_STATUS") Long dgiDmgStatus,
            @JsonProperty("DGI_DMG_STATUS_CODE") String dgiDmgStatusCode,
            @JsonProperty("DGI_DO_NOT_LIFT") int dgiDoNotLift,
            @JsonProperty("DGI_GROSS_WGT") BigDecimal dgiGrossWgt,
            @JsonProperty("DGI_TARE_WGT") BigDecimal dgiTareWgt,
            @JsonProperty("DGI_PAYLOAD") BigDecimal dgiPayload,
            @JsonProperty("DGI_GRADE") String dgiGrade,
            @JsonProperty("DGI_LINE_NAME") String dgiLineName,
            @JsonProperty("DGI_CUSTOMER_NAME") String dgiCustomerName,
            @JsonProperty("DGI_VEHICLE_NO") String dgiVehicleNo,
            @JsonProperty("DGI_DRIVER_NAME") String dgiDriverName,
            @JsonProperty("DGI_TRANSPORTER") String dgiTransporter,
            @JsonProperty("DGI_SEAL_NO") String dgiSealNo,
            @JsonProperty("DGI_YARD_SLOT") String dgiYardSlot,
            @JsonProperty("DGI_STATUS") String dgiStatus,
            @JsonProperty("DGI_REMARKS") String dgiRemarks,
            @JsonProperty("DGI_CREATED_BY") Long dgiCreatedBy,
            @JsonProperty("DGI_CREATED_BY_NAME") String dgiCreatedByName,
            @JsonProperty("dwell_days") long dwellDays
    ) {}

    public record YardSlotUpdateRequest(
            String yardSlot,
            String grade,
            String status,
            Boolean doNotLift,
            String remarks
    ) {}

    public record EstimationItemRequest(
            Long itemId,
            String com,
            String rpr,
            String loc,
            String dmg,
            BigDecimal lng,
            BigDecimal wdh,
            Integer qty,
            BigDecimal mhr,
            BigDecimal lct,
            BigDecimal mct,
            BigDecimal tot,
            String rp,
            String remarks
    ) {}

    public record EstimationSaveRequest(
            Long estId,
            Long gateInId,
            String containerNumber,
            String containerStatus,
            String workflowStatus,
            String remarks,
            List<EstimationItemRequest> items
    ) {}

    public record GateOutRequest(
            Long gateInId,
            String doNumber,
            String bookingNumber,
            String containerLine,
            String party,
            String doValidTill,
            String stuffingPoint,
            String portOfDischarge,
            String outFor,
            Long sizeTypeId,
            String sizeTypeCode,
            Integer qty,
            String containerNumber,
            String sealNumber,
            String containerType,
            String truckNumber,
            String driverName,
            String transporter,
            Long depotId,
            String depotName,
            String gateOutTime,
            String checkedBy,
            String remarks
    ) {}

    public record GateOutDto(
            @JsonProperty("DGO_ID") Long dgoId,
            @JsonProperty("GATE_IN_ID") Long gateInId,
            @JsonProperty("DGO_DO_NUMBER") String dgoDoNumber,
            @JsonProperty("DGO_EIR_NUMBER") String dgoEirNumber,
            @JsonProperty("DGO_BOOKING_NUMBER") String dgoBookingNumber,
            @JsonProperty("DGO_CONTAINER_LINE") String dgoContainerLine,
            @JsonProperty("DGO_PARTY") String dgoParty,
            @JsonProperty("DGO_DO_VALID_TILL") String dgoDoValidTill,
            @JsonProperty("DGO_STUFFING_POINT") String dgoStuffingPoint,
            @JsonProperty("DGO_PORT_OF_DISCHARGE") String dgoPortOfDischarge,
            @JsonProperty("DGO_OUT_FOR") String dgoOutFor,
            @JsonProperty("DGO_SIZE_TYPE_CODE") String dgoSizeTypeCode,
            @JsonProperty("DGO_QTY") Integer dgoQty,
            @JsonProperty("DGO_CONTAINER_NUMBER") String dgoContainerNumber,
            @JsonProperty("DGO_SEAL_NUMBER") String dgoSealNumber,
            @JsonProperty("DGO_CONTAINER_TYPE") String dgoContainerType,
            @JsonProperty("DGO_TRUCK_NUMBER") String dgoTruckNumber,
            @JsonProperty("DGO_DRIVER_NAME") String dgoDriverName,
            @JsonProperty("DGO_TRANSPORTER") String dgoTransporter,
            @JsonProperty("DGO_DEPOT_NAME") String dgoDepotName,
            @JsonProperty("DGO_OUT_DATE_TIME") String dgoOutDateTime,
            @JsonProperty("DGO_CHECKED_BY") String dgoCheckedBy,
            @JsonProperty("DGO_REMARKS") String dgoRemarks,
            // Display aliases matching GateOutRender.jsx columns
            @JsonProperty("DGI_DATE") String dgiDate,
            @JsonProperty("DGI_CON_NUMBER") String dgiConNumber,
            @JsonProperty("DGI_BKG_NUMBER") String dgiBkgNumber,
            @JsonProperty("DGI_CON_SIZE_CODE") String dgiConSizeCode,
            @JsonProperty("DGI_DMG_STATUS_CODE") String dgiDmgStatusCode
    ) {}

    public record InvoiceChargeRequest(
            String chargeCode,
            String description,
            BigDecimal qty,
            BigDecimal rate,
            String currency,
            BigDecimal amount
    ) {}

    public record InvoiceRequest(
            Long invoiceId,
            String invoiceNo,
            String mode,
            Long depotId,
            String depotName,
            String date,
            String time,
            String bookingNo,
            Long customerId,
            String customer,
            String accountId,
            String creditTerm,
            String taxId,
            String reference,
            String containerNo,
            String isoCode,
            String size,
            String containerStatus,
            String sealNo,
            String truckNo,
            String transporter,
            String condition,
            BigDecimal taxRate,
            String status,
            String remarks,
            List<InvoiceChargeRequest> charges
    ) {}

    public record MovementReportDto(
            Long id,
            String depotName,
            String gateType,
            String truckNumber,
            String containerNumber,
            String isoType,
            String driverName,
            String date,
            String time,
            String eirNumber,
            String status,
            String sealNumber,
            String bookingNumber,
            String lineName,
            String partyName,
            String remarks
    ) {}

    public record DashboardSummaryDto(
            long totalHandled,
            long gateInCount,
            long gateOutCount,
            long todayGateIn,
            long todayGateOut,
            long inYardCount,
            long availableContainersCount,
            long pendingSurveyCount,
            long pendingApprovalCount,
            long underRepairCount,
            long readyForDeliveryCount,
            long holdContainersCount,
            long bookingPendingCount,
            double totalTeu,
            long yardCapacity,
            int utilizationPercent,
            long pendingEstimationsCount,
            long doNotLiftCount,
            BigDecimal totalInvoiceRevenue,
            BigDecimal todayRevenue,
            BigDecimal outstandingAmount,
            List<Map<String, Object>> dailyVolumes,
            List<Map<String, Object>> recentMovements,
            List<Map<String, Object>> utilizationBySize,
            List<Map<String, Object>> depotOccupancy,
            List<Map<String, Object>> shippingLineStock,
            List<Map<String, Object>> containerAgeing
    ) {}
}
