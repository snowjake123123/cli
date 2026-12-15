package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "bom_enquiry_base")
@ApiModel(description = "询盘管理基础信息实体类")
public class BomEnquiryBase extends BaseModel {


    @Serial
    private static final long serialVersionUID = 3168178489405161184L;

    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 询盘编号
     */
    @ApiModelProperty(value = "询盘编号")
    private String enquiryCode;
    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerId;

    @ApiModelProperty(value = "原始客户id")
    @TableField("original_customer_id")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;
    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称")
    private String customerName;
    /**
     * 所属国家id
     */
    @ApiModelProperty(value = "所属国家id")
    private Long countryId;
    /**
     * 国家名称
     */
    @ApiModelProperty(value = "国家名称")
    private String countryName;
    /**
     * 客户来源 (来源辅助资料)
     */
    @ApiModelProperty(value = "客户来源 (来源辅助资料)")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerSource;
    /**
     * 客户来源
     */
    @ApiModelProperty(value = "客户来源类型")
    private String customerSourceType;

    @ApiModelProperty(value = "客户来源名称")
    private String customerSourceName;
    /**
     * 联系人
     */
    @ApiModelProperty(value = "联系人Id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long contactId;
    /**
     * 联系人
     */
    @ApiModelProperty(value = "联系人")
    private String contactName;
    /**
     * 联系人性别 0男1女2未知
     */
    @ApiModelProperty(value = "联系人性别 0男1女2未知")
    private String contactSex;
    /**
     * 职务
     */
    @ApiModelProperty(value = "职务")
    private String contactPost;
    /**
     * 常用邮箱
     */
    @ApiModelProperty(value = "常用邮箱")
    private String commonMail;
    /**
     * 询盘内容
     */
    @ApiModelProperty(value = "询盘内容")
    private String inquiryContent;
    /**
     * 被分发人id
     */
    @ApiModelProperty(value = "被分发人id")
    private Long recipientId;
    /**
     * 被分发人名称
     */
    @ApiModelProperty(value = "被分发人名称")
    private String recipientName;
    /**
     * 所属部门
     */
    @ApiModelProperty(value = "所属部门")
    private String recipientDeptName;
    /**
     * 分发人id
     */
    @ApiModelProperty(value = "分发人id")
    private Long dispenserId;
    /**
     * 分发人名称
     */
    @ApiModelProperty(value = "分发人名称")
    private String dispenserName;


    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty(value = "租户id")
    private Long orgId;

}
