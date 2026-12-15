package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 用户数据
 *
 * @author heyangyang
 * @since 2023-12-14
 */
@Getter
@Setter
@ApiModel(value = "CrmContactRecordUserVo", description = "CrmContactRecordUserVo")
public class CrmContactRecordUserVo extends CrmContactRecordTotalVo implements Serializable {

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("用户名称")
    private String userName;

    @ApiModelProperty("部门名称")
    private String deptNames;

}
