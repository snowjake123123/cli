package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 销售询价单询价产品信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-13
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单询价产品信息实体类")
@TableName("biz_sale_inquiry_product")
public class BizSaleInquiryProduct implements Serializable {

    @Serial
    private static final long serialVersionUID = -8302042787622687724L;

    @ApiModelProperty("主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("询价单id")
    @TableField("inquiry_id")
    private Long inquiryId;

    @ApiModelProperty("产品信息id")
    @TableField("pd_id")
    private Long pdId;

    @ApiModelProperty("产品编码")
    @TableField("pd_code")
    private String pdCode;

    @ApiModelProperty("缩略图")
    @TableField(exist = false)
    private String pdMainPath;

    @ApiModelProperty("产品中文名称")
    @TableField(value = "pd_cn_name", updateStrategy = FieldStrategy.ALWAYS)
    private String pdCnName;

    @ApiModelProperty("产品中文型号")
    @TableField(value = "pd_cn_model", updateStrategy = FieldStrategy.ALWAYS)
    private String pdCnModel;

    @ApiModelProperty("产品中文规格")
    @TableField(value = "specs_cn_name", updateStrategy = FieldStrategy.ALWAYS)
    private String specsCnName;

    @ApiModelProperty("产品数量")
    @TableField("pd_number")
    private String pdNumber;

    @ApiModelProperty("计量单位名称")
    @TableField(value = "meter_unit_name", updateStrategy = FieldStrategy.ALWAYS)
    private String meterUnitName;

    /**
     * 计量单位英文名称（表无对应列，仅作「中文名+英文名」复合唯一标识的入参载体，不落库）
     */
    @ApiModelProperty("计量单位英文名称")
    @TableField(exist = false)
    private String meterUnitEnName;

    /**
     * 计量单位符号（表无对应列，仅随复合标识解析回填，不落库）
     */
    @ApiModelProperty("计量单位符号")
    @TableField(exist = false)
    private String meterUnitSymbol;

    @ApiModelProperty("备注")
    @TableField("pd_remark")
    private String pdRemark;

    @ApiModelProperty("是否询价（点击询价更新为已询价）")
    @TableField("is_inquiry")
    private Boolean isInquiry;

    @ApiModelProperty("是否分配")
    @TableField("is_allot")
    private Boolean isAllot;

    @ApiModelProperty(value = "采购询价单ID", hidden = true)
    @TableField("pur_inquiry_id")
    private Long purInquiryId;

    @ApiModelProperty(value = "采购询价单编码", hidden = true)
    @TableField("pur_inquiry_code")
    private String purInquiryCode;

    @ApiModelProperty(value = "采购询价单spu产品ID", hidden = true)
    @TableField("pur_inquiry_product_spu_id")
    private Long purInquiryProductSpuId;

    @ApiModelProperty(value = "是否已生成采购询价单", hidden = true)
    @TableField("is_generate_pur_inquiry")
    private Boolean isGeneratePurInquiry;

    @ApiModelProperty(value = "临时的文件对象ID(产品建档后删除该文件)", hidden = true)
    @TableField("temp_file_obj_id")
    private Long tempFileObjId;

    @ApiModelProperty("租户id")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty("询价时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField("inquiry_time")
    private Date inquiryTime;

    @ApiModelProperty("接收的产品图片")
    @TableField(exist = false)
    private BizFileReq fileReq;

    @ApiModelProperty("返回的产品图片")
    @TableField(exist = false)
    private BizFileResp fileResp;

    @ApiModelProperty("询价结果")
    @TableField(exist = false)
    private List<BizInquiryResult> inquiryResults;

    @ApiModelProperty("询价单编码")
    @TableField(exist = false)
    private String inquiryCode;

    @ApiModelProperty("创建人")
    @TableField(exist = false)
    private Long createBy;

    @ApiModelProperty("采购负责人")
    @TableField(exist = false)
    private Set<Long> purPreparedIds;

    @ApiModelProperty("序号,用于选择产品弹框的产品顺序跟生成的报价单产品顺序一致")
    @TableField(exist = false)
    private Integer serialNum;

}
