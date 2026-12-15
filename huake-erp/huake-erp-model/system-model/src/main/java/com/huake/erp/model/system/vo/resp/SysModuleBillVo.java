package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysRuleBill;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author xiaokang
 * @since 2023-07-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysModuleBillVo", description = "模块单据 VO")
public class SysModuleBillVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8038079001547210925L;

    @ApiModelProperty(value = "模块id")
    private String moduleId;

    @ApiModelProperty(value = "模块名称")
    private String moduleName;

    @ApiModelProperty(value = "单据集合")
    private List<SysRuleBill> billList;
}
