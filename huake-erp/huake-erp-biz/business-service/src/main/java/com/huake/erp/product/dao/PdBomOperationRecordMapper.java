package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.product.entity.PdBomOperationRecord;
import com.huake.erp.product.vo.req.PdBomOperationRecordPageReqVo;
import com.huake.erp.product.vo.resp.PdBomOperationRecordPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * bom 操作记录 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-07-02
 */
@Mapper
public interface PdBomOperationRecordMapper extends JhBaseMapper<PdBomOperationRecord> {

    /**
     * 分页查询
     *
     * @param page  分页
     * @param reqVo 查询条件
     * @return 分页数据
     */
    Page<PdBomOperationRecordPageRespVo> selectPage(@Param("page") Page<PdBomOperationRecord> page, @Param("reqVo") PdBomOperationRecordPageReqVo reqVo);
}
