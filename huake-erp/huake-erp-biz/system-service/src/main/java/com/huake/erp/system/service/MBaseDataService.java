package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ReflectUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.req.SysPortBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.system.dao.MBaseDataMapper;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 基础资料-业务处理层
 *
 * @author kimi
 * @since 2022-12-20
 */
@Service
public class MBaseDataService extends ServiceImpl<MBaseDataMapper, MBaseData> {


    /**
     * 获取内置资料数据
     *
     * @param reqVo 基础资料类型
     * @return 内置资料数据
     */
    public List<MBaseData> getBuildInInformation(SysBaseDataReqVo reqVo) {
        reqVo.setTenantId(SecurityUtil.getUser().getTenantId());
        return baseMapper.selectBuildInInformation(reqVo);
    }

    public List<MBaseData> getBaseDataList(SysBaseDataReqVo baseDataReqVo) {
        return baseMapper.getBaseDataList(baseDataReqVo);
    }

    public Page<MBaseData> getPageBaseDataForOrder(SysPortBaseDataReqVo baseDataReqVo, Page<SysBaseDataPageVo> page) {
        return baseMapper.getPageBaseDataForOrder(baseDataReqVo, page);
    }

    public Page<MBaseData> getBaseDataPage(SysBaseDataReqVo baseDataReqVo) {
        return baseMapper.getBaseDataList(new Page<>(baseDataReqVo.getPageNum(),
                baseDataReqVo.getPageSize()), baseDataReqVo);
    }

    public BaseResult<Integer> insertBaseData(MBaseData baseData) {
        if (checkBuildInCount(baseData, null) > 0) {
            return BaseResult.ofFail(AdminErrorCode.REPETITION);
        }
        baseData.setBaseDataId(IdWorker.getId());
        baseData.setStatus(EnableDisableEnum.ENABLE.getValue());
        baseData.setIsBuildIn(Boolean.TRUE);
        return BaseResult.ofSuccess(baseMapper.insert(baseData));
    }

    /**
     * 判断唯一性
     *
     * @param baseDataVo 详情
     * @param id
     * @return 是否唯一
     */
    public Long checkBuildInCount(MBaseData baseDataVo, Long id) {
        Field[] fields = ReflectUtil.getFields(baseDataVo.getClass(), field ->
                field.isAnnotationPresent(FieldName.class));
        QueryWrapper<MBaseData> lqw = new QueryWrapper<>();
        lqw.eq("base_data_type", baseDataVo.getBaseDataType())
                .ne(!Objects.isNull(id), "base_data_id", id);
        lqw.and(q -> Arrays.stream(fields).forEach(field ->
                q.or().eq(Objects.nonNull(BeanUtil.getFieldValue(baseDataVo, field.getName()))
                                && CharSequenceUtil.isNotBlank(String.valueOf(BeanUtil.getFieldValue(baseDataVo, field.getName()))),
                        StringUtils.camelToUnderline(field.getName()),
                        BeanUtil.getFieldValue(baseDataVo, field.getName()))));
        return baseMapper.selectCount(lqw);
    }

    public BaseResult<Integer> updateBaseData(MBaseData baseData) {
        MBaseData auxiliary = getById(baseData.getBaseDataId());
        if (Objects.isNull(auxiliary) || Objects.equals(auxiliary.getDeleteFlag(), NormalDeleteEnum.DELETED.getKey())) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }

        if (checkBuildInCount(baseData, baseData.getBaseDataId()) > 0) {
            return BaseResult.ofFail(AdminErrorCode.REPETITION);
        }
        int update = baseMapper.updateById(baseData);
        return BaseResult.ofSuccess(update);
    }

    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.logicBatchDelete(idList));
    }

    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        return QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "status");
    }

    public List<MBaseData> selectBuildInInformation(SysBaseDataReqVo reqVo) {
        return baseMapper.selectBuildInInformation(reqVo);
    }
}
