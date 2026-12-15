package com.huake.erp.wms.vo.req;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * WMS 实际入库仓位批次查询参数。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Getter
@Setter
public class WmsActualReceiptPositionQueryReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 组织 ID。 */
    private Long orgId;

    /** 实际执行入库单据类型。 */
    private Integer executionBillType;

    /** 实际执行入库单据 ID。 */
    private Long executionBillId;

    /** 实际执行入库单据编号。 */
    private String executionBillCode;

    /** 实际执行入库单据制单人 ID。 */
    private Long executionBillCreatorId;

    /**
     * WMS 入库来源单据类型；调拨入库等未设置执行单据身份的业务使用。
     */
    private Integer inboundBillType;

    /**
     * WMS 入库来源单据 ID。
     */
    private Long inboundBillId;

    /**
     * WMS 入库来源单据编号。
     */
    private String inboundBillCode;

    /**
     * WMS 入库来源单据制单人 ID。
     */
    private Long inboundBillCreatorId;

    /** 待查询产品行。 */
    private List<WmsActualReceiptProductLineReqVo> productLines;

    /**
     * 创建单据级实际入库查询参数。
     */
    public static WmsActualReceiptPositionQueryReqVo of(Long orgId, Integer executionBillType,
                                                        Long executionBillId, String executionBillCode,
                                                        Long executionBillCreatorId,
                                                        List<WmsActualReceiptProductLineReqVo> productLines) {
        WmsActualReceiptPositionQueryReqVo command = new WmsActualReceiptPositionQueryReqVo();
        command.setOrgId(orgId);
        command.setExecutionBillType(executionBillType);
        command.setExecutionBillId(executionBillId);
        command.setExecutionBillCode(executionBillCode);
        command.setExecutionBillCreatorId(executionBillCreatorId);
        command.setProductLines(productLines);
        return command;
    }

    /**
     * 创建按 WMS 入库来源单据查询的参数。
     */
    public static WmsActualReceiptPositionQueryReqVo ofInbound(Long orgId, Integer inboundBillType,
                                                               Long inboundBillId, String inboundBillCode,
                                                               Long inboundBillCreatorId,
                                                               List<WmsActualReceiptProductLineReqVo> productLines) {
        WmsActualReceiptPositionQueryReqVo command = new WmsActualReceiptPositionQueryReqVo();
        command.setOrgId(orgId);
        command.setInboundBillType(inboundBillType);
        command.setInboundBillId(inboundBillId);
        command.setInboundBillCode(inboundBillCode);
        command.setInboundBillCreatorId(inboundBillCreatorId);
        command.setProductLines(productLines);
        return command;
    }
}
