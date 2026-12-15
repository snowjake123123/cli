package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.common.entity.ArchiveChatRelation;
import com.huake.erp.common.vo.ArchiveActiveContactVo;
import com.huake.erp.common.vo.resp.ArchiveActiveContactRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 沟通与档案联系人 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-12-03
 */
@Mapper
public interface ArchiveChatRelationContactMapper extends JhBaseMapper<ArchiveChatRelation> {
    /**
     * 联系人列表信息
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return BaseResult
     */
    Page<ArchiveActiveContactRespVo> page(@Param("page") Page<ArchiveActiveContactRespVo> page,
                                          @Param("reqVo") ArchiveActiveContactVo reqVo);
}
