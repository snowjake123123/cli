package com.huake.erp.business.service.wms.common;

import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.wms.api.dto.AllocationCancelItemDto;
import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.InventorySkuSnapshotItemDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckReqDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.ReservationReleaseItemDto;
import com.huake.erp.wms.api.dto.ReservationReleaseReqDto;
import com.huake.erp.wms.api.dto.ReserveAndAllocateItemDto;
import com.huake.erp.wms.api.dto.ReserveAndAllocateReqDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * 生产、委外辅料的 WMS 占用、分配及逆向请求组装。
 *
 * <p>只负责把占用单据与产品行转换为冻结远程请求，发送与重试由
 * {@link MaterialReservationSagaService} 登记的派发组执行。</p>
 *
 * @author 杨海生
 * @since 2026-08-12
 */
@Component
public class MaterialReservationRemoteSupport {

    private static final int STANDARD_WAREHOUSE_TYPE = WarehouseTypeEnum.STANDARD.getValue();
    private static final int CANCEL_REASON_CODE = 1;
    private static final int RELEASE_REASON_CODE = 1;

    /**
     * 组装占用并分配请求（动作 24，按来源行目标量占用并自动分配）。
     *
     * @param bill 占用单据身份
     * @param lines 占用产品行
     * @param skuSnapshotItems 首次库存操作携带的 SKU 快照
     * @param operationId 稳定操作号
     * @param effectiveAt 事件冻结的库存生效时间
     * @return 完整 WMS 请求
     */
    public WarehouseOperationReqDto<ReserveAndAllocateReqDto> buildReserveAndAllocateRequest(
            MaterialReservationBill bill, List<MaterialReservationLine> lines,
            List<InventorySkuSnapshotItemDto> skuSnapshotItems,
            String operationId, LocalDateTime effectiveAt) {
        ReserveAndAllocateReqDto data = new ReserveAndAllocateReqDto();
        data.setSourceBill(sourceBill(bill));
        // 生产/委外辅料占用分配的源头单据即生产/委外订单，与来源业务单据同一身份，直接复用
        data.setOriginSourceBill(originSourceBill(bill));
        data.setSkuSnapshotItems(skuSnapshotItems);
        data.setItems(lines.stream().map(this::reserveItem).toList());
        return operation(operationId, bill.orgId(), effectiveAt, data);
    }

    /**
     * 组装取消未拣货分配请求（动作 6，驳回或取消提交时执行）。
     *
     * @param bill 占用单据身份
     * @param lines 占用产品行
     * @param operationId 稳定操作号
     * @param effectiveAt 事件冻结的库存生效时间
     * @return 完整 WMS 请求
     */
    public WarehouseOperationReqDto<AllocationCancelReqDto> buildAllocationCancelRequest(
            MaterialReservationBill bill, List<MaterialReservationLine> lines,
            String operationId, LocalDateTime effectiveAt) {
        AllocationCancelReqDto data = new AllocationCancelReqDto();
        data.setReservationBill(reservationBill(bill));
        data.setCancelReasonCode(CANCEL_REASON_CODE);
        data.setCancelItems(lines.stream().map(this::cancelItem).toList());
        return operation(operationId, bill.orgId(), effectiveAt, data);
    }

    /**
     * 组装释放占用请求（动作 1，取消分配成功后执行）。
     *
     * @param bill 占用单据身份
     * @param lines 占用产品行
     * @param operationId 稳定操作号
     * @param effectiveAt 事件冻结的库存生效时间
     * @return 完整 WMS 请求
     */
    public WarehouseOperationReqDto<ReservationReleaseReqDto> buildReservationReleaseRequest(
            MaterialReservationBill bill, List<MaterialReservationLine> lines,
            String operationId, LocalDateTime effectiveAt) {
        ReservationReleaseReqDto data = new ReservationReleaseReqDto();
        data.setReservationBill(reservationBill(bill));
        data.setReleaseReasonCode(RELEASE_REASON_CODE);
        data.setReleaseItems(lines.stream().map(this::releaseItem).toList());
        return operation(operationId, bill.orgId(), effectiveAt, data);
    }

    /**
     * 组装可占用量预检请求（提交事务内同步校验）。
     *
     * <p>行口径与 {@link #reserveItem(MaterialReservationLine)} 的动作 24 占用报文保持
     * 一致（标准仓、库存备货、行级目标占用量、占用单据行 ID），WMS 按占用业务键匹配
     * 本单当前已占量并在校验时自动扣除，驳回重提不会被自身存量占用误判为不足。</p>
     *
     * @param bill 占用单据身份
     * @param lines 占用产品行
     * @param skuSnapshotItems 首次库存操作携带的 SKU 快照
     * @return 可占用量预检请求
     */
    public ReservableQuantityCheckReqDto buildReservableQuantityCheckRequest(
            MaterialReservationBill bill, List<MaterialReservationLine> lines,
            List<InventorySkuSnapshotItemDto> skuSnapshotItems) {
        ReservableQuantityCheckReqDto request = new ReservableQuantityCheckReqDto();
        request.setOrgId(bill.orgId());
        request.setSkuSnapshotItems(skuSnapshotItems);
        request.setItems(lines.stream().map(line -> reservableCheckItem(bill, line)).toList());
        return request;
    }

    /**
     * 组装可占用量预检请求行，字段镜像动作 24 占用报文行。
     *
     * @param bill 占用单据身份
     * @param line 占用产品行
     * @return 预检请求行
     */
    private ReservableQuantityCheckItemDto reservableCheckItem(MaterialReservationBill bill,
                                                               MaterialReservationLine line) {
        ReservableQuantityCheckItemDto item = new ReservableQuantityCheckItemDto();
        item.setRequestKey(String.valueOf(line.lineId()));
        item.setReservationBill(reservationBill(bill));
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(line.lineId());
        product.setLineKey(String.valueOf(line.lineId()));
        item.setReservationBillProduct(product);
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setWarehouseType(STANDARD_WAREHOUSE_TYPE);
        item.setStockUpType(BizPdStockUpEnum.REPERTORY.getStockUp());
        item.setTargetReservationQuantity(line.quantity());
        return item;
    }

    private ReserveAndAllocateItemDto reserveItem(MaterialReservationLine line) {
        ReserveAndAllocateItemDto item = new ReserveAndAllocateItemDto();
        SourceBillProductInfoDto product = new SourceBillProductInfoDto();
        product.setSourceBillPdId(line.lineId());
        product.setLineKey(String.valueOf(line.lineId()));
        item.setSourceBillProduct(product);
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setStockUpType(BizPdStockUpEnum.REPERTORY.getStockUp());
        item.setWarehouseType(STANDARD_WAREHOUSE_TYPE);
        item.setTargetReservationQuantity(line.quantity());
        item.setTargetAllocationQuantity(line.quantity());
        return item;
    }

    private AllocationCancelItemDto cancelItem(MaterialReservationLine line) {
        AllocationCancelItemDto item = new AllocationCancelItemDto();
        applyReservationProduct(item, line);
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setStockUpType(BizPdStockUpEnum.REPERTORY.getStockUp());
        item.setCancelQuantity(line.quantity());
        return item;
    }

    private ReservationReleaseItemDto releaseItem(MaterialReservationLine line) {
        ReservationReleaseItemDto item = new ReservationReleaseItemDto();
        applyReservationProduct(item, line);
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setWarehouseType(STANDARD_WAREHOUSE_TYPE);
        item.setStockUpType(BizPdStockUpEnum.REPERTORY.getStockUp());
        item.setReleaseQuantity(line.quantity());
        return item;
    }

    private void applyReservationProduct(Object target, MaterialReservationLine line) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(line.lineId());
        product.setLineKey(String.valueOf(line.lineId()));
        if (target instanceof AllocationCancelItemDto item) {
            item.setReservationBillProduct(product);
        } else if (target instanceof ReservationReleaseItemDto item) {
            item.setReservationBillProduct(product);
        }
    }

    private BusinessBillInfoDto sourceBill(MaterialReservationBill bill) {
        BusinessBillInfoDto result = new BusinessBillInfoDto();
        result.setBusinessBillType(bill.billType());
        result.setBusinessBillId(bill.billId());
        result.setBusinessBillCode(bill.billCode());
        result.setBusinessBillCreatorId(bill.creatorId());
        return result;
    }

    /**
     * 生产/委外辅料占用链路的源头单据身份：占用族流水（占用、分配、释放、取消分配）
     * 源头固定为占用单据自身（生产/委外订单），缺省复用来源单据身份，显式携带避免
     * WMS 按业务单据兜底时继承到在途等历史流水的销售订单源头。
     *
     * @param bill 占用单据身份（生产/委外订单）
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(MaterialReservationBill bill) {
        if (bill == null) {
            return null;
        }
        if (bill.originSourceBill() != null) {
            return bill.originSourceBill();
        }
        OriginSourceBillInfoDto origin = new OriginSourceBillInfoDto();
        origin.setOriginSourceBillType(bill.billType());
        origin.setOriginSourceBillId(bill.billId());
        origin.setOriginSourceBillCode(bill.billCode());
        origin.setOriginSourceBillCreatorId(bill.creatorId());
        return origin;
    }

    private ReservationBillInfoDto reservationBill(MaterialReservationBill bill) {
        ReservationBillInfoDto result = new ReservationBillInfoDto();
        result.setReservationBillType(bill.billType());
        result.setReservationBillId(bill.billId());
        result.setReservationBillCode(bill.billCode());
        result.setReservationBillCreatorId(bill.creatorId());
        // 占用族流水的源头单据随占用单据身份统一透传，源头恒为生产/委外订单自身
        result.setOriginSourceBill(originSourceBill(bill));
        return result;
    }

    private <T> WarehouseOperationReqDto<T> operation(String operationId, Long orgId,
                                                      LocalDateTime effectiveAt, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }

    /**
     * 物料预约来源单据。
     *
     * @param orgId 业务组织 ID
     * @param billType 来源单据类型
     * @param billId 来源单据 ID
     * @param billCode 来源单据编号
     * @param creatorId 来源单据制单人 ID
     * @param eventTime 提交或驳回事件的冻结时间
     * @param originSourceBill 源头单据身份；为 null 时由本支持类按占用单据自身补齐
     * @author 杨海生
     * @since 2026-08-12
     */
    public record MaterialReservationBill(Long orgId, Integer billType, Long billId, String billCode, Long creatorId,
                                           LocalDateTime eventTime, OriginSourceBillInfoDto originSourceBill) {

        /**
         * 兼容无源头覆盖身份的占用单据身份（源头复用来源单据自身）。
         *
         * @param orgId 业务组织 ID
         * @param billType 来源单据类型
         * @param billId 来源单据 ID
         * @param billCode 来源单据编号
         * @param creatorId 来源单据制单人 ID
         * @param eventTime 提交或驳回事件的冻结时间
         */
        public MaterialReservationBill(Long orgId, Integer billType, Long billId, String billCode, Long creatorId,
                                       LocalDateTime eventTime) {
            this(orgId, billType, billId, billCode, creatorId, eventTime, null);
        }
    }

    /**
     * 单据业务时间转事件冻结时间（系统时区）；为空时返回 null，由登记服务统一拒绝。
     *
     * @param time 单据业务时间（提交/驳回事务内写入的更新时间）
     * @return 事件冻结时间
     */
    public static LocalDateTime eventTime(Date time) {
        return time == null ? null : LocalDateTime.ofInstant(time.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 物料预约产品行。
     *
     * @param lineId 来源单据产品行 ID
     * @param pdId ERP 产品 ID
     * @param skuPdId ERP SKU 产品 ID
     * @param quantity 目标占用数量
     * @author 杨海生
     * @since 2026-08-12
     */
    public record MaterialReservationLine(Long lineId, Long pdId, Long skuPdId, BigDecimal quantity) {
    }
}
