package com.huake.erp.crm.vo.resp;

import com.huake.erp.crm.entity.CrmUserCustomerExceptionSetting;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2024-06-26
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "CrmUserCustomerExceptionSettingVo", description = "客户-用户例外设置返回信息")
public class CrmUserCustomerExceptionSettingVo extends CrmUserCustomerExceptionSetting {

    /**
     * 用户的真实姓名
     */
    @ApiModelProperty("用户的真实姓名")
    private String realName;


    @ApiModelProperty("用户英文名")
    private String userEnName;
    /**
     * 用户所属部门名称集合
     */
    @ApiModelProperty("用户所属部门名称集合")
    private String deptNames;

    @ApiModelProperty("用户所属角色ids")
    private String roleIds;

    @ApiModelProperty("操作：打开：true, 关闭：false")
    private Boolean isOpen;

}
