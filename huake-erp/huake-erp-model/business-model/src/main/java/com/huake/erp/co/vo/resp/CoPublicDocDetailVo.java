package com.huake.erp.co.vo.resp;


import com.huake.erp.co.entity.CoPublicDocument;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 公共文档
 *
 * @author kimi
 * @since 2023-11-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPublicDocDetailVo", description = "公共文档表-实体类")
public class CoPublicDocDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 401150713236129425L;

    @ApiModelProperty("文档信息")
    private CoPublicDocument document;

    @ApiModelProperty("授权信息")
    private DocCategoryAuthRespVo authResp;

}

