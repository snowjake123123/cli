package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysOrgCustomField;
import com.huake.erp.model.system.vo.resp.SysCustomFieldModuleVo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 公司自定义字段(SysOrgCustomField)表数据库访问层
 *
 * @author wangkai
 * @since 2023-07-31
 */
@Mapper
public interface SysOrgCustomFieldMapper extends BaseMapper<SysOrgCustomField> {
    /**
     * 查询单据的自定义字段
     *
     * @param billId 单据ID
     * @return list
     */
    List<SysCustomFieldModuleVo> list(Long billId);
}

