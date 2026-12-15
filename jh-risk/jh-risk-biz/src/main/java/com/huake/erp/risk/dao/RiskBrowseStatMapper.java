package com.huake.erp.risk.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskBrowseStat;
import com.huake.erp.risk.model.vo.req.RiskUsageReqVo;
import com.huake.erp.risk.model.vo.resp.RiskUsageRowVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 风控-浏览计数表(RiskBrowseStat)数据库访问层
 * <p>Redis 正常时仅作使用量落库；Redis 降级时作为主计数存储</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskBrowseStatMapper extends JhBaseMapper<RiskBrowseStat> {

    /**
     * 计数自增（不存在则插入，存在则 +1），用于 Redis 降级链路
     *
     * @param stat 计数对象（需含 statId 兜底主键、userId、moduleId、statDate、tenantId、orgId）
     * @return 影响行数
     */
    int increaseCount(@Param("stat") RiskBrowseStat stat);

    /**
     * 查询某日指定用户+模块的计数
     *
     * @param statDate  统计日期
     * @param userIds   用户ID集合，为空表示不限
     * @param moduleIds 模块ID集合，为空表示不限
     * @return 计数列表
     */
    List<RiskBrowseStat> selectByDate(@Param("statDate") Date statDate,
                                      @Param("userIds") List<Long> userIds,
                                      @Param("moduleIds") List<Long> moduleIds);

    /**
     * 使用量矩阵用户分页（按当日总浏览量倒序）
     *
     * @param page     分页对象
     * @param vo       查询条件
     * @param statDate 统计日期
     * @return 分页结果
     */
    Page<RiskUsageRowVo> selectUsageUserPage(Page<RiskUsageRowVo> page,
                                             @Param("vo") RiskUsageReqVo vo,
                                             @Param("statDate") Date statDate);

    /**
     * 各模块当日最高使用量（含最高用户，供风控概览模块使用率）
     *
     * @param statDate 统计日期
     * @return 每模块最高使用量及用户
     */
    List<Map<String, Object>> selectModuleMaxUsage(@Param("statDate") Date statDate,
                                                   @Param("orgId") Long orgId);

    /**
     * 批量写入/累加计数（Redis 计数定时落库用）
     *
     * @param list 计数列表
     * @return 影响行数
     */
    int batchUpsert(@Param("list") List<RiskBrowseStat> list);

    /**
     * 清理过期计数数据
     *
     * @param before 截止日期（不含）
     * @return 影响行数
     */
    int deleteExpired(@Param("before") Date before);

}
