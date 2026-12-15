package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.system.dao.MAuxiliaryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 辅助资料-币别业务处理层
 *
 * @author kimi
 * @since 2022-12-20
 */
@Service
@Slf4j
public class MAuxiliaryService extends ServiceImpl<MAuxiliaryMapper, MAuxiliary> {


    /**
     * 查询单个
     *
     * @param id id
     * @return 查询结果
     */
    public BaseResult<MAuxiliary> getAuxiliaryById(long id) {
        MAuxiliary auxiliary = baseMapper.getAuxiliaryById(id);
        if (Objects.isNull(auxiliary)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(auxiliary);
    }

    /**
     * 查询数据列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    public List<MAuxiliary> getAuxiliaryList(SysAuxiliaryReqVo auxiliaryReqVo) {
        return baseMapper.getAuxiliaryList(auxiliaryReqVo);
    }

    /**
     * 查询数据列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    public Page<MAuxiliary> getAuxiliaryPage(SysAuxiliaryReqVo auxiliaryReqVo) {
        return baseMapper.getAuxiliaryList(auxiliaryReqVo,
                new Page<>(auxiliaryReqVo.getPageNum(), auxiliaryReqVo.getPageSize()));
    }

    /**
     * 新增
     *
     * @param auxiliary 新增信息
     * @return 是否成功
     */
    public BaseResult<Integer> insertAuxiliary(MAuxiliary auxiliary) {
        if (checkAuxiliaryNameUnique(auxiliary) > 0) {
            return BaseResult.ofFail(AdminErrorCode.REPETITION);
        }
        auxiliary.setId(IdWorker.getId());
        auxiliary.setStatus(EnableDisableEnum.ENABLE.getValue());
        auxiliary.setIsBuildIn(Boolean.TRUE);
        int insert = baseMapper.insert(auxiliary);
        return BaseResult.ofSuccess(insert);
    }

    /**
     * 判断唯一性
     *
     * @param auxiliary 详情
     * @return 是否唯一
     */
    private Long checkAuxiliaryNameUnique(MAuxiliary auxiliary) {
        return baseMapper.selectBuildIn(auxiliary);
    }

    /**
     * 更新
     *
     * @param mAuxiliary 更新信息
     * @return 是否成功
     */
    public BaseResult<Integer> updateAuxiliary(MAuxiliary mAuxiliary) {
        MAuxiliary auxiliary = getById(mAuxiliary.getId());
        if (Objects.isNull(auxiliary) || Objects.equals(auxiliary.getDeleteFlag(), NormalDeleteEnum.DELETED.getKey())) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        if (Objects.equals(auxiliary.getAuxiliaryType(),
                AuxiliaryConstants.AUXILIARY_QUALIFICATION_TYPE)
                && (Objects.equals(auxiliary.getCnName(), FileObjTypeEnum.BANK_ACCOUNT_BUSINESS_LICENSE.getObjDir())
                || Objects.equals(auxiliary.getCnName(), FileObjTypeEnum.BANK_ACCOUNT_CONFIRM.getObjDir()))) {
            return BaseResult.ofFail(AdminErrorCode.CONFIRM_AND_BUSINESS_LICENSE_CONNT_EDIT);
        }
        if (checkAuxiliaryNameUnique(mAuxiliary) > 0) {
            return BaseResult.ofFail(AdminErrorCode.REPETITION);
        }
        int update = baseMapper.updateById(mAuxiliary);
        return BaseResult.ofSuccess(update);
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        for (MAuxiliary auxiliary : listByIds(idList)) {
            if (Objects.equals(auxiliary.getAuxiliaryType(),
                    AuxiliaryConstants.AUXILIARY_QUALIFICATION_TYPE)
                    && (Objects.equals(auxiliary.getCnName(), FileObjTypeEnum.BANK_ACCOUNT_BUSINESS_LICENSE.getObjDir())
                    || Objects.equals(auxiliary.getCnName(), FileObjTypeEnum.BANK_ACCOUNT_CONFIRM.getObjDir()))) {
                return BaseResult.ofFail(AdminErrorCode.CONFIRM_AND_BUSINESS_LICENSE_CONNT_DEL);
            }
        }
        return BaseResult.ofSuccess(baseMapper.logicBatchDelete(idList));
    }

    /**
     * 批量启用禁用
     *
     * @param reqVo 启用禁用对象
     * @return 是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        return QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "status");
    }

    /**
     * 获取辅助资料并转换为map
     *
     * @param auxiliaryType 辅助资料类型
     * @return 辅助资料map
     */
    public Map<Long, Object> auxiliaryDataMap(String auxiliaryType) {
        // 获取基础资料数据
        SysAuxiliaryReqVo sysAuxiliaryReqVo = new SysAuxiliaryReqVo();
        sysAuxiliaryReqVo.setAuxiliaryType(auxiliaryType);
        List<MAuxiliary> auxiliaryList = this.getAuxiliaryList(sysAuxiliaryReqVo);
        // 获取到结果之后
        if (CollUtil.isEmpty(auxiliaryList)) {
            return Maps.newHashMap();
        }
        // 封装数据
        return auxiliaryList.stream().collect(Collectors.toMap(
                MAuxiliary::getId, MAuxiliary::getCnName));
    }

}
