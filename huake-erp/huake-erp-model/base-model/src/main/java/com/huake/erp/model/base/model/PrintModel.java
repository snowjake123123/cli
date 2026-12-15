package com.huake.erp.model.base.model;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-08-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PrintModel extends BaseModel implements Serializable {
    @Serial
    private static final long serialVersionUID = 5907209993867649094L;

    /**
     * 公司ID
     */
    private Long printOrgId;
    /**
     * 用户ID/制单人ID
     */
    private Long printUserId;
    /**
     * 销售制单人ID
     */
    private Long printSaleUserId;
    /**
     * 客户ID
     */
    private Long printCustomerId;
    /**
     * 联系人ID
     */
    private Long printCustomerContactId;
    /**
     * 审核状态
     */
    private Integer orderFlowStatus;
    /**
     * 是否开启了审批流
     */
    private Boolean isEnableApproval;

    /**
     * 英航账户id
     */
    private Long accountId;

    /**
     * 出运计划单id（运输方案使用）
     */
    private Long invoiceId;

    /**
     * 单据id
     */
    private Long formId;

    /**
     * 打印pdf时是否包含图片
     */
    private Boolean pdfContainsImagesFlag;

    /**
     * 是否横向打印PDF（true=横向，false/null=竖向）
     */
    private Boolean landscapeMode;

    /**
     * 是否按业务行号合并Excel单元格（true=保留业务行号并合并，false/null=使用自增行号）
     */
    private Boolean lineNumMergeFlag;
}
