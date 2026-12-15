package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsExpenseApplyTravelMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyTravel;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 差旅报销行程表(FmsExpenseApplyTravel)表服务实现类
 *
 * @author sunxk
 * @since 2026-05-26
 */
@Service
public class FmsExpenseApplyTravelService extends ServiceImpl<FmsExpenseApplyTravelMapper, FmsExpenseApplyTravel> {

    @Resource
    private FmsExpenseApplyTravelMapper fmsExpenseApplyTravelMapper;

    /**
     * 通过ID查询单条数据
     *
     * @param travelId 主键
     * @return 实例对象
     */
    public BaseResult<FmsExpenseApplyTravel> queryById(Long travelId) {
        return BaseResult.ofSuccess(this.fmsExpenseApplyTravelMapper.queryById(travelId));
    }


    /**
     * 新增数据
     *
     * @param fmsExpenseApplyTravel 实例对象
     * @return 实例对象
     */
    public FmsExpenseApplyTravel insert(FmsExpenseApplyTravel fmsExpenseApplyTravel) {
        this.fmsExpenseApplyTravelMapper.insert(fmsExpenseApplyTravel);
        return fmsExpenseApplyTravel;
    }


    /**
     * 查询差旅报销单行程项
     *
     * @param applyId 差旅报销申请单id
     * @return #{@link FmsExpenseApplyTravel}
     */
    public List<FmsExpenseApplyTravel> queryTravelsByApplyId(Long applyId) {
        return baseMapper.queryTravelsByApplyId(applyId);
    }

    /**
     * 批量删除指定行数据
     *
     * @param applyId 删除条件
     */
    public void removeBatchByApplyId(Long applyId) {
        baseMapper.removeBatchByApplyId(applyId);
    }
}
