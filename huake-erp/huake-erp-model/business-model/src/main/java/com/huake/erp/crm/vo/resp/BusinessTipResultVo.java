package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * BusinessTipRespVo提示信息对象
 *
 * @author xiaokang
 * @since 2024-09-24
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "BusinessTipResultVo", description = "BusinessTipRespVo提示信息对象")
public class BusinessTipResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8609373877576713927L;

    @ApiModelProperty("邮件地址")
    private Set<String> mailList;

    @ApiModelProperty("提示信息")
    private List<BusinessTipRespVo> tips = new ArrayList<>();

    @ApiModelProperty("提示日志")
    private Set<String> tipLogs = new HashSet<>();

    public BusinessTipResultVo(Set<String> mailList) {
        this.mailList = mailList;
    }
}
