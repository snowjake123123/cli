package com.huake.erp.edm.marketing.exhibition.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.edm.marketing.exhibition.entity.BizExhibition;
import org.apache.ibatis.annotations.Mapper;

/**
 * 展会信息表(BizExhibition)表数据库访问层
 *
 * <p>展会数据为全局公开数据（爬取自世展网），无 tenant_id 字段，
 * 通过 @InterceptorIgnore 跳过 MyBatis-Plus 多租户拦截器，
 * 避免后台定时任务无登录上下文时 getTenantId 抛 AccountException。</p>
 *
 * @author mcf
 * @since 2026-07-09
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface BizExhibitionMapper extends BaseMapper<BizExhibition> {

}
