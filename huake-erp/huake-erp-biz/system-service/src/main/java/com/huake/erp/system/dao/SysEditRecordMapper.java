package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.system.entity.SysEditRecord;
import com.huake.erp.model.system.vo.req.SysEditRecordReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 修改记录表(SysEditRecord)表数据库访问层
 *
 * @author kimi
 * @since 2023-02-13
 */
@Mapper
public interface SysEditRecordMapper extends BaseMapper<SysEditRecord> {

    /**
     * 分页
     *
     * @param reqVo 入参
     * @param page  分页对象
     * @return 查询结果
     */
    Page<SysEditRecord> queryPage(@Param("req") SysEditRecordReqVo reqVo, Page<SysEditRecord> page);

    void insertBatch(@Param("records") List<SysEditRecord> sysEditRecordList);

    /**
     * 批量删除数据
     *
     * @param ids 主键id
     */
    void deleteByIds(@Param("ids") List<Long> ids);

    List<String> selectFiledNamesByDataId(@Param("dataId") Long dataId);
}

