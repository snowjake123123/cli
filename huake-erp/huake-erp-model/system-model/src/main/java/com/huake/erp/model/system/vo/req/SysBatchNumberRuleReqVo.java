package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author jiangzc
 * @since 2022-11-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysBatchNumberRuleReqVo", description = "SysBatchNumberRuleReqVo对象")
public class SysBatchNumberRuleReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -7507740163111818639L;

    /**
     * 编码规则状态 0启用 1禁用
     */
    @ApiModelProperty("编码规则状态")
    private Integer codeStatus;
}
