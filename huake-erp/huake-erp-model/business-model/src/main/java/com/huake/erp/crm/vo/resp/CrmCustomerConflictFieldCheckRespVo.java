package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 客户冲突字段校验响应VO（输入框失去焦点时返回）
 *
 * @author lwk
 * @since 2026-02-25
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerConflictFieldCheckRespVo", description = "客户冲突字段校验响应VO")
public class CrmCustomerConflictFieldCheckRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("是否有冲突")
    private Boolean hasConflict = false;

    @ApiModelProperty("冲突客户列表")
    private List<CrmCustomerConflictCustomerVo> conflictCustomers = new ArrayList<>();

    /**
     * 创建无冲突的响应
     */
    public static CrmCustomerConflictFieldCheckRespVo noConflict() {
        CrmCustomerConflictFieldCheckRespVo respVo = new CrmCustomerConflictFieldCheckRespVo();
        respVo.setHasConflict(false);
        return respVo;
    }

    /**
     * 创建有冲突的响应
     */
    public static CrmCustomerConflictFieldCheckRespVo hasConflict(List<CrmCustomerConflictCustomerVo> customers) {
        CrmCustomerConflictFieldCheckRespVo respVo = new CrmCustomerConflictFieldCheckRespVo();
        respVo.setHasConflict(true);
        respVo.setConflictCustomers(customers);
        return respVo;
    }
}
