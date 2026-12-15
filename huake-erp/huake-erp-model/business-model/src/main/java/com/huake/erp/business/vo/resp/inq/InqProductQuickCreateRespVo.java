package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购询价单快捷建档响应VO
 *
 * @author 杨海生
 * @since 2026-01-12
 */
@Data
@ApiModel(value = "InqProductQuickCreateRespVo", description = "采购询价单快捷建档响应VO")
public class InqProductQuickCreateRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "操作结果状态", notes = "操作结果状态: 1-建档成功 2-当前询价单中存在重复产品 3-产品档案中存在疑似重复（上架，可引用）")
    private Integer status;

    @ApiModelProperty(value = "提示信息")
    private String message;

    @ApiModelProperty(value = "产品ID（建档成功或引用时返回）")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品主图路径")
    private String mainImage;

    @ApiModelProperty(value = "疑似重复的产品ID（用于引用）")
    private Long duplicatePdId;

    @ApiModelProperty(value = "疑似重复的产品编码")
    private String duplicatePdCode;

    @ApiModelProperty(value = "疑似重复的产品名称")
    private String duplicatePdName;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    /**
     * 设置重复产品信息
     */
    public void setDuplicateInfo(Long pdId, String pdCode, String pdName) {
        this.duplicatePdId = pdId;
        this.duplicatePdCode = pdCode;
        this.duplicatePdName = pdName;
    }
}
