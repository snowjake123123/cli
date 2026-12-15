package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 客户询价记录按产品列表vo
 *
 * @author kimi
 * @since 2023-04-13
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "BizConsultProductPageVo", description = "客户询价记录按产品列表vo")
public class BizConsultProductPageVo {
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
    private String filePath;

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
     * 询价日期
     */
    @ApiModelProperty("询价日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    /**
     * 数量
     */
    @ApiModelProperty("数量")
    private BigDecimal count;

    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
}
