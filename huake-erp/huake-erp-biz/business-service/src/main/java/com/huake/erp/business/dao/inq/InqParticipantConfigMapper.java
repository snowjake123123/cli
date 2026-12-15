package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.dto.InqUserParticipantDto;
import com.huake.erp.business.entity.inq.InqParticipantConfig;
import com.huake.erp.business.vo.resp.InqParticipantUserVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 询价单参与人配置表(InqParticipantConfig)表数据库访问层
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Mapper
public interface InqParticipantConfigMapper extends BaseMapper<InqParticipantConfig> {

    /**
     * 根据用户ID查询参与人信息（关联sys_user表）
     *
     * @param userId 用户ID
     * @return 参与人用户信息列表
     */
    List<InqParticipantUserVo> selectParticipantUsersByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID列表批量查询参与人信息（关联sys_user表）
     *
     * @param userIds 用户ID列表
     * @return 用户参与人关系DTO列表
     */
    List<InqUserParticipantDto> selectParticipantUsersByUserIds(@Param("userIds") List<Long> userIds);
}
