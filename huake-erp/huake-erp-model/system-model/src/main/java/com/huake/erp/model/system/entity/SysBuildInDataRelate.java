package com.huake.erp.model.system.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 租户内置数据引用表(SysBuildInDataRelate)实体类
 *
 * @author kimi
 * @since 2023-09-14
 */
@Setter
@Getter
@ToString
@TableName(value = "sys_build_in_data_relate")
@ApiModel(value = "SysBuildInDataRelate", description = "租户内置数据引用表-实体类")
public class SysBuildInDataRelate implements Serializable {
    private static final long serialVersionUID = -89205687263090121L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 资料类型：0基础资料1辅助资料2计量单位
     */
    @ApiModelProperty("DataRelateTypeEnum 资料类型")
    private Integer dataType;
    /**
     * 数据id
     */
    @ApiModelProperty("数据id")
    private Long dataId;
    /**
     * 启用禁用标志
     */
    @ApiModelProperty("启用禁用标志")
    private Integer isEnabled;
    /**
     * 是否默认标志
     */
    @ApiModelProperty("是否默认标志")
    private Integer isDefault;
    /**
     * 排序
     */
    private Integer sort;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 公司id
     */
    @ApiModelProperty("公司id")
    private Long orgId;

}

