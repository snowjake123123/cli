package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author xiaokang
 * @since 2022-12-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysDictTypeReqVo", description = "SysDictTypeReqVo对象")
public class SysDictTypeReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -10473571271212715L;


    @ApiModelProperty("字典名称")
    private String dictName;

    @ApiModelProperty("字典类型")
    private String dictType;

    @ApiModelProperty("字典名称 0=正常,1=停用")
    private String status;


}
