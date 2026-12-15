package com.huake.erp.fms.vo.resp;

import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

/**
 * 差旅报销单打印-审批人信息
 * <p>
 * 与 {@link com.huake.erp.hr.vo.resp.HrEmployeeRelationApprovePrintVo} 结构保持一致，
 * 供 {@code ApprovePrintUtil#buildApproveList} 反射赋值（每行 3 个审批人）。
 *
 * @author 苗朝府
 * @since 2026-10-13
 */
@Getter
@Setter
public class FmsTravelExpenseApprovePrintVo {

    /**
     * 第一个审批人签名
     */
    private String signature1;

    /**
     * 第一个审批人节点名称
     */
    private String displayName1 = StringUtils.EMPTY;

    /**
     * 第二个审批人签名
     */
    private String signature2;

    /**
     * 第二个审批人节点名称
     */
    private String displayName2 = StringUtils.EMPTY;

    /**
     * 第三个审批人签名
     */
    private String signature3;

    /**
     * 第三个审批人节点名称
     */
    private String displayName3 = StringUtils.EMPTY;

}
