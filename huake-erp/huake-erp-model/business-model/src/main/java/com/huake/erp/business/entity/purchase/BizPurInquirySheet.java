package com.huake.erp.business.entity.purchase;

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
 * 采购询价单信息实体类
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购询价单信息实体类")
@TableName("biz_pur_inquiry_sheet")
public class BizPurInquirySheet extends BaseModel {

    @Serial
    private static final long serialVersionUID = 6629840388090754133L;

    @TableId(value = "inquiry_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("询价单主键id")
    private Long inquiryId;

    @TableField("sheet_code")
    @ApiModelProperty("单据编号")
    private String sheetCode;

    @TableField("sheet_time")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @TableField("sheet_status")
    @ApiModelProperty("单据状态")
    private Integer sheetStatus;

    @TableField("quotation_status")
    @ApiModelProperty("报价状态")
    private Integer quotationStatus;

    @TableField("receive_name")
    @ApiModelProperty("参与人姓名")
    private String receiveName;

    @TableField("need_description")
    @ApiModelProperty("备注")
    private String needDescription;

    @TableField("source")
    @ApiModelProperty("单据来源")
    private Integer source;

    @TableField("org_id")
    @ApiModelProperty("组织结构id")
    private Long orgId;

    @TableField(value = "cooperation_by", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("协作人")
    private Long cooperationBy;

    @TableField("prepared_by")
    @ApiModelProperty("询价人/制单人")
    private Long preparedBy;

    @TableField("prepared_name")
    @ApiModelProperty("询价人/制单人姓名")
    private String preparedName;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField(exist = false)
    @ApiModelProperty(value = "询价聊天群组id", hidden = true)
    private Long chatGroupId;

}
