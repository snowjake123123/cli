package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
/**
 * 自定义表单申请保存成功响应结果对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormApplySaveRespVo", description = "我的申请保存返回")
public class SysCustomFormApplySaveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请单ID")
    private Long id;

    @ApiModelProperty("单据编号")
    private String code;

    @ApiModelProperty("单据状态 (1:未完成, 2:执行中, 3:已完成)")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;
}
