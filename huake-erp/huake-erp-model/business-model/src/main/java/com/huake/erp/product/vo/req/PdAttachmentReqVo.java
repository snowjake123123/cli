package com.huake.erp.product.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 产品附件信息表(PdAttachment)实体类
 *
 * @author kimi
 * @since 2023-02-08
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "PdAttachmentReqVo", description = "产品附件信息表-实体类")
public class PdAttachmentReqVo {
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    @NotNull(message = "{NotNull.PdAttachmentReqVo.pdId}")
    private Long pdId;
    /**
     * 产品id
     */
    @ApiModelProperty("产品skuPdId数组")
    private List<Long> skuPdIds;
    /**
     * 附件类别，用以区分产品图库和产品关联文件，枚举维护：关联文件1,产品图库0
     */
    @ApiModelProperty("附件类别，用以区分产品图库和产品关联文件，8产品图库 9产品关联文件")
    @NotNull(message = "{NotNull.PdAttachmentReqVo.objType}")
    private Integer objType;
    /**
     * 是否产品主图 0-是 1-否
     */
    @ApiModelProperty("是否产品主图 0-是 1-否")
    private Integer pdMainImg;
}
