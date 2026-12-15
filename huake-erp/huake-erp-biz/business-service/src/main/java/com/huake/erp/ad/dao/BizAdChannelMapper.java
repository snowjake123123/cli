package com.huake.erp.ad.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.ad.entity.BizAdChannel;
import org.apache.ibatis.annotations.Mapper;

/**
 * 广告渠道Mapper
 * <p>渠道为系统级字典（阿里巴巴国际站/百度广告/Facebook 等全局共用），不随租户隔离，
 * 故忽略租户拦截器，避免种子数据 tenant_id=0 与实际登录租户不一致导致下拉为空。</p>
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface BizAdChannelMapper extends BaseMapper<BizAdChannel> {
}
