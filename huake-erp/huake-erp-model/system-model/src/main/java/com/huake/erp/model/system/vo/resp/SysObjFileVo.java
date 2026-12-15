package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 业务关联附件 VO
 *
 * @author xiaokang
 * @since 2023-11-21
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysObjFileVo", description = "业务关联附件VO")
public class SysObjFileVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -88550322821661524L;

    @ApiModelProperty("objId")
    private Long objId;

    @ApiModelProperty("objType")
    private Integer objType;

    @ApiModelProperty("附件集合")
    private List<SysObjFileRelVo> files;

}
