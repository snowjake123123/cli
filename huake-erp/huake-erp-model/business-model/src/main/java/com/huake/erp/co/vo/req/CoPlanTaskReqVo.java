package com.huake.erp.co.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author zhangfan
 * @since 2024-03-27
 **/
@Getter
@Setter
@ApiModel(value = "CoPlanTaskVo", description = "会议查询计划加任务入参")
public class CoPlanTaskReqVo extends PageVO {

    /**
     * 会议id
     */
    @ApiModelProperty("会议id")
    private Long id;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;


    /**
     * 关键词模糊搜索
     */
    @ApiModelProperty("关键词模糊搜索")
    private String keyword;


}
