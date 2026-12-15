package com.huake.erp.workflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVoV2;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.workflow.entity.PcsReBizEvent;
import com.huake.erp.model.workflow.enums.PcsBizEventEnum;
import com.huake.erp.workflow.dao.PcsReBizEventMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;

/**
 * 流程业务事件接口配置
 *
 * @author wangkai
 * @since 2023-02-20
 */
@Slf4j
@Service
public class PcsReBizEventService extends ServiceImpl<PcsReBizEventMapper, PcsReBizEvent> {

    /**
     * 查询单据的所有事件配置
     *
     * @param billId 单据ID
     * @param pageVO 分页参数
     * @return 分页结果
     */
    public BaseResult<Page<PcsReBizEvent>> getListV2(Long billId, PageVO pageVO) {
        Page<PcsReBizEvent> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectPage(page,
                new LambdaQueryWrapper<PcsReBizEvent>().
                        eq(PcsReBizEvent::getBillId, billId)));
    }

    /**
     * 查询详情
     *
     * @param id ID
     * @return 结果
     */
    public BaseResult<PcsReBizEvent> getDetail(Long id) {
        return BaseResult.ofSuccess(getById(id));
    }

    /**
     * 查询可用的触发器/拦截器
     *
     * @param billId 单据ID
     * @return 配置数据
     */
    public BaseResult<List<PcsReBizEvent>> getEnabledListV2(Long billId, PcsBizEventEnum bizEvent) {
        Integer typeCode = Objects.isNull(bizEvent) ? 0 : bizEvent.getCode();
        return BaseResult.ofSuccess(baseMapper.selectList(
                new LambdaQueryWrapper<PcsReBizEvent>()
                        .eq(PcsReBizEvent::getBillId, billId)
                        .eq(Objects.nonNull(bizEvent), PcsReBizEvent::getType, typeCode)
                        .eq(PcsReBizEvent::getIsEnabled, true)));
    }

    /**
     * 添加
     *
     * @param pcsReBizEvent 配置数据
     * @return 结果
     */
    public BaseResult<Integer> insert(PcsReBizEvent pcsReBizEvent) {
        pcsReBizEvent.setIsEnabled(true);
        return BaseResult.ofSuccess(baseMapper.insert(pcsReBizEvent));
    }

    /**
     * 修改
     *
     * @param pcsReBizEvent 配置数据
     * @return 结果
     */
    public BaseResult<Integer> update(PcsReBizEvent pcsReBizEvent) {
        return BaseResult.ofSuccess(baseMapper.updateById(pcsReBizEvent));
    }

    /**
     * 启用/禁用
     *
     * @param reqVoV2 启用停用公用VO对象
     * @return 操作数量
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVoV2 reqVoV2) {
        return QuickSqlUtil.enableOrDisable(reqVoV2, baseMapper, null, null);
    }

    /**
     * 删除
     *
     * @param idList id集合
     * @return 操作数量
     */
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollectionUtils.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.deleteByIds(idList));
    }
}
