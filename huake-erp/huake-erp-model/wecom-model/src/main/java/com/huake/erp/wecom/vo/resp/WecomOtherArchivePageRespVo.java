package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 企微客户关联供货商、承运商或服务商档案分页结果。
 *
 * <p>字段与沟通模块 {@code BpArchivesChatPageVo} 保持一致。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ApiModel("企微客户关联业务伙伴档案分页结果")
public class WecomOtherArchivePageRespVo implements Serializable {

    @ApiModelProperty("档案ID")
    private Long id;

    @ApiModelProperty("档案名称")
    private String name;

    @ApiModelProperty("档案简称")
    private String shortName;

    @ApiModelProperty("档案编码")
    private String code;

    @ApiModelProperty("档案分类名称")
    private String categoryNameStr;

    @ApiModelProperty("档案分管人名称")
    private String chargeUserNameStr;

    @ApiModelProperty("关联状态：0主关联、1普通关联、2未关联")
    private Integer relationStatus;
}
