package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrTalkConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 面谈全局配置 Mapper（GGXM-2771 重构 B11：留存年限）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Mapper
public interface HrTalkConfigMapper extends BaseMapper<HrTalkConfig> {
}
