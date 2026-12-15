package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.system.entity.SysPrintBillSetUp;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 入参请求类
 *
 * @author rex
 * @since 2025-01-06
 */
@Getter
@Setter
public class SysPrintBillSetUpReqVo extends SysPrintBillSetUp implements Serializable {

    /**
     * 打印模版idList
     */
    @ApiModelProperty(value = "打印模版idList")
    private List<Long> templateIdList;

}
