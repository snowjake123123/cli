package com.huake.erp.form.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 自定义表单申请单审批记录打印视图对象
 * <p>每行一组审批信息，signature 为 SG_1_、SG_2_ 等签名占位符，由打印引擎替换为电子签名图片</p>
 *
 * @author 杨海生
 * @since 2026-08-16
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysCustomFormApplyApprovePrintRespVo", description = "自定义表单申请单审批记录打印数据")
public class SysCustomFormApplyApprovePrintRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("审批节点名称")
    private String nodeName;

    @ApiModelProperty("审批人姓名")
    private String approverName;

    @ApiModelProperty("审批意见/结果")
    private String opinion;

    @ApiModelProperty("审批人签名占位符（SG_1_、SG_2_ 等）")
    private String signature;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @ApiModelProperty("审批时间")
    private Date approveTime;
}
