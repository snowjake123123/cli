package com.huake.erp.crm.vo.req.app;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 常用联系人请求
 *
 * @author heyangyang
 * @since 2024-01-17
 */
@Getter
@Setter
@ApiModel(value = "EmailFrequentContactsReqVo", description = "常用联系人请求参数")
public class EmailFrequentContactsReqVo extends PageVO implements Serializable {

    /**
     * 数量
     */
    @ApiModelProperty("数量")
    private Integer number;

    /**
     * 公海客户 是否查询
     */
    @ApiModelProperty(value = "公海客户 可见部门id集合", hidden = true)
    private List<Long> openPollDeptIdList;


}
