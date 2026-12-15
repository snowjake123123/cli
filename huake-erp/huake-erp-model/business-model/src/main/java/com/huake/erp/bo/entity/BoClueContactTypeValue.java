package com.huake.erp.bo.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @Author: rex
 * @Description: 联系人联系方式字段值关联表 Entity
 * @Date: 2025-03-06
 */
@ApiModel("联系人联系方式字段值关联表 Entity")
@Setter
@Getter
@ToString(callSuper = true)
@TableName("bo_clue_contact_type_value")
@Accessors(chain = true)
public class BoClueContactTypeValue implements Serializable {

    @Serial
    private static final long serialVersionUID = -8153956056541847169L;

    /**
     * 主键
     */
    @TableId
    @ApiModelProperty(name = "id", value = "主键")
    private Long id;

    /**
     * 线索数据id
     */
    @ApiModelProperty(name = "clueId", value = "线索数据id")
    private Long clueId;
    /**
     * 联系方式id-辅助资料取值：ContactType
     */
    @NotNull(message = "{NotNull.BoClueContactTypeValue.auxId}")
    @ApiModelProperty("联系方式id-辅助资料取值：ContactType")
    private Long auxId;
    /**
     * 联系方式名称
     */
    @ApiModelProperty("联系方式名称")
    @NotBlank(message = "{NotBlank.BoClueContactTypeValue.auxName}")
    private String auxName;
    /**
     * 联系方式编码标识
     */
    @ApiModelProperty("联系方式编码标识")
    @NotBlank(message = "{NotBlank.BoClueContactTypeValue.contactTypeCode}")
    private String contactTypeCode;
    /**
     * 字段值
     */
    @ApiModelProperty("字段值")
    private String value;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @ApiModelProperty("更新时间")
    private Date updateTime;
}
