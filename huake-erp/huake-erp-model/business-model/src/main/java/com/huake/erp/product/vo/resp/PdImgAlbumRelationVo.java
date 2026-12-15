package com.huake.erp.product.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 产品档案图库信息
 *
 * @author heyangyang
 * @since 2024-04-01
 */

@Getter
@Setter
@ToString
public class PdImgAlbumRelationVo implements Serializable {

    @ApiModelProperty("图库id")
    private Long albumId;

    @ApiModelProperty("spuId")
    private Long pdId;

    @ApiModelProperty("skuId")
    private Long skuPdId;

    @ApiModelProperty("skuPdCode")
    private String skuPdCode;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("图片信息")
    private List<PdImgAlbumRelationItemVo> imgItemList;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileResps;
}
