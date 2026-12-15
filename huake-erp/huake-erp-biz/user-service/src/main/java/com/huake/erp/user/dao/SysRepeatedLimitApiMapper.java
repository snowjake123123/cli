package com.huake.erp.user.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.entity.SysRepeatedLimitApi;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 针对表【sys_repeated_limit(API防抖提交限制表)】的数据库操作Mapper
 *
 * @author alan
 * @since 2024-03-26
 */
@Mapper
public interface SysRepeatedLimitApiMapper extends JhBaseMapper<SysRepeatedLimitApi> {

    /**
     * 获取所有API
     */
    List<String> loadAllApi();
}




