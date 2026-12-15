package com.huake.erp.co.vo.req.work;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 工作项查询
 *
 * @author zhangfan
 * @since 2024-05-15
 **/
@Getter
@Setter
@ApiModel(value = "CoWorkItemReqVo", description = "工作项查询")
public class CoWorkItemReqVo extends PageVO implements Serializable {

    /**
     * 任务/计划id集合
     */
    @ApiModelProperty("任务/计划id集合")
    private List<Long> ids;

}
