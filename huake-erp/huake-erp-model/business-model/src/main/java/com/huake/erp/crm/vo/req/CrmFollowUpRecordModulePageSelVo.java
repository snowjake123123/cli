package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 跟进记录分页数据查询
 *
 * @author heyangyang
 * @since 2023-04-13
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmFollowUpRecordPageSelVo", description = "CrmFollowUpRecordPageSelVo")
public class CrmFollowUpRecordModulePageSelVo extends PageVO {

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("成交状态 0 未成交 1 已成交")
    private List<String> dealStatusList;

    @ApiModelProperty(value = "客户来源集合")
    private List<String> customerSourceNameList;

    @ApiModelProperty(value = "跟进方式集合")
    private List<String> followUpModeNameList;

    @ApiModelProperty(value = "跟进方式")
    private String followUpModeName;

    @ApiModelProperty(value = "跟进来源")
    private List<String> contactTypeNameList;

    @ApiModelProperty("跟进状态集合")
    private List<String> traceStatusList;

    @ApiModelProperty(value = "客户等级")
    private List<Integer> customerLevelList;

    @ApiModelProperty(value = "客户类型集合")
    private List<String> customerTypeNameList;

    @ApiModelProperty(value = "记录人集合")
    private List<Long> createByList;

    @ApiModelProperty(value = "分管人id集合")
    private List<Long> chargeUserIdList;

    @ApiModelProperty(value = "业务类型集合")
    private List<String> businessTypeNameList;

    @ApiModelProperty("联系方向;1:进，2:出")
    private Integer isInto;

    /**
     * 部门id集合
     */
    @ApiModelProperty(value = "部门id集合")
    private List<Long> deptIds;

    @ApiModelProperty(value = "部门对应的人员信息", hidden = true)
    private List<Long> deptUserIds;

    @ApiModelProperty(value = "创建时间排序")
    private String createTimeSort;

    @ApiModelProperty(value = "是否查询联系记录 默认查询", hidden = true)
    private Boolean record = true;

    @ApiModelProperty(value = "是否查询联系记录 默认不查询", hidden = true)
    private Boolean mail = false;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;
}
