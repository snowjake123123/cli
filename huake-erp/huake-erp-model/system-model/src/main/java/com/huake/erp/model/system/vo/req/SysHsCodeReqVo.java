package com.huake.erp.model.system.vo.req;


import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 海关编码查询VO
 *
 * @author xiaokang
 * @since 2024-11-04
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysHsCodeReqVo", description = "海关编码查询VO")
public class SysHsCodeReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 163572932539412827L;

    @ApiModelProperty("主键ID集合")
    private List<Long> hsIds;

    @ApiModelProperty("海关编码状态 0-启用 1-过期")
    private Integer hsStatus;

}

