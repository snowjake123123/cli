package com.huake.erp.bp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 业务伙伴分管人关系实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-29
 */
@Getter
@Setter
@ToString
@TableName("bp_charge_user")
@ApiModel(value = "业务伙伴分管人关系实体类")
public class BpChargeUser implements Serializable {

    @Serial
    private static final long serialVersionUID = 4460392089186605451L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("关联类型 枚举维护 0供货商 1承运商 2服务商")
    @TableField("obj_type")
    private Integer objType;

    @ApiModelProperty("关联id")
    @TableField("obj_id")
    private Long objId;

    @ApiModelProperty("分管人id")
    @TableField("user_id")
    private Long userId;

    @ApiModelProperty("组织id")
    @TableField("org_id")
    private Long orgId;


}
