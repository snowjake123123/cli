package com.huake.erp.product.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 设置产品档案主图信息
 *
 * @author heyangyang
 * @since 2024-03-31
 */
@Getter
@Setter
@ToString
public class PdImgAlbumUploadMainImgReqVo implements Serializable {

    @ApiModelProperty(value = "产品id", required = true)
    @NotNull(message = "{NotNull.PdImgAlbumUploadMainImgReqVo.pdId}")
    private Long pdId;

    @ApiModelProperty(value = "文件id", required = true)
    @NotNull(message = "{NotNull.PdImgAlbumUploadMainImgReqVo.fileId}")
    private Long fileId;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;
}

