package com.huake.erp.risk.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskWhitelist;
import com.huake.erp.risk.model.vo.req.RiskWhitelistReqVo;
import com.huake.erp.risk.model.vo.resp.RiskWhitelistRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 风控-例外白名单表(RiskWhitelist)数据库访问层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskWhitelistMapper extends JhBaseMapper<RiskWhitelist> {

    /**
     * 白名单按用户分页（每页返回去重后的用户ID，供二次查询明细行聚合展示）
     *
     * @param page 分页对象
     * @param vo   查询条件
     * @return 分页的用户ID集合
     */
    Page<Long> selectWhitelistUserPage(Page<Long> page, @Param("vo") RiskWhitelistReqVo vo);

    /**
     * 按用户集合查询全部白名单明细行（关联用户/部门/模块名）
     *
     * @param userIds 用户ID集合
     * @return 白名单明细行
     */
    List<RiskWhitelistRespVo> selectWhitelistRowsByUserIds(@Param("userIds") List<Long> userIds,
                                                           @Param("orgId") Long orgId);

    /**
     * 查询指定用户启用中的白名单模块ID（含 0 表示全部模块）
     *
     * @param userId 用户ID
     * @param orgId  组织ID，仅查该组织的白名单
     * @return 模块ID集合
     */
    List<Long> selectEnabledModuleIds(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 批量查询用户白名单（使用量矩阵标记用）
     *
     * @param userIds 用户ID集合
     * @return 白名单记录
     */
    List<RiskWhitelist> selectEnabledByUserIds(@Param("userIds") List<Long> userIds);

    /**
     * 按用户物理删除白名单（批量保存整体替换前调用，避免唯一索引撞键）
     *
     * @param userId 用户ID
     * @return 影响行数
     */
    int physicalDeleteByUserId(@Param("userId") Long userId);

}
