package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 辅助资料-通用表(SysAuxiliary)实体类
 *
 * @author kimi
 * @since 2022-12-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_auxiliary")
@ApiModel(value = "SysAuxiliary", description = "辅助资料-通用表-实体类")
public class SysAuxiliary extends MAuxiliary {
    private static final long serialVersionUID = -67045160433415086L;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;

    @TableField
    private Long tenantId;

    @ApiModelProperty("是否系统内置 默认否 用户创建的为FALSE 超级管理员创建为 true")
    private Boolean isBuildIn = false;

}

