package com.huake.erp.edm.marketing.exhibition.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOptionRel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 展会公共选项关系同步 Mapper（后台爬虫同步专用）。
 *
 * <p>展会爬虫在后台线程执行，无登录上下文。通过类级 {@code @InterceptorIgnore(tenantLine = "true")}
 * 跳过多租户拦截器（查询与新增均绕过），避免 {@code SecurityUtil.getUser()} 抛 AccountException；
 * 同时 DefaultDbFieldHandler 在无用户时优雅跳过 tenantId/createBy 自动填充，不抛异常。</p>
 *
 * <p>注意：本 Mapper 仅用于爬虫同步写入系统级公共选项关系（{@code marketing_exhibition_option_rel}），
 * 普通业务查询请勿使用，以免绕过租户隔离。营销模块正常读写请使用 edm-service 的
 * MarketingExhibitionOptionRelMapper。</p>
 *
 * @author mcf
 * @since 2026-07-14
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MarketingExhibitionOptionRelSyncMapper extends BaseMapper<MarketingExhibitionOptionRel> {

    /**
     * 恢复逻辑删除的展会选项关系，避免唯一索引冲突。
     *
     * <p>关系表唯一索引 {@code uk_exhibition_type_option(exhibition_id, option_type, option_id)}
     * 不含 delete_flag，逻辑删除后仍占用唯一键；同步时若发现历史已删除关系，应复用该行恢复，
     * 而非新增，否则会触发唯一索引冲突。</p>
     *
     * @param exhibitionId 展会 ID
     * @param optionType   选项类型：1展会类别 2频次
     * @param optionId     选项 ID
     * @param optionName   选项名称快照
     * @param orgId        组织 ID（系统级共享数据传 null）
     * @return 更新行数（0 表示不存在逻辑删除的关系）
     */
    int restoreRelation(@Param("exhibitionId") Long exhibitionId,
                        @Param("optionType") Integer optionType,
                        @Param("optionId") Long optionId,
                        @Param("optionName") String optionName,
                        @Param("orgId") Long orgId);
}
