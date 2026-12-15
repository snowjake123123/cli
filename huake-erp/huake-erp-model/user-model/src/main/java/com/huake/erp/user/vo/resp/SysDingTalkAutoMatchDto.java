package com.huake.erp.user.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 钉钉成员自动绑定候选
 *
 * @author lwk
 * @since 2026-08-03
 */
@Getter
@Setter
public class SysDingTalkAutoMatchDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long memberId;

    private String dingUserId;

    private String unionId;

    private Long accountId;

    private Long userId;
}
