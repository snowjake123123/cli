package com.huake.erp.co.vo.req.task;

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
 * @since 2024-07-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmTagSearchVo", description = "EdmTagSearchVo 对象")
public class CoTaskTagSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2493125384521861097L;

    @ApiModelProperty("是否启用")
    private Boolean enable;


}
