package com.huake.erp.user.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 钉钉部门成员列表结果
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@ToString
public class SysDingTalkMemberListResultDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 成员列表
     */
    private List<SysDingTalkMemberDto> members;

    /**
     * 是否还有更多
     */
    private Boolean hasMore;

    /**
     * 是否还有更多
     */
    private Long nextCursor;
}
