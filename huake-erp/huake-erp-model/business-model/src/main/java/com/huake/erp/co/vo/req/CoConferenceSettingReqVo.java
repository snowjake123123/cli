package com.huake.erp.co.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-02-20
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("会议设置查询接口")
public class CoConferenceSettingReqVo extends PageVO implements Serializable {


    @Serial
    private static final long serialVersionUID = 4681071640110547316L;

    @ApiModelProperty(value = "状态，启用 true, 禁用 false")
    private Boolean status;

    @ApiModelProperty(value = "创建人ids")
    private List<Long> createIds;

    @ApiModelProperty(value = "交货日期排序 asc 升序  desc降序")
    private String createTimeSort;
}
