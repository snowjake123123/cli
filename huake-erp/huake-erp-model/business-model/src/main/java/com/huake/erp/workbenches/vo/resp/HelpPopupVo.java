package com.huake.erp.workbenches.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 帮助弹窗
 *
 * @author zhangfan
 * @since 2024-04-23
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HelpPopupVo", description = "帮助弹窗 VO")
public class HelpPopupVo {

    @ApiModelProperty("当前客户在线数")
    private Long customerOnlineCount;

    @ApiModelProperty("订购客户数")
    private Integer customerCount;

    @ApiModelProperty("智能沟通账号配额列表")
    private List<ChatAccountQuota> chatAccountQuotaList;

    /**
     * 智能沟通账号配额
     */
    @Getter
    @Setter
    @ToString
    @ApiModel(value = "ChatAccountQuota", description = "智能沟通账号配额")
    public static class ChatAccountQuota {

        @ApiModelProperty("账号类型")
        private String accountType;

        @ApiModelProperty("账号数")
        private Integer account;
    }
}
