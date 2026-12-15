package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;

/**
 * 按已授权补修对象审计读取证据字节块，不能自定义远程页或租户身份。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("库存补修证据分块请求")
public class InventoryRepairEvidenceChunkReqVo {
    /**
     * 原子任务ID，由服务端追溯根任务鉴权。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "原补修子任务ID", required = true)
    private Long taskId;

    /**
     * ERP对象审计主键，必须属于指定原子任务。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "ERP对象审计ID，来源于items/page", required = true)
    private Long itemId;

    /**
     * 证据类别：0前像、1后像。
     */
    @NotNull
    @Min(0)
    @Max(1)
    @ApiModelProperty(value = "0前像、1后像", allowableValues = "0,1", required = true)
    private Integer payloadKind;

    /**
     * UTF-8字节起点，从0开始，后续使用上块nextOffsetBytes。
     */
    @NotNull
    @Min(0)
    @ApiModelProperty("UTF-8字节偏移；不能将每块独立解码为字符串")
    private Long offsetBytes = 0L;

    /**
     * 单块原始字节上限，1至8192。
     */
    @NotNull
    @Min(1)
    @Max(8192)
    @ApiModelProperty("单块字节上限，默认8192，返回Base64")
    private Integer limitBytes = 8192;

    /**
     * 可选全文SHA-256，用于后续块绑定首次返回的同一份证据。
     */
    @Size(max = 64)
    @ApiModelProperty("可选，原UTF-8全文SHA-256；与已保存证据摘要不符时拒绝读取")
    private String expectedDigest;
}
