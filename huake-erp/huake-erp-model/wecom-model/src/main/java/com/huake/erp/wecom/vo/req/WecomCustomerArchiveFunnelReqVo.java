package com.huake.erp.wecom.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 企微客户可关联ERP客户档案动态漏斗请求。
 *
 * <p>JSON字段与CrmChatPageReqVo保持一致，chatContactId在企微场景表示
 * 企微外部联系人镜像ID。</p>
 *
 * @author sunxk
 * @since 2026-08-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("企微客户档案动态漏斗请求")
public class WecomCustomerArchiveFunnelReqVo extends PageVO {

    @NotNull(message =
            "{NotNull.WecomCustomerArchiveFunnelReqVo.chatContactId}")
    @ApiModelProperty(value = "企微外部联系人镜像ID", required = true)
    private Long chatContactId;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("0-全部、1-仅自己、2-按部门、3-按人员")
    private Integer dataScopeType;

    @ApiModelProperty("按部门过滤")
    private List<Long> deptIds;

    @ApiModelProperty("按人员过滤")
    private Collection<Long> userIds;

    @ApiModelProperty(value = "当前用户ID", hidden = true)
    private Long userId;

    @ApiModelProperty(value = "跟进类型", hidden = true)
    private Integer followUpType;

    @ApiModelProperty("客户所在位置：0私海、1公海、2静默客户、3黑名单")
    private List<Integer> customerStatuses;

    @ApiModelProperty(value = "客户排序ID集合", hidden = true)
    private List<Long> customerIdSort;

    @ApiModelProperty(value = "公海可见部门ID集合", hidden = true)
    private List<Long> openPoolAuthDeptIds;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;

    /**
     * 保持沟通接口对无分管人占位值的兼容行为。
     */
    public List<Long> getUserIds() {
        List<Long> result = new ArrayList<>();
        if (deptIds != null && deptIds.contains(NullDefaultConstants.NULL_LONG)) {
            result.add(NullDefaultConstants.NULL_LONG);
        }
        if (userIds != null) {
            result.addAll(userIds);
        }
        return result;
    }
}
