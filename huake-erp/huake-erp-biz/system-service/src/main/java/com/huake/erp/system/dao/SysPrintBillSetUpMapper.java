package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysPrintBillSetUp;
import com.huake.erp.model.system.vo.resp.SysPrintBillSetUpRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 单据打印设置 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Mapper
public interface SysPrintBillSetUpMapper extends BaseMapper<SysPrintBillSetUp> {

    /**
     * 查询设置的最新默认模板
     *
     * @param req 条件
     * @return entity list
     */
    List<SysPrintBillSetUpRespVo> getSetUpTemplateList(@Param("req") SysPrintBillSetUp req,
                                                       @Param("templateDefaultIds") List<Long> templateDefaultId);


    void updateSetUpIdsBatch(@Param("deleteFlag") Integer deleteFlag,
                             @Param("printOrientation") Integer printOrientation,
                             @Param("setUpIdIds") List<Long> setUpIdIds);

}
