package com.huake.erp.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.OrderRemarkOperationEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.dao.PdBomOperationRecordMapper;
import com.huake.erp.product.entity.PdBomOperationRecord;
import com.huake.erp.product.vo.req.PdBomOperationRecordPageReqVo;
import com.huake.erp.product.vo.resp.PdBomOperationRecordPageRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Date;
import java.util.List;

/**
 * bom 操作记录 服务实现类
 *
 * @author heyangyang
 * @since 2025-07-02
 */
@Service
public class PdBomOperationRecordService extends ServiceImpl<PdBomOperationRecordMapper, PdBomOperationRecord> {

    /**
     * 获取BOM操作记录
     *
     * @param reqVo 请求参数
     * @return BaseResult<Page < PdBomOperationRecord>>
     */
    public BaseResult<Page<PdBomOperationRecordPageRespVo>> page(@RequestBody PdBomOperationRecordPageReqVo reqVo) {
        Page<PdBomOperationRecord> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<PdBomOperationRecordPageRespVo> result = baseMapper.selectPage(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增操作记录
     *
     * @param bomId bomId
     * @param user  用户信息
     */
    public void insert(Long bomId, SecurityUserInfo user) {
        PdBomOperationRecord record = buildRecord(bomId, OrderRemarkOperationEnum.ADD.getDesc(), user);
        save(record);
    }

    /**
     * 修改操作记录
     *
     * @param bomIdList bomIdList
     * @param user      用户信息
     */
    public void edit(List<Long> bomIdList, SecurityUserInfo user) {
        List<PdBomOperationRecord> updateRecordList = Lists.newArrayList();
        for (Long bomId : bomIdList) {
            PdBomOperationRecord record = buildRecord(bomId, OrderRemarkOperationEnum.UPDATE.getDesc(), user);
            updateRecordList.add(record);
        }
        baseMapper.insertBatchSomeColumn(updateRecordList);
    }

    /**
     * 删除操作记录
     *
     * @param bomIdList bomIdList
     * @param user
     */
    public void del(List<Long> bomIdList, SecurityUserInfo user) {
        List<PdBomOperationRecord> delRecordList = Lists.newArrayList();
        for (Long bomId : bomIdList) {
            PdBomOperationRecord record = buildRecord(bomId, OrderRemarkOperationEnum.DELETE.getDesc(), user);
            delRecordList.add(record);
        }
        baseMapper.insertBatchSomeColumn(delRecordList);
    }

    /**
     * 构建操作记录
     *
     * @param bomId         bomId
     * @param operationType 操作类型
     * @param user          用户信息
     * @return 操作记录
     */
    private PdBomOperationRecord buildRecord(Long bomId, String operationType, SecurityUserInfo user) {
        PdBomOperationRecord record = new PdBomOperationRecord();
        record.setBomId(bomId);
        record.setOperationType(operationType);
        record.setCreateBy(user.getUserId());
        record.setCreateTime(new Date());
        return record;
    }
}
