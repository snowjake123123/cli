package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordPageSelVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 跟进记录 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-04-12
 */
@Mapper
public interface CrmFollowUpRecordMapper {

    /**
     * 分页查询跟进记录
     *
     * @param page      分页数据
     * @param pageSelVo 查询条件
     * @return 客户跟进记录
     */
    Page<CrmFollowUpRecordRespVo> page(@Param("page") Page<CrmFollowUpRecordRespVo> page,
                                       @Param("record") CrmFollowUpRecordPageSelVo pageSelVo);

    List<CrmFollowUpRecordRespVo> suggestionCreatorList(@Param("record") CrmFollowUpRecordPageSelVo pageSelVo);
}
