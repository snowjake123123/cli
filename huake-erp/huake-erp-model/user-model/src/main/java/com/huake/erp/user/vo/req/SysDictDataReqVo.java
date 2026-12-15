package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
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
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysDictDataReqVo", description = "SysDictDataReqVo对象")
public class SysDictDataReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 4574057571764953182L;

    @ApiModelProperty("字典类型")
    private String dictType;

    @ApiModelProperty("字典类型")
    private String dictLabel;

    @ApiModelProperty("字典名称 0=正常,1=停用")
    private String status;

}
