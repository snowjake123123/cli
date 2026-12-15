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
 * 发料单基础信息
 *
 * @author heyangyang
 * @since 2025-08-20
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "PmOutsourcingIssueRespVo对象", description = "委外发料单-基础信息")
public class PmOutsourcingIssueRespVo extends PmOutsourcingIssue implements Serializable {

    @ApiModelProperty(value = "协作人名称")
    private String cooperationName;

    @ApiModelProperty(value = "创建人")
    private String createName;


}
