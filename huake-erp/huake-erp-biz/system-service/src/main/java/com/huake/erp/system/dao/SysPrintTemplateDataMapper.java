package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysPrintTemplateData;
import com.huake.erp.model.system.entity.SysPrintTemplateDataColumn;
import com.huake.erp.model.system.vo.req.SysPrintDataReq;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateDataColumnDictionaryVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 打印模板-数据源
 *
 * @author wangkai
 * @since 2023-08-10
 */
@Mapper
public interface SysPrintTemplateDataMapper extends BaseMapper<SysPrintTemplateData> {
    /**
     * 查询数据源的所有字段
     *
     * @param req 条件
     * @return entity list
     */
    List<SysPrintTemplateDataColumn> listAll(@Param("req") SysPrintDataReq req);



    /**
     * 查询数据源的所有字段
     *
     * @param req 条件
     * @return entity list
     */
    List<SysPrintTemplateDataColumnDictionaryVo> dataDictionary(@Param("req") SysPrintDataReq req);
}

