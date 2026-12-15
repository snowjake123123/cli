package com.huake.erp.model.edm.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Getter
@Setter
public class BomEnquiryHandOverVo extends BomEnquiryUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7050347607480530327L;

    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty(value = "接口调用来源 列表 true, 修改 false")
    private Boolean fromLine;

    @ApiModelProperty(value = "被分发人id")
    private Long recipientId;

    @ApiModelProperty(value = "被分发人名称")
    private String recipientName;

    @ApiModelProperty(value = "所属部门")
    private String recipientDeptName;

}
