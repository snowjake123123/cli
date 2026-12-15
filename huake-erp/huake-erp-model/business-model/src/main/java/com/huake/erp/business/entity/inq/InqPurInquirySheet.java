package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 采购询价单信息表(InqPurInquirySheet)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_pur_inquiry_sheet")
@ApiModel(value = "InqPurInquirySheet对象", description = "采购询价单信息表")
public class InqPurInquirySheet extends BaseModel {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "询价单主键id")
    @TableId(type = IdType.ASSIGN_ID) // 主键非自增，使用INPUT
    private Long inquiryId;

    @ApiModelProperty(value = "单据编号（编码规则自动生成，不可编辑）")
    private String sheetCode;
    /**
     * 红旗标记（true：红旗，false：正常）
     */
    @ApiModelProperty(value = "红旗标记（true：红旗，false：正常）")
    @TableField(exist = false)
    private Boolean redFlag;

    @ApiModelProperty(value = "单据日期（生成时取系统时间，不可编辑）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty(value = "单据状态（1：未完成，3：已完成；不可编辑，销售询价单已完成触发本单据已完成）")
    private Integer sheetStatus;

    @ApiModelProperty(value = "报价状态（0：未报价，1：部分报价，2：已报价；不可编辑，采购询价单点击报价/销售询价人点击询价触发变更）")
    private Integer quotationStatus;

    @ApiModelProperty(value = "询价产品总数量")
    private Integer totalProductCount;

    @ApiModelProperty(value = "已报价产品数量")
    private Integer quotedProductCount;

    @ApiModelProperty(value = "源单ID（原销售询价单主键ID，不可编辑）")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编码（原销售询价单号，不可编辑）")
    private String sourceOrderCode;

    @ApiModelProperty(value = "销售询价人ID（原销售询价单询价人，不可编辑）")
    private Long saleInquirerId;

    @ApiModelProperty(value = "销售询价人名称（不可编辑）")
    private String saleInquirerName;

    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "原始客户id")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客户编码（原销售询价单客户编码，不可编辑）")
    private String customerCode;

    @ApiModelProperty(value = "所属国家id")
    private Integer countryId;

    @ApiModelProperty(value = "国家（原销售询价单的国家，不可编辑）")
    private String countryName;

    @ApiModelProperty(value = "来源：0历史未分类，1销售生成，2迁移，3手动新增单")
    private Integer source;

    /**
     * 手动新增单业务制单人，历史来源不回填。
     */
    @ApiModelProperty(value = "手动新增单制单人")
    private Long preparedBy;

    /**
     * 创建手动新增单时的制单人姓名快照。
     */
    @ApiModelProperty(value = "手动新增单制单人姓名")
    private String preparedName;

    /**
     * 聊天群组id
     */
    @ApiModelProperty(value = "聊天群组id")
    @TableField(exist = false)
    private Long chatGroupId;

    @ApiModelProperty(value = "参与人")
    @TableField(exist = false)
    private List<InqInquiryPerson> participants;

    @TableField
    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Integer deleteFlag;
    
    @ApiModelProperty(value = "操作标志")
    @TableField(exist = false)
    private Boolean operatorFlag = false;
}
