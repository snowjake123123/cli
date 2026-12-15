package com.huake.erp.business.entity.purchase;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 采购询价单询价产品SPU信息
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Getter
@Setter
@ToString
@ApiModel("采购询价单询价产品SPU信息")
@TableName("biz_pur_inquiry_product_spu")
public class BizPurInquiryProductSpu implements Serializable {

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
    private String filePath;

    @ApiModelProperty("产品中文名称")
    @TableField("pd_cn_name")
    private String pdCnName;

    @ApiModelProperty("产品中文型号")
    @TableField("pd_cn_model")
    private String pdCnModel;

    @ApiModelProperty("产品中文规格")
    @TableField("specs_cn_name")
    private String specsCnName;

    @ApiModelProperty("产品数量")
    @TableField("pd_number")
    private String pdNumber;

    @ApiModelProperty("计量单位名称")
    @TableField("meter_unit_name")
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

    @ApiModelProperty("租户id")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty("销售询价单ID")
    @TableField("sale_inquiry_id")
    private Long saleInquiryId;

    @ApiModelProperty("销售询价单编号")
    @TableField("sale_inquiry_code")
    private String saleInquiryCode;

    @ApiModelProperty("产品SKU集合")
    @TableField(exist = false)
    private List<BizPurInquiryProductSku> pdSkuList;

    @ApiModelProperty("接收的产品图片")
    @TableField(exist = false)
    private BizFileReq fileReq;

    @ApiModelProperty("返回的产品图片")
    @TableField(exist = false)
    private BizFileResp fileResp;

    @ApiModelProperty("销售询价单产品主键ID")
    private Long saleInquiryProductId;

    @ApiModelProperty(value = "临时的文件对象ID(产品建档后删除该文件)", hidden = true)
    @TableField("temp_file_obj_id")
    private Long tempFileObjId;

    @ApiModelProperty(value = "是否报价")
    @TableField("is_quoted")
    private Boolean isQuoted;

}
