package com.huake.erp.mail.vo.receive;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


/**
 * @author xiaokang
 * @since 2024-07-22
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailDispenseSearchVo", description = "邮件分发记录查询入参VO")
public class MailDispenseSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 6783601735977345570L;

    @ApiModelProperty("邮箱账号id")
    private List<Long> accountIds;

    @ApiModelProperty("我的邮箱账号id")
    private List<Long> myAccountIds;

    @ApiModelProperty("我的userId")
    private Long currentUserId;

    @ApiModelProperty("邮件分发状态 0分发1-撤回")
    private Integer dispenseStatus;

    @ApiModelProperty("分发开始时间")
    private Date startTime;

    @ApiModelProperty("分发结束时间")
    private Date endTime;

    @ApiModelProperty(value = "分发人Id", hidden = true)
    private Set<Long> sourcePersonIds;

    @ApiModelProperty("被分发人id")
    private List<Long> dispensePersonIds = new ArrayList<>();

    @ApiModelProperty(value = "分发人名称列表")
    private Set<String> sourcePersons = new HashSet<>();

    @ApiModelProperty(value = "被分发人名称列表")
    private Set<String> dispensePersons = new HashSet<>();

    public Date getStartTime() {
        if (startTime != null) {
            return DateUtil.beginOfDay(startTime);
        }
        return null;
    }

    public Date getEndTime() {
        if (endTime != null) {
            return DateUtil.endOfDay(endTime);
        }
        return null;
    }

}
