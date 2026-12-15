package com.huake.erp.log.support;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 日志表 Mapper 接口
 *
 * @author liuzhouyang
 * @since 2023-01-01
 */
@Mapper
public interface SysLogMapper extends BaseMapper<SysLog> {

}
