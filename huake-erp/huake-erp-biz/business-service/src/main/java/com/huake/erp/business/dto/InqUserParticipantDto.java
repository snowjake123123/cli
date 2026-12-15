package com.huake.erp.business.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户参与人关系DTO（用于Mapper查询结果）
 *
 * @author 杨海生
 * @since 2026-01-15
 */
@Getter
@Setter
@ToString
public class InqUserParticipantDto {

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 参与人id
     */
    private Long participantId;

    /**
     * 参与人名称
     */
    private String participantName;
}
