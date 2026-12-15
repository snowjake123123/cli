package com.huake.erp.hr.vo.resp;

import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

/**
 * @author jiangzc
 * @since 2026-05-26
 */
@Getter
@Setter
public class HrEmployeeRelationApprovePrintVo {
    /**
     * 审批人id
     */
    private String signature1;

    /**
     * 审批人名称
     */
    private String displayName1 = StringUtils.EMPTY;

    /**
     * 审批人id
     */
    private String signature2;

    /**
     * 审批人名称
     */
    private String displayName2 = StringUtils.EMPTY;

    /**
     * 审批人id
     */
    private String signature3;

    /**
     * 审批人名称
     */
    private String displayName3 = StringUtils.EMPTY;

}
