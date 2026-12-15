package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售询价单询价产品信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-26
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单询价产品信息响应实体类")
public class BizSaleInquiryProductRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6464485615649329320L;

    /**
     * 产品信息id
     */
    @ApiModelProperty("产品信息id")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    /**
     * 缩略图（图片地址）
     */
    @ApiModelProperty("缩略图")
    private String thumbnailImg;

    /**
     * 产品中文名称
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    /**
     * 产品中文规格
     */
    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    /**
     * 产品数量
     */
    @ApiModelProperty("产品数量")
    private String pdNumber;

    /**
     * 计量单位id
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String pdRemark;

}
