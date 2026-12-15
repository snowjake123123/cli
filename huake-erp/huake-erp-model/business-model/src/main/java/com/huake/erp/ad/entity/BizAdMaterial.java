package com.huake.erp.ad.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 广告素材表
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("广告素材表")
@TableName("marketing_ad_material")
public class BizAdMaterial extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "material_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("素材ID")
    private Long materialId;

    @TableField("apply_id")
    @ApiModelProperty("关联广告申请ID")
    private Long applyId;

    @TableField("material_type")
    @ApiModelProperty("素材类型：image-图片，video-视频，text-文本，link-链接")
    private String materialType;

    @TableField("material_name")
    @ApiModelProperty("素材名称")
    private String materialName;

    @TableField("material_url")
    @ApiModelProperty("素材文件URL或链接地址")
    private String materialUrl;

    @TableField("material_size")
    @ApiModelProperty("尺寸规格（如1920x1080）")
    private String materialSize;

    @TableField("file_size")
    @ApiModelProperty("文件大小（字节）")
    private Long fileSize;

    @TableField("thumbnail_url")
    @ApiModelProperty("缩略图URL")
    private String thumbnailUrl;

    @TableField("sort_order")
    @ApiModelProperty("排序号")
    private Integer sortOrder;

    @TableField("cost_type")
    @ApiModelProperty("费用类型：cpc-点击，cpm-千次展示，cpa-行动，fixed-固定")
    private String costType;

    @TableField("cost_amount")
    @ApiModelProperty("费用金额（原币）")
    private BigDecimal costAmount;

    @TableField("base_currency_amount")
    @ApiModelProperty("费用金额（本位币换算，提交审批时按提交时汇率换算）")
    private BigDecimal baseCurrencyAmount;

    @TableField("currency")
    @ApiModelProperty("币种（冗余，取自申请单）")
    private String currency;

    @TableField("plan_start_date")
    @ApiModelProperty("计划开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planStartDate;

    @TableField("plan_end_date")
    @ApiModelProperty("计划结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndDate;

    @TableField("actual_start_date")
    @ApiModelProperty("实际开始日期（台账可编辑，填写后资源状态变为执行中）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualStartDate;

    @TableField("actual_end_date")
    @ApiModelProperty("实际结束日期（台账可编辑，填写后资源状态变为已完成）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndDate;

    @TableField("resource_status")
    @ApiModelProperty("资源状态：0-未开始，1-执行中，2-已完成（由实际开始/结束日期联动）")
    private Integer resourceStatus;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("terminal")
    @ApiModelProperty("投放终端：pc-电脑端，mobile-移动端，pc_mobile-电脑+移动")
    private String terminal;

    @TableField("status")
    @ApiModelProperty("状态：0-禁用，1-启用")
    private Integer status;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
