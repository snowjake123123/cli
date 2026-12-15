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
@ApiModel(value = "PdAttachmentLocalAddVo", description = "产品本地文件关联")
public class PdAttachmentLocalAddVo {

    @ApiModelProperty("产品spu-id或sku-id 根据bizType判断")
    @NotNull(message = "{NotNull.PdAttachmentLocalAddVo.pdId}")
    private Long pdId;

    @ApiModelProperty("文件名称")
    private String fileName;

    @ApiModelProperty("文件类型id，调取辅助资料的文件类型")
    private Long fileTypeId;

    @ApiModelProperty("文件类型名称")
    private String fileTypeName;

    @ApiModelProperty("分类id集合")
    @NotEmpty(message = "{NotEmpty.PdAttachmentLocalAddVo.categoryIds}")
    private List<Long> categoryIds;

    @NotNull(message = "{NotNull.PdAttachmentLocalAddVo.fileId}")
    @ApiModelProperty("附件信息")
    private Long fileId;

    @ApiModelProperty(value = "业务类型枚举 7-产品SPU关联附件 8-产品SKU关联附件")
    @NotNull(message = "{NotNull.PdAttachmentLocalAddVo.bizType}")
    private Integer bizType;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

}

