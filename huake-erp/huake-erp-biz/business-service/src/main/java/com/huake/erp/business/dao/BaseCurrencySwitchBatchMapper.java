package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.business.vo.resp.OrgBaseCurrencySwitchRecordRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 组织本位币切换批次表(BizBaseCurrencySwitchBatch)表数据库访问层
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Mapper
public interface BaseCurrencySwitchBatchMapper extends BaseMapper<BizBaseCurrencySwitchBatch> {

    /**
     * 批次仍执行中时取得本页事务写入权；批次行锁与审计、业务金额一起提交。
     *
     * @param batch 执行批次及组织租户范围
     * @return 1 为仍可执行，0 为已进入恢复或终态
     */
    int touchExecuting(@Param("batch") BizBaseCurrencySwitchBatch batch);

    /**
     * 查询当前组织待执行、已完成及失败相关的切换记录；按用户要求全量返回。
     *
     * @param orgId 当前组织 ID
     * @return 切换记录，创建时间与主键倒序
     */
    List<OrgBaseCurrencySwitchRecordRespVo> selectVisibleRecords(@Param("orgId") Long orgId);
}
