package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 销售询价单信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售询价单信息实体类")
@TableName("biz_sale_inquiry_sheet")
public class BizSaleInquirySheet extends BaseModel {

    @Serial
    private static final long serialVersionUID = 6629840388090754133L;
    /**
     * 询价单主键id
     */
    @TableId(value = "inquiry_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("询价单主键id")
    private Long inquiryId;
    /**
     * 单据编号
     */
    @TableField("sheet_code")
    @ApiModelProperty("单据编号")
    private String sheetCode;
    /**
     * 单据日期
     */
    @TableField("sheet_time")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;
    /**
     * 咨询状态
     */
    @TableField("sheet_status")
    @ApiModelProperty("咨询状态 1-咨询中 3-已结束")
    private Integer sheetStatus;
    /**
     * 客户编码
     */
    @TableField("customer_id")
    @ApiModelProperty("客户编码")
    private Long customerId;
    /**
     * 接收人姓名
     */
    @TableField("receive_name")
    @ApiModelProperty("接收人姓名")
    private String receiveName;
    /**
     * 需求描述
     */
    @TableField("need_description")
    @ApiModelProperty("需求描述")
    private String needDescription;
    /**
     * 组织结构id
     */
    @TableField("org_id")
    @ApiModelProperty("组织结构id")
    private Long orgId;
    /**
     * 创建人姓名
     */
    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField(exist = false)
    @ApiModelProperty(value = "询价聊天群组id", hidden = true)
    private Long chatGroupId;

    @ApiModelProperty("协作人ID")
    @TableField(value = "cooperation_by", updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    @ApiModelProperty("询价人id(制单人id)")
    private Long preparedBy;

    @ApiModelProperty("询价人名称(制单人名称)")
    private String preparedName;

    @ApiModelProperty("交期")
    @TableField("lead_time")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date leadTime;

    @ApiModelProperty(value = "采购询价单ID", hidden = true)
    @TableField(exist = false)
    private Long purInquiryId;

}
