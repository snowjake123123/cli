package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmOutsourcingIssue;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 发料单分页列表数据返回
 *
 * @author heyangyang
 * @since 2025-08-20
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "PmOutsourcingIssue对象", description = "发料单-基础信息")
public class PmOutsourcingIssuePageRespVo extends PmOutsourcingIssue implements Serializable {

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("协作人")
    private String cooperationName;
}
