package com.huake.erp.crm.vo.resp;

import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

/**
 * @author lwk
 * @date 2025/04/09
 */
@Getter
@Setter
@ApiModel(value = "CrmOpenPoolDeptRelationVo对象", description = "客户部门关系Vo")
public class CrmOpenPoolDeptRelationVo extends CrmOpenPoolDeptRelation {

    /**
     * 部门名称
     */
    private String deptName;
}
