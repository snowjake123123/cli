package com.huake.erp.co.vo.resp;

import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-02-25
 */

@Setter
@Getter
@ToString
@ApiModel(value = "CoConferenceFunnelRespVo", description = "预约漏斗内容返回数据")
public class CoConferenceFunnelRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7759542829285235371L;

    @ApiModelProperty("会议类型")
    private List<DownListVo> typeFunnel;

    @ApiModelProperty("主持人")
    private List<DownListVo> moderatorFunnel;

    @ApiModelProperty("参与人")
    private List<DownListVo> confereeFunnel;

    @ApiModelProperty("参与部门")
    private List<DownListVo> deptFunnel;

    @ApiModelProperty("创建人")
    private List<DownListVo> creatorFunnel;
}
