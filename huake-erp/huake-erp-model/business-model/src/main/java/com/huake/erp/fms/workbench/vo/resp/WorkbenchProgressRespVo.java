package com.huake.erp.fms.workbench.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 退税工作台退税业务进度响应（6 节点，R-26/D-07/D-28）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "WorkbenchProgressRespVo", description = "退税工作台退税业务进度响应")
public class WorkbenchProgressRespVo {

    @ApiModelProperty("进度节点列表，按流程顺序返回")
    private List<Node> nodes;

    @ApiModelProperty("资料备案块是否标红：所选月存在逾期未完成备案报关单为 true")
    private Boolean filingOverdueFlag;

    @ApiModelProperty("所选月逾期未完成备案票数，>0 时前端在退税备案库节点右上展示「逾 N」角标")
    private Integer overdueCount;

    /**
     * 进度节点。
     */
    @Getter
    @Setter
    public static class Node {

        @ApiModelProperty("节点标识：XML_IMPORT/CONTRACT_MATCH/INVOICE_MATCH/DECL_IMPORT/GOODS_IMPORT/FILING")
        private String key;

        @ApiModelProperty("节点名称")
        private String name;

        @ApiModelProperty("节点说明文案")
        private String description;

        @ApiModelProperty("节点数量：当月已导入票数/已备案完成票数等汇总，占位节点为 null")
        private Integer count;

        @ApiModelProperty("是否占位节点：本期前 4 节点为流程展示占位，点击提示模块说明")
        private Boolean placeholder;

        @ApiModelProperty("跳转地址，仅货物报关单导入/退税资料备案节点返回")
        private String jumpUrl;
    }
}
