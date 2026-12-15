package com.huake.erp.product.vo.req;


import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 产品在线文件关联
 *
 * @author kimi
 * @since 2024-03-29
 */
@Setter
@Getter
@ToString
@ApiModel(value = "PdAttachmentOnlineAddVo", description = "产品在线文件关联")
public class PdAttachmentOnlineAddVo {
    /**
     * 产品id
     */
    @ApiModelProperty("产品spu-id或sku-id 根据bizType判断")
    @NotNull(message = "{NotNull.PdAttachmentOnlineAddVo.pdId}")
    private Long pdId;
    /**
     * 来源ids，例如文档ids或手册ids
     */
    @ApiModelProperty(value = "来源ids，例如文档ids或手册ids")
    @NotEmpty(message = "{NotEmpty.PdAttachmentOnlineAddVo.sourceIds}")
    private List<Long> sourceIds;
    /**
     * 来源类别 0我的文档，1公共文档，2产品手册
     */
    @ApiModelProperty(value = "来源类别，0我的文档，1公共文档，2产品手册")
    @NotNull(message = "{NotNull.PdAttachmentOnlineAddVo.sourceType}")
    private Integer sourceType;
    /**
     * 业务类型枚举 7-产品SPU关联附件 8-产品SKU关联附件
     */
    @ApiModelProperty(value = "业务类型枚举 7-产品SPU关联附件 8-产品SKU关联附件")
    @NotNull(message = "{NotNull.PdAttachmentOnlineAddVo.bizType}")
    private Integer bizType;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}

