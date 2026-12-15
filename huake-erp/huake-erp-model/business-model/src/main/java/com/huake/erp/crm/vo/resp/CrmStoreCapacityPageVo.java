package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 用户库容设置视图
 *
 * @author kimi
 * @since 2022-12-05
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SysUserCapacityVo", description = "用户库容设置视图")
public class CrmStoreCapacityPageVo {
    /**
     * 用户的ID
     */
    @ApiModelProperty("用户的ID")
    private Long userId;
    /**
     * 用户的真实姓名
     */
    @ApiModelProperty("用户的真实姓名")
    private String realName;

    /**
     * 用户英文名
     */
    @ApiModelProperty("用户英文名")
    private String userEnName;
    /**
     * 用户所属部门名称集合
     */
    @ApiModelProperty("用户所属部门名称集合")
    private List<String> deptNames;
    /**
     * 最大可持有客户容量
     */
    @ApiModelProperty("最大可持有客户容量")
    private int capacity;
    /**
     * 用户当前持有客户数量
     */
    @ApiModelProperty("用户当前持有客户数量")
    private int chargeNum;
}
