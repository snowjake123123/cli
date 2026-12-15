package com.huake.erp.edm.marketing.exhibition.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOption;
import org.apache.ibatis.annotations.Mapper;

/**
 * 展会公共选项同步 Mapper（后台爬虫同步专用）。
 *
 * <p>展会爬虫在后台线程执行，无登录上下文。通过类级 {@code @InterceptorIgnore(tenantLine = "true")}
 * 跳过多租户拦截器（查询与新增均绕过），避免 {@code SecurityUtil.getUser()} 抛 AccountException；
 * 同时 DefaultDbFieldHandler 在无用户时优雅跳过 tenantId/createBy 自动填充，不抛异常。</p>
 *
 * <p>注意：本 Mapper 仅用于爬虫同步写入系统级公共选项（system_flag=1），普通业务查询请勿使用，
 * 以免绕过租户隔离。营销模块正常读写请使用 edm-service 的 MarketingExhibitionOptionMapper。</p>
 *
 * @author mcf
 * @since 2026-07-10
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MarketingExhibitionOptionSyncMapper extends BaseMapper<MarketingExhibitionOption> {
}
