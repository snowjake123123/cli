package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.entity.BizLabel;
import com.huake.erp.common.vo.BizLabelSearchVo;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 标签数据层
 *
 * @author kimi
 * @since 2025-10-28
 **/
@Mapper
public interface BizLabelMapper extends BaseMapper<BizLabel> {

    Page<BizLabel> getList(@Param("condition") BizLabelSearchVo searchVo, Page<BizLabel> page);

    Integer getMaxSort(@Param("orgId") Long defaultOrgId);

    List<BizLabel> selectLabelList(@Param("condition") KeywordVo searchVo);

    List<BizLabel> getList(@Param("condition") BizLabelSearchVo searchVo);

    List<SysUserListVo> getCreatorFunnel(@Param("condition") BizLabelSearchVo searchVo);
}
