package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.system.entity.SysBatchNumberRule;
import com.huake.erp.model.system.vo.req.SysBatchNumberRuleReqVo;
import com.huake.erp.model.system.vo.resp.SysBatchNumberRuleVo;
import com.huake.erp.model.system.vo.resp.SysCodeRuleVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 批号规则管理(BatchNumberRule)表数据库访问层
 */
@Mapper
public interface SysBatchNumberRuleMapper extends BaseMapper<SysBatchNumberRule> {

    /**
     * 批号规则规则列表（分页）
     *
     * @param batchNumberRuleReqVo
     * @param page
     * @return
     */
    Page<SysBatchNumberRuleVo> getBatchNumberRuleList(
            @Param("batchNumberRuleReqVo") SysBatchNumberRuleReqVo batchNumberRuleReqVo, Page<SysCodeRuleVo> page);

    /**
     * 详情处理
     *
     * @param batchId
     * @return
     */
    SysBatchNumberRule getBatchNumberById(@Param("batchId") Long batchId);

    /**
     * 查询启用的批号规则数量
     *
     * @return
     */
    int getEnableBatchNumberRuleCount();

    /**
     * @return
     */
    List<SysBatchNumberRule> getEnableBatchNumber();

    /**
     * 新增
     *
     * @param batchNumberRule
     * @return
     */
    int insertBatchNumberRule(@Param("batchNumberRule") SysBatchNumberRule batchNumberRule);

    /**
     * 修改信息
     *
     * @param batchNumberRule
     * @return
     */
    int updateBatchNumberRuleInfo(@Param("batchNumberRule") SysBatchNumberRule batchNumberRule);

    /**
     * 启用禁用
     *
     * @param batchIds 实例对象
     * @return 影响行数
     */
    int enableOrDisable(@Param("batchIds") List<Long> batchIds, @Param("codeStatus") Integer codeStatus);

    int logicalDeleteByBatchIds(@Param("batchIds") List<Long> batchIds);

    /**
     * 查询启用的批号规则
     *
     * @return 启用的批号规则
     */
    List<SysBatchNumberRule> enableRule();

}

