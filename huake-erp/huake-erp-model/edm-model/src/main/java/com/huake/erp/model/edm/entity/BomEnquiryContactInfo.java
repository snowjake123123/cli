package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Getter
@Setter
@TableName(value = "bom_enquiry_contact_info")
@ApiModel(description = "询盘管理联系信息实体类")
public class BomEnquiryContactInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3059227746945727739L;

    @ApiModelProperty(value = "id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 询盘管理id
     */
    @ApiModelProperty(value = "询盘管理id")
    private Long enquiryId;
    /**
     * 联系方式id-辅助资料取值：ContactType
     */
    @ApiModelProperty(value = "联系方式id-辅助资料取值：ContactType")
    private Long auxId;
    /**
     * 联系方式名称
     */
    @ApiModelProperty(value = "联系方式名称")
    private String auxName;
    /**
     * 联系方式编码
     */
    @ApiModelProperty(value = "联系方式编码")
    private String contactTypeCode;
    /**
     * 字段值
     */
    @ApiModelProperty(value = "字段值")
    private String value;
    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}
