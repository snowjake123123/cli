package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 补修证据的有界字节块；合并原始字节并校验全文摘要后再按UTF-8解码。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("库存补修证据字节块")
public class InventoryRepairEvidenceChunkRespVo {
    /**
     * ERP对象审计主键。
     */
    @ApiModelProperty("ERP对象审计主键")
    private Long itemId;

    /**
     * 原业务对象ID。
     */
    @ApiModelProperty("原业务对象ID")
    private Long targetId;

    /**
     * 0前像、1后像。
     */
    @ApiModelProperty("0前像、1后像")
    private Integer payloadKind;

    /**
     * 原始UTF-8字节偏移。
     */
    @ApiModelProperty("本块UTF-8字节起点")
    private Long offsetBytes;

    /**
     * 下块字节偏移。
     */
    @ApiModelProperty("下一块起点")
    private Long nextOffsetBytes;

    /**
     * 原UTF-8全文字节数。
     */
    @ApiModelProperty("原UTF-8全文总字节数")
    private Long totalBytes;

    /**
     * 原UTF-8全文SHA-256。
     */
    @ApiModelProperty("原UTF-8全文SHA-256，合并全部块后复核")
    private String evidenceDigest;

    /**
     * 本块原始字节SHA-256。
     */
    @ApiModelProperty("本块Base64解码后字节SHA-256")
    private String chunkDigest;

    /**
     * 本块原始字节Base64，原始长度最多8192字节。
     */
    @ApiModelProperty("本块Base64，最多8192个原始字节")
    private String base64;

    /**
     * 是否已读取全文末尾。
     */
    @ApiModelProperty("是否已到全文末尾；单块不保证UTF-8字符边界")
    private Boolean finished;
}
