package com.huake.erp.crm.vo.req;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.google.common.collect.Lists;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 数据报表公用查询条件
 *
 * @author xiaokang
 * @since 2023-12-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "StatisticCommonReqVo", description = "数据报表公用查询条件")
public class StatisticCommonReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -5386413028537816946L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("0-全部 1-仅自己 2-按部门 3-按人员")
    private Integer dataScopeType;

    @ApiModelProperty("按部门过滤")
    private List<Long> deptIds;

    @ApiModelProperty("按人员过滤")
    private Collection<Long> userIds;

    @ApiModelProperty(value = "当前用户ID", hidden = true)
    private Long userId;

    @ApiModelProperty(value = "跟进类型", hidden = true)
    private Integer followUpType;

    /**
     * 兼容null部门数据的做法
     *
     * @return 全部客户 id
     */
    public List<Long> getUserIds() {
        List<Long> allUserIds = Lists.newArrayList();
        if (CollUtil.isNotEmpty(deptIds) && deptIds.contains(NullDefaultConstants.NULL_LONG)) {
            allUserIds.add(NullDefaultConstants.NULL_LONG);
        }

        if (CollUtil.isNotEmpty(this.userIds)) {
            allUserIds.addAll(this.userIds);
        }
        return allUserIds;
    }

}
