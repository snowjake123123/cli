package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 用户库容筛选条件
 *
 * @author kimi
 * @since 2022-12-06
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmThresholdSelVo", description = "筛选条件")
public class CrmThresholdSelVo extends PageVO {
    /**
     * 角色id
     */
    @ApiModelProperty("角色id")
    private Long roleId;
    /**
     * 用户ids
     * s
     */
    @ApiModelProperty("用户ids")
    private List<Long> userIds;


    private Long tenantId;

}
