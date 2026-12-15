package com.huake.erp.co.vo.resp;

import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 会议管理漏斗内容返回数据
 *
 * @author zhangfan
 * @since 2024-04-01
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoConferenceManageFunnelRespVo", description = "会议管理漏斗内容返回数据")
public class CoConferenceManageFunnelRespVo implements Serializable {

    @ApiModelProperty("会议类型")
    private List<DownListVo> typeFunnel;

    @ApiModelProperty("主持人")
    private List<DownListVo> moderatorFunnel;

    @ApiModelProperty("参会人")
    private List<DownListVo> confereeFunnel;

    @ApiModelProperty("参会部门")
    private List<DownListVo> deptFunnel;

    @ApiModelProperty("创建人")
    private List<DownListVo> creatorFunnel;

}
